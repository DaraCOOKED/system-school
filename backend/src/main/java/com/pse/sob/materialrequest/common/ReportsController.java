package com.pse.sob.materialrequest.common;

import java.sql.Timestamp;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Current inventory and period activity use database values, never frontend estimates. */
@RestController
@RequestMapping("/api/admin/reports")
class ReportsController {
    private static final ZoneId ZONE = ZoneId.of("Asia/Phnom_Penh");
    private final JdbcTemplate jdbc;
    private final ReportExportService exports;

    ReportsController(JdbcTemplate jdbc, ReportExportService exports) { this.jdbc = jdbc; this.exports = exports; }

    @GetMapping("/export.xlsx")
    ResponseEntity<byte[]> excel(@RequestParam(required = false) LocalDate from,
                                 @RequestParam(required = false) LocalDate to,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) Long materialId) throws IOException {
        var data = overview(from, to, category, materialId, null);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=SoB_Report_" + data.get("from") + "_to_" + data.get("to") + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(exports.excel(data));
    }

    @GetMapping("/export.pdf")
    ResponseEntity<byte[]> pdf(@RequestParam(required = false) LocalDate from,
                               @RequestParam(required = false) LocalDate to,
                               @RequestParam(required = false) String category,
                               @RequestParam(required = false) Long materialId) throws IOException {
        var data = overview(from, to, category, materialId, null);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=SoB_Report_" + data.get("from") + "_to_" + data.get("to") + ".pdf")
                .contentType(MediaType.APPLICATION_PDF).body(exports.pdf(data));
    }

    @GetMapping("/overview")
    Map<String, Object> overview(@RequestParam(required = false) LocalDate from,
                                 @RequestParam(required = false) LocalDate to,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) Long materialId,
                                 @RequestParam(required = false) String source) {
        LocalDate start = from == null ? LocalDate.now(ZONE).withDayOfMonth(1) : from;
        LocalDate end = to == null ? LocalDate.now(ZONE) : to;
        if (end.isBefore(start) || start.plusYears(5).isBefore(end))
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PERIOD", "Choose a period of at most five years.");
        if (category != null && !List.of("Hygiene", "Office", "Study").contains(category))
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY", "Choose a valid material category.");
        if (materialId != null && materialId < 1)
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_MATERIAL", "Choose a valid material.");
        if (source != null && !source.isBlank())
            throw new BusinessException(HttpStatus.CONFLICT, "SOURCE_DATA_UNAVAILABLE", "Costing and Donation source balances have not been recorded yet.");
        Timestamp lower = Timestamp.from(start.atStartOfDay(ZONE).toInstant());
        Timestamp upper = Timestamp.from(end.plusDays(1).atStartOfDay(ZONE).toInstant());
        long days = ChronoUnit.DAYS.between(start, end.plusDays(1));
        Timestamp previousLower = Timestamp.from(start.minusDays(days).atStartOfDay(ZONE).toInstant());
        String categoryFilter = (category == null ? "" : " AND m.category = ?")
                + (materialId == null ? "" : " AND m.id = ?");
        Object[] bounds = {lower, upper};
        Object[] stockArgs = args(lower, upper, category, materialId);
        Object[] currentArgs = args(null, null, category, materialId);
        var result = new LinkedHashMap<String, Object>();
        result.put("from", start);
        result.put("to", end);
        result.put("category", category);
        result.put("periodDefinition", "Request status is current for requests submitted in the selected period. Stock activity uses transaction dates in Asia/Phnom_Penh.");
        result.put("materialId", materialId);
        result.put("materialTypes", count("SELECT COUNT(*) FROM materials m WHERE m.active = TRUE" + categoryFilter,
                currentArgs));
        result.put("lowStock", count("SELECT COUNT(*) FROM materials m WHERE m.active = TRUE AND m.stock_quantity > 0 AND m.stock_quantity <= m.low_stock_threshold" + categoryFilter,
                currentArgs));
        result.put("outOfStock", count("SELECT COUNT(*) FROM materials m WHERE m.active = TRUE AND m.stock_quantity = 0" + categoryFilter,
                currentArgs));
        String requestCategory = category == null && materialId == null ? "" : " AND EXISTS (SELECT 1 FROM material_request_items i JOIN materials m ON m.id = i.material_id WHERE i.request_id = r.id"
                + categoryFilter + ")";
        result.put("requests", jdbc.queryForList("""
                SELECT r.status, COUNT(*) AS count FROM material_requests r
                WHERE r.created_at >= ? AND r.created_at < ?
                """ + requestCategory + " GROUP BY r.status ORDER BY r.status",
                stockArgs));
        result.put("previousRequests", jdbc.queryForList("""
                SELECT r.status, COUNT(*) AS count FROM material_requests r
                WHERE r.created_at >= ? AND r.created_at < ?
                """ + requestCategory + " GROUP BY r.status ORDER BY r.status",
                args(previousLower, lower, category, materialId)));
        result.put("movements", jdbc.queryForList("""
                SELECT sm.movement_type, COUNT(*) AS count FROM stock_movements sm
                JOIN materials m ON m.id = sm.material_id
                WHERE sm.created_at >= ? AND sm.created_at < ?
                """ + categoryFilter + " GROUP BY sm.movement_type ORDER BY sm.movement_type",
                stockArgs));
        result.put("previousMovements", jdbc.queryForList("""
                SELECT sm.movement_type, COUNT(*) AS count FROM stock_movements sm
                JOIN materials m ON m.id = sm.material_id
                WHERE sm.created_at >= ? AND sm.created_at < ?
                """ + categoryFilter + " GROUP BY sm.movement_type ORDER BY sm.movement_type",
                args(previousLower, lower, category, materialId)));
        String directionalSql = """
                SELECT CASE WHEN sm.quantity_change > 0 THEN 'STOCK_IN' ELSE 'STOCK_OUT' END AS direction,
                       COUNT(*) AS count
                FROM stock_movements sm JOIN materials m ON m.id = sm.material_id
                WHERE sm.created_at >= ? AND sm.created_at < ?
                """ + categoryFilter + " GROUP BY direction ORDER BY direction";
        result.put("directional", jdbc.queryForList(directionalSql, stockArgs));
        result.put("previousDirectional", jdbc.queryForList(directionalSql,
                args(previousLower, lower, category, materialId)));
        result.put("activity", jdbc.queryForList("""
                SELECT DATE(sm.created_at + INTERVAL 7 HOUR) AS day,
                  SUM(CASE WHEN sm.quantity_change > 0 THEN 1 ELSE 0 END) AS stock_in,
                  SUM(CASE WHEN sm.quantity_change < 0 THEN 1 ELSE 0 END) AS stock_out
                FROM stock_movements sm JOIN materials m ON m.id = sm.material_id
                WHERE sm.created_at >= ? AND sm.created_at < ?
                """ + categoryFilter + " GROUP BY day ORDER BY day", stockArgs));
        result.put("mostRequested", jdbc.queryForList("""
                SELECT i.material_id, i.material_name, i.unit, COUNT(DISTINCT i.request_id) AS request_count,
                       SUM(i.quantity) AS requested_quantity
                FROM material_request_items i JOIN material_requests r ON r.id = i.request_id
                JOIN materials m ON m.id = i.material_id
                WHERE r.created_at >= ? AND r.created_at < ?
                """ + categoryFilter + " GROUP BY i.material_id, i.material_name, i.unit "
                + "ORDER BY request_count DESC, i.material_name LIMIT 10",
                stockArgs));
        result.put("categoryDemand", jdbc.queryForList("""
                SELECT m.category, COUNT(DISTINCT i.request_id) AS request_count
                FROM material_request_items i JOIN materials m ON m.id = i.material_id
                JOIN material_requests r ON r.id = i.request_id
                WHERE r.created_at >= ? AND r.created_at < ? AND m.category IS NOT NULL
                """ + categoryFilter + " GROUP BY m.category ORDER BY m.category", stockArgs));
        result.put("consumption", jdbc.queryForList("""
                SELECT DATE(sm.created_at + INTERVAL 7 HOUR) AS day,
                  COUNT(*) AS transaction_count, SUM(-sm.quantity_change) AS quantity
                FROM stock_movements sm JOIN materials m ON m.id = sm.material_id
                WHERE sm.created_at >= ? AND sm.created_at < ? AND sm.movement_type = 'REQUEST_APPROVED'
                """ + categoryFilter + " GROUP BY day ORDER BY day", stockArgs));
        result.put("reorder", jdbc.queryForList("""
                SELECT m.id, m.name, m.unit, m.category, m.image_filename, m.stock_quantity, m.low_stock_threshold,
                  COALESCE((SELECT SUM(-sm.quantity_change) FROM stock_movements sm
                    WHERE sm.material_id = m.id AND sm.movement_type = 'REQUEST_APPROVED'
                    AND sm.created_at >= ? AND sm.created_at < ?), 0) AS recent_consumption
                FROM materials m WHERE m.active = TRUE AND m.stock_quantity <= m.low_stock_threshold
                """ + categoryFilter + " ORDER BY m.stock_quantity, m.name LIMIT 20",
                stockArgs));
        result.put("sourceDataAvailable", false);
        return result;
    }

    private int count(String sql, Object[] args) { return jdbc.queryForObject(sql, Integer.class, args); }

    private Object[] args(Timestamp lower, Timestamp upper, String category, Long materialId) {
        var values = new java.util.ArrayList<Object>();
        if (lower != null) { values.add(lower); values.add(upper); }
        if (category != null) values.add(category);
        if (materialId != null) values.add(materialId);
        return values.toArray();
    }
}
