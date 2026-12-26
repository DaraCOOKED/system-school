package com.pse.sob.materialrequest.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.pse.sob.materialrequest.common.BusinessException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;

class ArchiveDocumentServiceTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ArchiveDocumentService service = new ArchiveDocumentService(jdbc, new ObjectMapper());

    @Test void movementRequiresApprovedRequest() {
        when(jdbc.queryForList(contains("FROM service_requests"), eq(7L)))
                .thenReturn(List.of(Map.of("id", 7L, "status", "PENDING", "answers", "{}")));
        assertThatThrownBy(() -> service.execute(7, "AFD-1", false, "admin@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Approve the request");
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test void disposalRequiresManualConfirmation() {
        when(jdbc.queryForList(contains("FROM service_requests"), eq(8L)))
                .thenReturn(List.of(Map.of("id", 8L, "status", "APPROVED",
                        "answers", "{\"requestType\":\"Doc. DISPOSAL - Documents for Disposal\"}")));
        when(jdbc.queryForObject(contains("archive_document_movements"), eq(Integer.class), eq(8L)))
                .thenReturn(0);
        when(jdbc.queryForObject(contains("FROM users"), eq(Long.class), eq("admin@example.test")))
                .thenReturn(1L);
        assertThatThrownBy(() -> service.execute(8, "AFD-1", false, "admin@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Confirm disposal");
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }
}
