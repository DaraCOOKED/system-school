package com.pse.sob.materialrequest.request;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class RequestRepository {
    private final JdbcTemplate jdbc;

    RequestRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    long requesterId(String email) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ? AND active = TRUE", Long.class, email);
    }

    long insert(long requesterId, RequestInput input, String department) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO material_requests (requester_id, you_are, section, other_remarks, requester_email)
                    VALUES (?, ?, ?, ?, (SELECT email FROM users WHERE id = ?))
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, requesterId);
            statement.setString(2, input.position().strip());
            statement.setString(3, department);
            statement.setString(4, input.otherRemarks());
            statement.setLong(5, requesterId);
            return statement;
        }, keys);
        return keys.getKey().longValue();
    }

    MaterialRow lockMaterial(long id) {
        var rows = jdbc.query("""
                SELECT id, name, unit, stock_quantity, active FROM materials WHERE id = ? FOR UPDATE
                """, (row, index) -> new MaterialRow(row.getLong("id"), row.getString("name"),
                row.getString("unit"), row.getInt("stock_quantity"), row.getBoolean("active")), id);
        return rows.stream().findFirst().orElseThrow(() ->
                new com.pse.sob.materialrequest.common.BusinessException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "NOT_FOUND", "Material not found."));
    }

    void insertItem(long requestId, MaterialRow material, int quantity) {
        jdbc.update("""
                INSERT INTO material_request_items (request_id, material_id, quantity, material_name, unit)
                VALUES (?, ?, ?, ?, ?)
                """, requestId, material.id(), quantity, material.name(), material.unit());
    }

    Optional<RequestRow> lockRequest(long id) {
        var rows = jdbc.query("""
                SELECT id, requester_id, status FROM material_requests WHERE id = ? FOR UPDATE
                """, (row, index) -> new RequestRow(row.getLong("id"), row.getLong("requester_id"),
                row.getString("status")), id);
        return rows.stream().findFirst();
    }

    List<ItemRow> items(long requestId) {
        return jdbc.query("""
                SELECT id, material_id, quantity FROM material_request_items
                WHERE request_id = ? ORDER BY material_id
                """, (row, index) -> new ItemRow(row.getLong("id"), row.getLong("material_id"),
                row.getInt("quantity")), requestId);
    }

    void deduct(MaterialRow material, ItemRow item, long adminId) {
        int after = material.stock() - item.quantity();
        jdbc.update("UPDATE materials SET stock_quantity = ?, version = version + 1 WHERE id = ?",
                after, material.id());
        jdbc.update("""
                INSERT INTO stock_movements (material_id, movement_type, quantity_change,
                    quantity_before, quantity_after, request_item_id, performed_by)
                VALUES (?, 'REQUEST_APPROVED', ?, ?, ?, ?, ?)
                """, material.id(), -item.quantity(), material.stock(), after, item.id(), adminId);
    }

    void decide(long requestId, long adminId, String status, String reason, Instant pickupAt, Instant at) {
        jdbc.update("""
                UPDATE material_requests SET status = ?, rejection_reason = ?, decided_by = ?,
                    decided_at = ?, pickup_at = ?, version = version + 1 WHERE id = ?
                """, status, reason, adminId, java.sql.Timestamp.from(at),
                pickupAt == null ? null : java.sql.Timestamp.from(pickupAt), requestId);
        String email = jdbc.queryForObject("""
                SELECT r.requester_email FROM material_requests r
                WHERE r.id = ?
                """, String.class, requestId);
        jdbc.update("""
                INSERT INTO email_notifications (request_id, notification_type, recipient_email, status)
                VALUES (?, ?, ?, 'PENDING')
                """, requestId, status, email);
    }

    void instructions(long id, String instructions) {
        jdbc.update("UPDATE material_requests SET approval_instructions = ? WHERE id = ?", instructions, id);
    }

    void delay(long requestId, long adminId, String reason, LocalDate expectedAvailability, Instant at) {
        jdbc.update("""
                UPDATE material_requests SET status = 'DELAYED', delay_reason = ?,
                    expected_availability = ?, delayed_by = ?, delayed_at = ?,
                    version = version + 1 WHERE id = ?
                """, reason, expectedAvailability == null ? null : java.sql.Date.valueOf(expectedAvailability),
                adminId, java.sql.Timestamp.from(at), requestId);
        String email = jdbc.queryForObject("""
                SELECT r.requester_email FROM material_requests r
                WHERE r.id = ?
                """, String.class, requestId);
        jdbc.update("""
                INSERT INTO email_notifications (request_id, notification_type, recipient_email, status)
                VALUES (?, 'DELAYED', ?, 'PENDING')
                """, requestId, email);
    }

    List<java.util.Map<String, Object>> list(String status, String search,
            java.time.LocalDate from, java.time.LocalDate to, int page, int size) {
        var conditions = new java.util.ArrayList<String>();
        var parameters = new java.util.ArrayList<Object>();
        if (status != null && !status.isBlank()) {
            conditions.add("r.status = ?");
            parameters.add(status);
        }
        if (search != null && !search.isBlank()) {
            conditions.add("(CAST(r.id AS CHAR) LIKE ? OR LOWER(u.full_name) LIKE ?)");
            String term = "%" + search.strip().toLowerCase(java.util.Locale.ROOT) + "%";
            parameters.add(term);
            parameters.add(term);
        }
        if (from != null) {
            conditions.add("r.created_at >= ?");
            parameters.add(from.atStartOfDay().minusHours(7));
        }
        if (to != null) {
            conditions.add("r.created_at < ?");
            parameters.add(to.plusDays(1).atStartOfDay().minusHours(7));
        }
        String where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
        String sql = """
                SELECT r.id, r.status, r.created_at, r.you_are, r.section,
                       u.full_name AS requester_name,
                       (SELECT COUNT(*) FROM material_request_items i WHERE i.request_id = r.id) AS item_count
                FROM material_requests r JOIN users u ON u.id = r.requester_id
                """ + where + " ORDER BY r.created_at DESC, r.id DESC LIMIT ? OFFSET ?";
        parameters.add(size);
        parameters.add(page * size);
        return jdbc.queryForList(sql, parameters.toArray());
    }

    java.util.Map<String, Object> detail(long id) {
        var headers = jdbc.queryForList("""
                SELECT r.id, r.status, r.you_are, r.student_class, r.section, r.other_remarks, r.pickup_at, r.approval_instructions,
                       r.rejection_reason, r.delay_reason, r.expected_availability, r.delayed_at,
                       du.full_name AS delayed_by_name, r.created_at, r.decided_at, u.full_name AS requester_name,
                       r.requester_email
                FROM material_requests r JOIN users u ON u.id = r.requester_id
                LEFT JOIN users du ON du.id = r.delayed_by WHERE r.id = ?
                """, id);
        var header = headers.stream().findFirst().orElseThrow(() ->
                new com.pse.sob.materialrequest.common.BusinessException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "NOT_FOUND", "Request not found."));
        var result = new java.util.LinkedHashMap<String, Object>(header);
        result.put("items", jdbc.queryForList("""
                SELECT i.id, i.material_id, i.material_name, i.unit, i.quantity,
                       m.stock_quantity AS current_stock,
                       GREATEST(i.quantity - m.stock_quantity, 0) AS shortage FROM material_request_items i
                JOIN materials m ON m.id = i.material_id WHERE i.request_id = ? ORDER BY i.material_id
                """, id));
        result.put("email", jdbc.queryForList("""
                SELECT id, notification_type, status, attempt_count, last_error, sent_at, provider_message_id, created_at, updated_at FROM email_notifications
                WHERE request_id = ? ORDER BY id DESC
                """, id));
        return result;
    }

    record MaterialRow(long id, String name, String unit, int stock, boolean active) {}
    record RequestRow(long id, long requesterId, String status) {}
    record ItemRow(long id, long materialId, int quantity) {}
}
