package com.pse.sob.materialrequest.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class ServiceAnalyticsRepository {
    private final JdbcTemplate jdbc;

    ServiceAnalyticsRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    Map<String, Object> analytics(String code) {
        var result = new LinkedHashMap<String, Object>();
        result.put("status", jdbc.queryForList("""
                SELECT status AS label, COUNT(*) AS total FROM service_requests
                WHERE service_code = ? GROUP BY status ORDER BY status
                """, code));
        result.put("monthly", jdbc.queryForList("""
                SELECT DATE_FORMAT(DATE_ADD(created_at, INTERVAL 7 HOUR), '%Y-%m') AS label,
                       COUNT(*) AS total FROM service_requests WHERE service_code = ?
                GROUP BY label ORDER BY label DESC LIMIT 24
                """, code));
        if (code.equals("event-support")) {
            result.put("types", answerCounts(code, "eventType"));
            result.put("transport", answerCounts(code, "transportNeeded"));
            result.put("letters", jdbc.queryForList("""
                    SELECT choice.label, COUNT(*) AS total FROM service_requests r,
                    JSON_TABLE(r.answers, '$.letterProcess[*]' COLUMNS(label VARCHAR(100) PATH '$')) choice
                    WHERE r.service_code = ? GROUP BY choice.label ORDER BY total DESC
                    """, code));
            result.put("participants", jdbc.queryForObject("""
                    SELECT COALESCE(SUM(CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.eventParticipants')) AS UNSIGNED)), 0)
                    FROM service_requests WHERE service_code = ?
                    """, Long.class, code));
            result.put("upcoming", jdbc.queryForList("""
                    SELECT id, requester_name, summary, status,
                           JSON_UNQUOTE(JSON_EXTRACT(answers, '$.eventDate')) AS event_date,
                           JSON_UNQUOTE(JSON_EXTRACT(answers, '$.eventVenue')) AS venue
                    FROM service_requests WHERE service_code = ? AND status = 'APPROVED'
                      AND JSON_UNQUOTE(JSON_EXTRACT(answers, '$.eventDate')) >= ?
                    ORDER BY event_date, id LIMIT 10
                    """, code, LocalDate.now(ZoneId.of("Asia/Phnom_Penh")).toString()));
        } else if (code.equals("archived-files")) {
            result.put("types", answerCounts(code, "requestType"));
            result.put("filings", answerCounts(code, "filingType"));
            result.put("years", answerCounts(code, "academicYear"));
            result.put("documents", jdbc.queryForList("SELECT state AS label, COUNT(*) AS total FROM archive_documents GROUP BY state"));
            result.put("movements", jdbc.queryForList("""
                    SELECT CONCAT(DATE_FORMAT(DATE_ADD(occurred_at, INTERVAL 7 HOUR), '%Y-%m'), ' ', action) AS label,
                           COUNT(*) AS total FROM archive_document_movements
                    GROUP BY label ORDER BY label DESC LIMIT 48
                    """));
            result.put("outstanding", jdbc.queryForObject("SELECT COUNT(*) FROM archive_documents WHERE state = 'RETRIEVED'", Long.class));
        } else {
            result.put("departments", copyVolume("section"));
            result.put("roles", copyVolume("role"));
            result.put("quantities", jdbc.queryForMap("""
                    SELECT COALESCE(SUM(CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.originalPapers')) AS UNSIGNED)), 0) AS originals,
                           COALESCE(SUM(CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.oneSidedPapers')) AS UNSIGNED)), 0) AS single_sided,
                           COALESCE(SUM(CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.twoSidedPapers')) AS UNSIGNED)), 0) AS double_sided
                    FROM service_requests WHERE service_code = ?
                    """, code));
            result.put("paperMonthly", jdbc.queryForList("""
                    SELECT DATE_FORMAT(DATE_ADD(created_at, INTERVAL 7 HOUR), '%Y-%m') AS label,
                           COALESCE(SUM(CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.oneSidedPapers')) AS UNSIGNED)
                               + CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.twoSidedPapers')) AS UNSIGNED)), 0) AS total
                    FROM service_requests WHERE service_code = ? GROUP BY label ORDER BY label DESC LIMIT 24
                    """, code));
        }
        return result;
    }

    private List<Map<String, Object>> answerCounts(String code, String key) {
        String path = "$." + key;
        return jdbc.queryForList("""
                SELECT JSON_UNQUOTE(JSON_EXTRACT(answers, ?)) AS label, COUNT(*) AS total
                FROM service_requests WHERE service_code = ? AND JSON_EXTRACT(answers, ?) IS NOT NULL
                GROUP BY label ORDER BY total DESC
                """, path, code, path);
    }

    private List<Map<String, Object>> copyVolume(String key) {
        String path = "$." + key;
        return jdbc.queryForList("""
                SELECT JSON_UNQUOTE(JSON_EXTRACT(answers, ?)) AS label,
                       COALESCE(SUM(CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.oneSidedPapers')) AS UNSIGNED)
                           + CAST(JSON_UNQUOTE(JSON_EXTRACT(answers, '$.twoSidedPapers')) AS UNSIGNED)), 0) AS total
                FROM service_requests WHERE service_code = 'copying'
                GROUP BY label ORDER BY total DESC
                """, path);
    }
}
