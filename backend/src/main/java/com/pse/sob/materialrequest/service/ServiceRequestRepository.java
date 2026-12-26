package com.pse.sob.materialrequest.service;

import com.pse.sob.materialrequest.common.BusinessException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class ServiceRequestRepository {
    record Requester(long id, String name, String email) {}
    record Filter(String status, String search, LocalDate from, LocalDate to,
                  Map<String, String> answers, LocalDate eventFrom, LocalDate eventTo) {}

    private final JdbcTemplate jdbc;
    ServiceRequestRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    Requester requester(String email) {
        var rows = jdbc.queryForList("SELECT id, full_name, email FROM users WHERE email = ? AND active = TRUE", email);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Account unavailable.");
        var row = rows.getFirst();
        return new Requester(((Number) row.get("id")).longValue(), (String) row.get("full_name"), (String) row.get("email"));
    }

    long create(String code, Requester requester, String summary, String answers) {
        jdbc.update("""
            INSERT INTO service_requests (service_code, requester_id, requester_name, requester_email, summary, answers)
            VALUES (?, ?, ?, ?, ?, ?)
            """, code, requester.id(), requester.name(), requester.email(), summary, answers);
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO service_request_history (request_id, status, actor_id) VALUES (?, 'PENDING', ?)", id, requester.id());
        return id;
    }

    List<Map<String, Object>> list(String code, Filter filter, int page, int size) {
        var query = filtered(code, filter);
        query.parameters().add(size);
        query.parameters().add(page * size);
        return jdbc.queryForList("""
            SELECT id, service_code, requester_name, summary, status, created_at, decided_at, answers
            FROM service_requests
            """ + query.where() + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?", query.parameters().toArray());
    }

    List<Map<String, Object>> export(String code, Filter filter) {
        var query = filtered(code, filter);
        return jdbc.queryForList("""
            SELECT id, service_code, requester_name, requester_email, summary, status, created_at, decided_at, decision_reason, answers
            FROM service_requests
            """ + query.where() + " ORDER BY created_at DESC, id DESC", query.parameters().toArray());
    }

    Map<String, Object> detail(String code, long id) {
        var rows = jdbc.queryForList("""
            SELECT r.id, r.service_code, r.requester_name, r.requester_email, r.summary, r.answers,
                   r.status, r.decision_reason, r.decided_at, r.created_at, u.full_name AS decided_by_name
            FROM service_requests r LEFT JOIN users u ON u.id = r.decided_by
            WHERE r.service_code = ? AND r.id = ?
            """, code, id);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Request not found.");
        return rows.getFirst();
    }

    Map<String, Object> lock(String code, long id) {
        var rows = jdbc.queryForList("SELECT id, status, requester_email FROM service_requests WHERE service_code = ? AND id = ? FOR UPDATE", code, id);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Request not found.");
        return rows.getFirst();
    }

    void decide(long id, String status, String reason, long adminId) {
        jdbc.update("""
            UPDATE service_requests SET status = ?, decision_reason = ?, decided_by = ?, decided_at = UTC_TIMESTAMP(6)
            WHERE id = ? AND status = 'PENDING'
            """, status, reason, adminId, id);
        jdbc.update("INSERT INTO service_request_history (request_id, status, reason, actor_id) VALUES (?, ?, ?, ?)",
                id, status, reason, adminId);
        jdbc.update("INSERT INTO service_request_notifications (request_id, recipient_email) SELECT id, requester_email FROM service_requests WHERE id = ?", id);
    }

    List<Map<String, Object>> history(long id) {
        return jdbc.queryForList("""
            SELECT h.id, h.status, h.reason, h.created_at, u.full_name AS actor_name
            FROM service_request_history h JOIN users u ON u.id = h.actor_id
            WHERE h.request_id = ? ORDER BY h.id ASC
            """, id);
    }

    List<Map<String, Object>> notifications(long id) {
        return jdbc.queryForList("""
            SELECT id, status, attempt_count, provider_message_id, last_error, sent_at
            FROM service_request_notifications WHERE request_id = ? ORDER BY id DESC
            """, id);
    }

    Map<String, Object> summary(String code) {
        return jdbc.queryForMap("""
            SELECT COUNT(*) AS total,
                   SUM(status = 'PENDING') AS pending,
                   SUM(status = 'APPROVED') AS approved,
                   SUM(status = 'REJECTED') AS rejected
            FROM service_requests WHERE service_code = ?
            """, code);
    }

    private Query filtered(String code, Filter filter) {
        var conditions = new ArrayList<String>();
        var parameters = new ArrayList<Object>();
        conditions.add("service_code = ?"); parameters.add(code);
        if (filter.status() != null && !filter.status().isBlank()) {
            conditions.add("status = ?"); parameters.add(filter.status());
        }
        if (filter.search() != null && !filter.search().isBlank()) {
            conditions.add("(CAST(id AS CHAR) LIKE ? OR LOWER(requester_name) LIKE ? OR LOWER(summary) LIKE ? OR LOWER(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.section'))) LIKE ? OR LOWER(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.fileTitle'))) LIKE ?)");
            String term = "%" + filter.search().strip().toLowerCase(java.util.Locale.ROOT) + "%";
            parameters.add(term); parameters.add(term); parameters.add(term); parameters.add(term); parameters.add(term);
        }
        if (filter.from() != null) {
            conditions.add("created_at >= ?"); parameters.add(filter.from().atStartOfDay().minusHours(7));
        }
        if (filter.to() != null) {
            conditions.add("created_at < ?"); parameters.add(filter.to().plusDays(1).atStartOfDay().minusHours(7));
        }
        for (var entry : filter.answers().entrySet()) {
            conditions.add("JSON_UNQUOTE(JSON_EXTRACT(answers, ?)) = ?");
            parameters.add("$." + entry.getKey()); parameters.add(entry.getValue());
        }
        if (filter.eventFrom() != null) {
            conditions.add("JSON_UNQUOTE(JSON_EXTRACT(answers, '$.eventDate')) >= ?");
            parameters.add(filter.eventFrom().toString());
        }
        if (filter.eventTo() != null) {
            conditions.add("JSON_UNQUOTE(JSON_EXTRACT(answers, '$.eventDate')) <= ?");
            parameters.add(filter.eventTo().toString());
        }
        return new Query("WHERE " + String.join(" AND ", conditions), parameters);
    }

    private record Query(String where, ArrayList<Object> parameters) {}
}
