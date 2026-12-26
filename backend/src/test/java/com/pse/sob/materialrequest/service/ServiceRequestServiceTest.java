package com.pse.sob.materialrequest.service;

import com.pse.sob.materialrequest.common.BusinessException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ServiceRequestServiceTest {
    private final ServiceRequestRepository repository = mock(ServiceRequestRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final ServiceRequestService service;

    ServiceRequestServiceTest() throws Exception {
        service = new ServiceRequestService(new ServiceForms(new ObjectMapper()), repository,
                new ObjectMapper(), events);
    }

    @Test
    void submissionSavesRealRequesterAndReference() {
        when(repository.requester("teacher@example.test"))
                .thenReturn(new ServiceRequestRepository.Requester(2, "Teacher", "teacher@example.test"));
        when(repository.create(eq("event-support"), any(), eq("Conference"), anyString())).thenReturn(42L);
        var created = service.submit("event-support", Map.of("eventType", "Conference",
                "eventPurpose", "Networking", "eventDate", "2026-12-28", "eventTime", "09:00",
                "eventVenue", "Room 1", "eventParticipants", "20", "transportNeeded", "No"), "teacher@example.test");
        assertThat(created.reference()).isEqualTo("ES-0042");
        verify(repository).create(eq("event-support"), any(), eq("Conference"), contains("Teacher"));
    }

    @Test
    void copyingSubmissionKeepsBothQuantities() {
        when(repository.requester("teacher@example.test"))
                .thenReturn(new ServiceRequestRepository.Requester(2, "Teacher", "teacher@example.test"));
        when(repository.create(eq("copying"), any(), eq("Exam, Teacher"), anyString())).thenReturn(43L);
        var created = service.submit("copying", Map.of("role", "Teaching staff", "section", "SoB",
                "originalPapers", "2", "oneSidedPapers", "0", "twoSidedPapers", "7",
                "documentType", "Exam, Teacher"), "teacher@example.test");
        assertThat(created.reference()).isEqualTo("CP-0043");
        verify(repository).create(eq("copying"), any(), anyString(), contains("\"twoSidedPapers\":\"7\""));
    }

    @Test
    void archiveSubmissionSnapshotsRequesterEmail() {
        when(repository.requester("teacher@example.test"))
                .thenReturn(new ServiceRequestRepository.Requester(2, "Teacher", "teacher@example.test"));
        when(repository.create(eq("archived-files"), any(), anyString(), anyString())).thenReturn(44L);
        var created = service.submit("archived-files", Map.of(
                "requestType", "Doc. RETURNED - Returning back to storage room", "role", "Academic Officer",
                "filingType", "Examination", "referenceNumber", "AFD-1", "expectedTakingOutDate", "2026-12-28",
                "returningBackDate", "2026-12-28T09:00", "remarks", "Returned",
                "declaration", "I confirm that the information provided above is accurate and understand that all archived files must be properly recorded when returned."),
                "teacher@example.test");
        assertThat(created.reference()).isEqualTo("AF-0044");
        verify(repository).create(eq("archived-files"), any(), anyString(), contains("teacher@example.test"));
    }

    @Test
    void decisionIsFinalAndRepeatedActionQueuesNoSecondEmail() {
        when(repository.lock("copying", 7)).thenReturn(Map.of("status", "APPROVED"));
        assertThatThrownBy(() -> service.decide("copying", 7, "REJECTED", "Cannot fulfil", "admin@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("already been decided");
        verify(repository, never()).decide(anyLong(), anyString(), any(), anyLong());
        verifyNoInteractions(events);
    }

    @Test
    void invalidDecisionStopsBeforeDatabaseMutation() {
        assertThatThrownBy(() -> service.decide("copying", 7, null, null, "admin@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Invalid decision");
        assertThatThrownBy(() -> service.decide("copying", 7, "REJECTED", " no ", "admin@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("5 and 500");
        verifyNoInteractions(repository, events);
    }

    @Test
    void approvedRequestRecordsDecisionAndQueuesNotificationEvent() {
        when(repository.lock("copying", 7)).thenReturn(Map.of("status", "PENDING"));
        when(repository.requester("admin@example.test"))
                .thenReturn(new ServiceRequestRepository.Requester(1, "Admin", "admin@example.test"));
        service.decide("copying", 7, "APPROVED", "Ready tomorrow", "admin@example.test");
        verify(repository).decide(7, "APPROVED", "Ready tomorrow", 1);
        verify(events).publishEvent(new ServiceDecisionEvent(7));
    }
}
