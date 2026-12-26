package com.pse.sob.materialrequest.service;

import com.pse.sob.materialrequest.common.BusinessException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceFormsTest {
    private final ServiceForms forms;

    ServiceFormsTest() throws Exception { forms = new ServiceForms(new ObjectMapper()); }

    @Test
    void eventUsesSessionIdentityAndRequiresOriginalQuestions() {
        var event = forms.get("event-support");
        var answers = forms.clean(event, Map.of("requesterName", "Spoofed",
                "eventType", "Conference", "eventPurpose", "Networking",
                "eventDate", "2026-12-28", "eventTime", "09:00", "eventVenue", "Room 1",
                "eventParticipants", "20", "transportNeeded", "No"), "Actual Requester");
        assertThat(answers.get("requesterName")).isEqualTo("Actual Requester");
        assertThatThrownBy(() -> forms.clean(event, Map.of("eventType", "Conference",
                "eventPurpose", "Networking"), "Actual Requester"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Event date");
    }

    @Test
    void archiveBranchRejectsAnswersFromAnotherRequestType() {
        var archive = forms.get("archived-files");
        var answers = Map.<String, Object>of("requestType", "Doc. RETURNED - Returning back to storage room",
                "role", "Academic Officer", "filingType", "Examination", "referenceNumber", "BOX-1",
                "expectedTakingOutDate", "2026-12-18", "returningBackDate", "2026-12-18T09:00",
                "remarks", "Returned", "declaration", "I confirm that the information provided above is accurate and understand that all archived files must be properly recorded when returned.");
        assertThat(forms.clean(archive, answers, "Requester").get("referenceNumber")).isEqualTo("BOX-1");
        var wrong = new java.util.HashMap<>(answers);
        wrong.put("fileTitle", "Unrelated title");
        assertThatThrownBy(() -> forms.clean(archive, wrong, "Requester"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("does not apply");
    }

    @Test
    void copyingRequiresCountsButAcceptsZeroCopies() {
        var copying = forms.get("copying");
        var answers = Map.<String, Object>of("role", "Student", "section", "SoB",
                "originalPapers", "2", "oneSidedPapers", "0", "twoSidedPapers", "4",
                "documentType", "Exam, Teacher A");
        assertThat(forms.clean(copying, answers, "Student").get("oneSidedPapers")).isEqualTo("0");
        var wrong = new java.util.HashMap<>(answers);
        wrong.put("oneSidedPapers", "-1");
        assertThatThrownBy(() -> forms.clean(copying, wrong, "Student"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Invalid number");
        wrong.put("oneSidedPapers", "0");
        wrong.put("letterProcess", List.of("Other"));
        assertThatThrownBy(() -> forms.clean(copying, wrong, "Student"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("does not apply");
    }
}
