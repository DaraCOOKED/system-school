package com.pse.sob.materialrequest.request;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import com.pse.sob.materialrequest.common.BusinessException;
import com.pse.sob.materialrequest.notification.DecisionEvent;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class RequestServiceTest {
    private final RequestRepository repository = mock(RequestRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RequestService service = new RequestService(repository, events);

    @Test
    void repeatedDecisionCannotDeductAgainOrQueueEmail() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "APPROVED")));

        assertThatThrownBy(() -> service.approve(7, "admin@example.test", LocalDateTime.now().plusDays(1)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("already decided");

        verify(repository, never()).deduct(any(), any(), anyLong());
        verify(repository, never()).decide(anyLong(), anyLong(), anyString(), any(), any(), any());
        verifyNoInteractions(events);
    }

    @Test
    void shortagePreventsAllDeductionsAndDecision() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "PENDING")));
        when(repository.requesterId("admin@example.test")).thenReturn(1L);
        when(repository.items(7)).thenReturn(List.of(new RequestRepository.ItemRow(11, 3, 5)));
        when(repository.lockMaterial(3)).thenReturn(new RequestRepository.MaterialRow(3, "Paper", "pack", 2, true));

        assertThatThrownBy(() -> service.approve(7, "admin@example.test", LocalDateTime.now().plusDays(1)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("insufficient stock");

        verify(repository, never()).deduct(any(), any(), anyLong());
        verify(repository, never()).decide(anyLong(), anyLong(), anyString(), any(), any(), any());
        verifyNoInteractions(events);
    }

    @Test
    void approvalRequiresFuturePickupTimeBeforeChangingStock() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "PENDING")));

        assertThatThrownBy(() -> service.approve(7, "admin@example.test", LocalDateTime.now().minusMinutes(1)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("future");

        verify(repository, never()).deduct(any(), any(), anyLong());
        verify(repository, never()).decide(anyLong(), anyLong(), anyString(), any(), any(), any());
        verifyNoInteractions(events);
    }

    @Test
    void approvalDeductsStockAndSavesThePhnomPenhPickupInstant() {
        var pickup = LocalDateTime.now(ZoneId.of("Asia/Phnom_Penh")).plusDays(1);
        var item = new RequestRepository.ItemRow(11, 3, 10);
        var material = new RequestRepository.MaterialRow(3, "Paper", "ream", 15, true);
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "PENDING")));
        when(repository.requesterId("admin@example.test")).thenReturn(1L);
        when(repository.items(7)).thenReturn(List.of(item));
        when(repository.lockMaterial(3)).thenReturn(material);

        service.approve(7, "admin@example.test", pickup);

        verify(repository).deduct(material, item, 1L);
        verify(repository).decide(eq(7L), eq(1L), eq("APPROVED"), isNull(),
                eq(pickup.atZone(ZoneId.of("Asia/Phnom_Penh")).toInstant()), any(Instant.class));
        verify(events).publishEvent(new DecisionEvent(7));
    }

    @Test
    void rejectionRequiresReasonBeforeDecision() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "PENDING")));

        assertThatThrownBy(() -> service.reject(7, "admin@example.test", " no "))
                .isInstanceOf(BusinessException.class).hasMessageContaining("5 to 500");

        verify(repository, never()).decide(anyLong(), anyLong(), anyString(), any(), any(), any());
        verifyNoInteractions(events);
    }
}
