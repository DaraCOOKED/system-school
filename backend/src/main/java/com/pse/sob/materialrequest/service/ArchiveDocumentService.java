package com.pse.sob.materialrequest.service;

import com.pse.sob.materialrequest.common.BusinessException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
class ArchiveDocumentService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    ArchiveDocumentService(JdbcTemplate jdbc, ObjectMapper json) { this.jdbc = jdbc; this.json = json; }

    List<Map<String, Object>> documents(String search, String state, int page, int size) {
        checkPage(page, size);
        if (state != null && !List.of("STORED", "RETRIEVED", "DISPOSED").contains(state)) throw invalid("Invalid document state.");
        String term = search == null ? "" : search.strip();
        if (term.length() > 100) throw invalid("Search is too long.");
        return jdbc.queryForList("""
                SELECT id, reference, title, filing_type, academic_year, location, state, storage_at,
                       DATE_ADD(storage_at, INTERVAL 5 YEAR) AS retention_at,
                       (state = 'STORED' AND DATE_ADD(storage_at, INTERVAL 5 YEAR) <= DATE_ADD(UTC_TIMESTAMP(), INTERVAL 90 DAY)) AS retention_near
                FROM archive_documents
                WHERE (? IS NULL OR state = ?)
                  AND (reference LIKE ? OR LOWER(title) LIKE ?)
                ORDER BY id DESC LIMIT ? OFFSET ?
                """, state, state, "%" + term + "%", "%" + term.toLowerCase() + "%", size, page * size);
    }

    List<Map<String, Object>> history(String search, LocalDate from, LocalDate to, int page, int size) {
        checkPage(page, size);
        if (from != null && to != null && from.isAfter(to)) throw invalid("Invalid date range.");
        String term = search == null ? "" : search.strip();
        if (term.length() > 100) throw invalid("Search is too long.");
        return jdbc.queryForList("""
                SELECT m.id, m.action, m.request_id, m.occurred_at, d.reference, d.title, d.location,
                       u.full_name AS actor_name
                FROM archive_document_movements m
                JOIN archive_documents d ON d.id = m.document_id JOIN users u ON u.id = m.actor_id
                WHERE (d.reference LIKE ? OR LOWER(d.title) LIKE ?)
                  AND (? IS NULL OR m.occurred_at >= ?)
                  AND (? IS NULL OR m.occurred_at < ?)
                ORDER BY m.id DESC LIMIT ? OFFSET ?
                """, "%" + term + "%", "%" + term.toLowerCase() + "%",
                from, from == null ? null : from.atStartOfDay().minusHours(7),
                to, to == null ? null : to.plusDays(1).atStartOfDay().minusHours(7), size, page * size);
    }

    List<Map<String, Object>> exportHistory() {
        return jdbc.queryForList("""
                SELECT m.id, m.action, m.request_id, m.occurred_at, d.reference, d.title,
                       d.filing_type, d.academic_year, d.location, u.full_name AS actor_name
                FROM archive_document_movements m
                JOIN archive_documents d ON d.id = m.document_id JOIN users u ON u.id = m.actor_id
                ORDER BY m.id DESC
                """);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    String execute(long requestId, String documentReference, boolean confirmDisposal, String actorEmail) {
        var requests = jdbc.queryForList("""
                SELECT id, status, answers FROM service_requests
                WHERE id = ? AND service_code = 'archived-files' FOR UPDATE
                """, requestId);
        if (requests.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Archive request not found.");
        var request = requests.getFirst();
        if (!"APPROVED".equals(request.get("status"))) throw conflict("Approve the request before recording document movement.");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM archive_document_movements WHERE request_id = ?", Integer.class, requestId) > 0)
            throw conflict("Movement already recorded for this request.");
        Map<?, ?> answers = json.readValue((String) request.get("answers"), Map.class);
        String requestType = (String) answers.get("requestType");
        String action = requestType.startsWith("Doc. IN") ? "IN" : requestType.startsWith("Doc. OUT") ? "OUT"
                : requestType.startsWith("Doc. RETURNED") ? "RETURNED" : "DISPOSAL";
        long actorId = jdbc.queryForObject("SELECT id FROM users WHERE email = ? AND role = 'ADMIN' AND active = TRUE", Long.class, actorEmail);
        long documentId;
        String reference;
        if (action.equals("IN")) {
            String title = (String) answers.get("fileTitle");
            var local = LocalDateTime.parse((String) answers.get("storingDate"));
            var utc = LocalDateTime.ofInstant(local.atZone(ZoneId.of("Asia/Phnom_Penh")).toInstant(), ZoneOffset.UTC);
            jdbc.update("""
                    INSERT INTO archive_documents (reference, title, filing_type, academic_year, state, storage_at)
                    VALUES (?, ?, ?, ?, 'STORED', ?)
                    """, "AFD-" + requestId, title, answers.get("filingType"), answers.get("academicYear"), utc);
            documentId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            reference = "AFD-" + requestId;
        } else {
            reference = documentReference == null ? "" : documentReference.strip();
            if (reference.isBlank() || reference.length() > 40) throw invalid("Enter the internal document reference.");
            if (!action.equals("DISPOSAL") && !reference.equals(answers.get("referenceNumber")))
                throw invalid("Document reference must match the approved request.");
            if (action.equals("DISPOSAL") && !confirmDisposal) throw invalid("Confirm disposal manually.");
            var documents = jdbc.queryForList("SELECT id, state FROM archive_documents WHERE reference = ? FOR UPDATE", reference);
            if (documents.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Document not found.");
            var document = documents.getFirst();
            String required = action.equals("RETURNED") ? "RETRIEVED" : "STORED";
            if (!required.equals(document.get("state"))) throw conflict("Document is not in the required state.");
            documentId = ((Number) document.get("id")).longValue();
            String next = action.equals("OUT") ? "RETRIEVED" : action.equals("RETURNED") ? "STORED" : "DISPOSED";
            jdbc.update("UPDATE archive_documents SET state = ? WHERE id = ?", next, documentId);
        }
        jdbc.update("INSERT INTO archive_document_movements (document_id, request_id, action, actor_id) VALUES (?, ?, ?, ?)",
                documentId, requestId, action, actorId);
        return reference;
    }

    private void checkPage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw invalid("Invalid page or size.");
    }
    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, "INVALID_DOCUMENT_STATE", message);
    }
}
