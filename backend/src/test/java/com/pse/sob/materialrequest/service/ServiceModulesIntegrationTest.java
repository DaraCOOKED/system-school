package com.pse.sob.materialrequest.service;

import static org.assertj.core.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {"app.bootstrap.admin-name=Test Administrator",
        "app.bootstrap.admin-email=admin@example.test", "app.bootstrap.admin-initial-password=integration-only-password",
        "MAIL_MODE=LOG"})
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_TESTS", matches = "true")
class ServiceModulesIntegrationTest {
    @Autowired ServiceRequestService requests;
    @Autowired ServiceRequestRepository repository;
    @Autowired ServiceAnalyticsRepository analytics;
    @Autowired ServiceRequestExport export;
    @Autowired ArchiveDocumentService documents;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    private static final String ADMIN = "admin@example.test";
    private static final String IN_DECLARATION = "I confirm that the information provided above is accurate and understand that all archived files must be properly recorded when stored them..";
    private static final String OUT_DECLARATION = "I confirm that the information provided above is accurate and understand that all archived files must be properly recorded when retrieved.";
    private static final String RETURN_DECLARATION = "I confirm that the information provided above is accurate and understand that all archived files must be properly recorded when returned.";
    private static final String DISPOSAL_DECLARATION = "I confirm that the information provided above is accurate and understand that all thess files are for disposal (unused anymore).";

    @Test void submitsAllServicesAndTracksArchiveMovements() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                ADMIN, "", AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
        try {
            String eventDate = LocalDate.now(ZoneId.of("Asia/Phnom_Penh")).plusDays(2).toString();
            long event = requests.submit("event-support", Map.of("eventType", "Conference", "eventPurpose", "Planning",
                    "eventDate", eventDate, "eventTime", "09:00", "eventVenue", "OBK1",
                    "eventParticipants", "12", "transportNeeded", "No"), ADMIN).id();
            requests.decide("event-support", event, "APPROVED", null, ADMIN);
            assertThat(analytics.analytics("event-support").get("upcoming")).asList().isNotEmpty();

            long copying = requests.submit("copying", Map.of("role", "Teaching staff", "section", "SoB",
                    "originalPapers", "2", "oneSidedPapers", "0", "twoSidedPapers", "4",
                    "documentType", "Exam, Teacher"), ADMIN).id();
            assertThat(json.readTree((String) repository.detail("copying", copying).get("answers"))
                    .path("twoSidedPapers").asText()).isEqualTo("4");
            assertThat(analytics.analytics("copying").get("paperMonthly")).asList().isNotEmpty();

            long stored = archive("Doc. IN - Storing archived files", Map.of("fileTitle", "Integration file",
                    "academicYear", "AY2026-2027", "boxCount", "1", "storingDate", LocalDateTime.now().withSecond(0).withNano(0).toString(),
                    "remarks", "Test storage", "declaration", IN_DECLARATION));
            requests.decide("archived-files", stored, "APPROVED", null, ADMIN);
            String reference = documents.execute(stored, null, false, ADMIN);
            assertThat(reference).isEqualTo("AFD-" + stored);
            assertThat(jdbc.queryForObject("SELECT state FROM archive_documents WHERE reference = ?", String.class, reference)).isEqualTo("STORED");

            long out = archive("Doc. OUT - Retrieving archived files", Map.of("referenceNumber", reference,
                    "academicYear", "AY2026-2027", "boxCount", "1", "expectedStoringDate", eventDate,
                    "expectedReturningDate", eventDate, "takingOutDate", LocalDateTime.now().withSecond(0).withNano(0).toString(),
                    "remarks", "Test retrieval", "declaration", OUT_DECLARATION));
            requests.decide("archived-files", out, "APPROVED", null, ADMIN);
            documents.execute(out, reference, false, ADMIN);
            assertThatThrownBy(() -> documents.execute(out, reference, false, ADMIN)).hasMessageContaining("already recorded");

            long returned = archive("Doc. RETURNED - Returning back to storage room", Map.of("referenceNumber", reference,
                    "expectedTakingOutDate", eventDate, "returningBackDate", LocalDateTime.now().withSecond(0).withNano(0).toString(),
                    "remarks", "Test return", "declaration", RETURN_DECLARATION));
            requests.decide("archived-files", returned, "APPROVED", null, ADMIN);
            documents.execute(returned, reference, false, ADMIN);

            long disposal = archive("Doc. DISPOSAL - Documents for Disposal", Map.of("fileTitle", "Integration file",
                    "academicYear", "AY2026-2027", "boxCount", "1", "storingDate", LocalDateTime.now().withSecond(0).withNano(0).toString(),
                    "remarks", "Test disposal", "declaration", DISPOSAL_DECLARATION));
            requests.decide("archived-files", disposal, "APPROVED", null, ADMIN);
            assertThatThrownBy(() -> documents.execute(disposal, reference, false, ADMIN)).hasMessageContaining("Confirm disposal");
            documents.execute(disposal, reference, true, ADMIN);
            assertThat(jdbc.queryForObject("SELECT state FROM archive_documents WHERE reference = ?", String.class, reference)).isEqualTo("DISPOSED");
            assertThat(documents.history(reference, null, null, 0, 20)).hasSize(4);
            assertThat(analytics.analytics("archived-files").get("movements")).asList().isNotEmpty();

            var rows = repository.export("copying", new ServiceRequestRepository.Filter(null, null, null, null, Map.of(), null, null));
            try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(export.excel(rows)))) {
                assertThat(workbook.getSheetAt(0).getLastRowNum()).isGreaterThan(0);
            }
            try (var report = new XSSFWorkbook(new ByteArrayInputStream(export.report(
                    repository.export("archived-files", new ServiceRequestRepository.Filter(null, null, null, null,
                            Map.of(), null, null)), analytics.analytics("archived-files"), documents.exportHistory())))) {
                assertThat(report.getSheet("Analytics").getLastRowNum()).isGreaterThan(0);
                assertThat(report.getSheet("File movements").getLastRowNum()).isGreaterThanOrEqualTo(4);
            }
        } finally { SecurityContextHolder.clearContext(); }
    }

    private long archive(String type, Map<String, String> details) {
        var answers = new HashMap<String, Object>(details);
        answers.put("requestType", type);
        answers.put("role", "Academic Officer");
        answers.put("filingType", "Examination");
        return requests.submit("archived-files", answers, ADMIN).id();
    }
}
