package com.pse.sob.materialrequest.material;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaterialImageServiceTest {
    @TempDir Path directory;

    @Test void storesValidImageOutsideSourceAndKeepsItAfterCommit() throws Exception {
        var jdbc = mock(JdbcTemplate.class);
        var previous = new HashMap<String, Object>(); previous.put("image_filename", null);
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(previous));
        var service = new MaterialImageService(jdbc, directory.toString());
        var image = new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB);
        var bytes = new ByteArrayOutputStream(); ImageIO.write(image, "png", bytes);
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.replace(7, new MockMultipartFile("image", "item.png", "image/png", bytes.toByteArray()));
            var filename = org.mockito.ArgumentCaptor.forClass(String.class);
            verify(jdbc).update(contains("image_filename = ?"), filename.capture(), eq(7L));
            assertThat(filename.getValue()).matches("[0-9a-f-]{36}\\.png");
            assertThat(Files.readAllBytes(directory.resolve(filename.getValue()))).isEqualTo(bytes.toByteArray());
            for (var callback : TransactionSynchronizationManager.getSynchronizations())
                callback.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test void rejectsExecutableAndInvalidImageContent() {
        var service = new MaterialImageService(mock(JdbcTemplate.class), directory.toString());
        assertThatThrownBy(() -> service.replace(7,
                new MockMultipartFile("image", "script.exe", "image/png", new byte[]{1, 2, 3})))
                .hasMessageContaining("Image must be JPG");
        assertThatThrownBy(() -> service.replace(7,
                new MockMultipartFile("image", "fake.png", "image/png", new byte[]{1, 2, 3})))
                .hasMessageContaining("Image content");
        assertThat(ImageIO.getImageReadersByFormatName("webp").hasNext()).isTrue();
    }

    @Test void replacementAndRemovalCleanUpOnlyAfterCommit() throws Exception {
        var jdbc = mock(JdbcTemplate.class);
        String oldName = "11111111-1111-1111-1111-111111111111.png";
        Path oldFile = directory.resolve(oldName);
        Files.write(oldFile, new byte[]{1});
        var previous = new HashMap<String, Object>(); previous.put("image_filename", oldName);
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(previous));
        var service = new MaterialImageService(jdbc, directory.toString());
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);

        TransactionSynchronizationManager.initSynchronization();
        String newName;
        try {
            service.replace(7, new MockMultipartFile("image", "replacement.png", "image/png", bytes.toByteArray()));
            var filename = org.mockito.ArgumentCaptor.forClass(String.class);
            verify(jdbc).update(contains("image_filename = ?"), filename.capture(), eq(7L));
            newName = filename.getValue();
            assertThat(oldFile).exists();
            assertThat(directory.resolve(newName)).exists();
            for (var callback : TransactionSynchronizationManager.getSynchronizations())
                callback.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
            assertThat(oldFile).doesNotExist();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }

        previous.put("image_filename", newName);
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.remove(7);
            assertThat(directory.resolve(newName)).exists();
            for (var callback : TransactionSynchronizationManager.getSynchronizations()) callback.afterCommit();
            assertThat(directory.resolve(newName)).doesNotExist();
            verify(jdbc).update(contains("image_filename = NULL"), eq(7L));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
