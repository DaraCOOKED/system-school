package com.pse.sob.materialrequest.material;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MaterialControllerTest {
    @Test
    void requesterMaterialsExcludeInventoryFieldsEvenForZeroStock() {
        var repository = mock(MaterialRepository.class);
        var material = mock(Material.class);
        when(material.getId()).thenReturn(3L);
        when(material.getName()).thenReturn("Pens");
        when(material.getUnit()).thenReturn("piece");
        when(repository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(material));

        var result = new MaterialController(repository).list();

        assertThat(result).containsExactly(new MaterialController.MaterialView(3, "Pens", "piece", null, null, null));
        verify(material, never()).getStockQuantity();
        verify(material, never()).getLowStockThreshold();
    }
}
