package com.pse.sob.materialrequest.request;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import com.pse.sob.materialrequest.common.BusinessException;
import com.pse.sob.materialrequest.notification.DecisionEvent;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RequestServiceTest {
    private final RequestRepository repository = mock(RequestRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RequestService service = new RequestService(repository, events);

    @Test
    void submissionAcceptsQuantitiesAboveStockIncludingZeroStock() {
        var input = new RequestInput("Teacher", "School of Business (SoB)", null, null,
                List.of(new RequestInput.Item(3L, 15), new RequestInput.Item(4L, 2)));
        when(repository.requesterId("teacher@example.test")).thenReturn(2L);
        var pens = new RequestRepository.MaterialRow(3, "Pens", "piece", 10, true);
        var paper = new RequestRepository.MaterialRow(4, "Paper", "ream", 0, true);
        when(repository.lockMaterial(3)).thenReturn(pens);
        when(repository.lockMaterial(4)).thenReturn(paper);
        when(repository.insert(eq(2L), eq(input), anyString())).thenReturn(7L);

        assertThat(service.submit(input, "teacher@example.test").id()).isEqualTo(7L);
        verify(repository).insertItem(7L, pens, 15);
        verify(repository).insertItem(7L, paper, 2);
        verify(repository, never()).deduct(any(), any(), anyLong());
    }

    @Test
    void delayRecordsReasonAndDateWithoutDeductingStock() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "PENDING")));
        when(repository.requesterId("admin@example.test")).thenReturn(1L);
        var date = LocalDate.now(ZoneId.of("Asia/Phnom_Penh")).plusDays(3);

        service.delay(7, "admin@example.test", " Waiting for stock ", date);

        verify(repository).delay(eq(7L), eq(1L), eq("Waiting for stock"), eq(date), any(Instant.class));
        verify(repository, never()).deduct(any(), any(), anyLong());
        verify(events).publishEvent(new DecisionEvent(7, "DELAYED"));
    }

    @Test
    void delayedRequestCanBeApprovedAfterRestock() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "DELAYED")));
        when(repository.requesterId("admin@example.test")).thenReturn(1L);
        var item = new RequestRepository.ItemRow(11, 3, 15);
        var pens = new RequestRepository.MaterialRow(3, "Pens", "piece", 20, true);
        when(repository.items(7)).thenReturn(List.of(item));
        when(repository.lockMaterial(3)).thenReturn(pens);

        service.approve(7, "admin@example.test", LocalDateTime.now(ZoneId.of("Asia/Phnom_Penh")).plusDays(1));

        verify(repository).deduct(pens, item, 1L);
        verify(repository).decide(eq(7L), eq(1L), eq("APPROVED"), isNull(), any(Instant.class), any(Instant.class));
    }

    @Test
    void delayedRequestCanBeRejectedWithoutStockChange() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "DELAYED")));
        when(repository.requesterId("admin@example.test")).thenReturn(1L);

        service.reject(7, "admin@example.test", "Cannot fulfill this request");

        verify(repository, never()).deduct(any(), any(), anyLong());
        verify(repository).decide(eq(7L), eq(1L), eq("REJECTED"), anyString(), isNull(), any(Instant.class));
    }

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
        verify(events).publishEvent(new DecisionEvent(7, "APPROVED"));
    }

    @Test
    void delayRequiresExpectedDateAndCannotBeRepeated() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "PENDING")));
        assertThatThrownBy(() -> service.delay(7, "admin@example.test", "Waiting for stock", null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("required");
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "DELAYED")));
        assertThatThrownBy(() -> service.delay(7, "admin@example.test", "Waiting for stock", LocalDate.now().plusDays(1)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Only pending");
        verify(repository, never()).delay(anyLong(), anyLong(), anyString(), any(), any());
        verifyNoInteractions(events);
    }

    @Test
    void approvalSavesTrimmedInstructions() {
        when(repository.lockRequest(7)).thenReturn(Optional.of(new RequestRepository.RequestRow(7, 2, "PENDING")));
        when(repository.items(7)).thenReturn(List.of());
        service.approve(7, "admin@example.test", LocalDateTime.now().plusDays(1), "  Use side door  ");
        verify(repository).instructions(7, "Use side door");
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
