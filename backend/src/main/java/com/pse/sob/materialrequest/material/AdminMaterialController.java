package com.pse.sob.materialrequest.material;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.pse.sob.materialrequest.common.BusinessException;

@RestController
@RequestMapping("/api/admin/materials")
class AdminMaterialController {
    private final JdbcTemplate jdbc;

    AdminMaterialController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    record MaterialInput(@NotBlank @Size(max = 255) String name,
                         @NotBlank @Size(max = 100) String unit,
                         @Min(0) int lowStockThreshold, @Min(0) int initialStock,
                         String category, @Size(max = 40) String budgetCode,
                         @Size(max = 500) String description) {}
    record MaterialEdit(@NotBlank @Size(max = 255) String name,
                        @NotBlank @Size(max = 100) String unit,
                        @Min(0) int lowStockThreshold, boolean active,
                        String category, @Size(max = 40) String budgetCode,
                        @Size(max = 500) String description) {}
    record Adjustment(@NotBlank String type, @NotNull Integer quantityChange, String reason) {}

    @GetMapping
    List<Map<String, Object>> list(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) throw invalid("Invalid page or size.");
        return jdbc.queryForList("""
                SELECT id, name, category, budget_code, unit, description, image_filename,
                       stock_quantity, low_stock_threshold, active
                FROM materials ORDER BY name LIMIT ? OFFSET ?
                """, size, page * size);
    }

    @PostMapping
    @Transactional
    Map<String, Object> create(@Valid @RequestBody MaterialInput input, Authentication auth) {
        checkCategory(input.category());
        jdbc.update("""
                INSERT INTO materials (name, category, budget_code, unit, description,
                    stock_quantity, low_stock_threshold, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, TRUE)
                """, input.name().strip(), input.category(), blankToNull(input.budgetCode()),
                input.unit().strip(), blankToNull(input.description()), input.initialStock(), input.lowStockThreshold());
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        if (input.initialStock() > 0) {
            jdbc.update("""
                    INSERT INTO stock_movements (material_id, movement_type, quantity_change,
                        quantity_before, quantity_after, performed_by)
                    VALUES (?, 'INITIAL', ?, 0, ?, (SELECT id FROM users WHERE email = ?))
                    """, id, input.initialStock(), input.initialStock(), auth.getName());
        }
        return Map.of("id", id);
    }

    @PutMapping("/{id}")
    @Transactional
    void edit(@PathVariable long id, @Valid @RequestBody MaterialEdit input) {
        checkCategory(input.category());
        int updated = jdbc.update("""
                UPDATE materials SET name = ?, category = ?, budget_code = ?, unit = ?, description = ?,
                    low_stock_threshold = ?, active = ?,
                    version = version + 1 WHERE id = ?
                """, input.name().strip(), input.category(), blankToNull(input.budgetCode()),
                input.unit().strip(), blankToNull(input.description()), input.lowStockThreshold(), input.active(), id);
        if (updated == 0) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Material not found.");
    }

    @PostMapping("/{id}/stock-adjustments")
    @Transactional
    void adjust(@PathVariable long id, @Valid @RequestBody Adjustment input, Authentication auth) {
        if (!input.type().equals("RESTOCK") && !input.type().equals("ADJUSTMENT")) throw invalid("Invalid movement type.");
        int change = input.quantityChange();
        String reason = input.reason() == null ? "" : input.reason().strip();
        if (change == 0 || (input.type().equals("RESTOCK") && change < 0)
                || (input.type().equals("ADJUSTMENT") && reason.isEmpty())) throw invalid("Invalid stock change.");
        var stock = jdbc.queryForList("SELECT stock_quantity FROM materials WHERE id = ? FOR UPDATE", Integer.class, id);
        if (stock.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Material not found.");
        int before = stock.getFirst();
        long after = (long) before + change;
        if (after < 0 || after > Integer.MAX_VALUE) throw new BusinessException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Stock cannot go below zero.");
        jdbc.update("UPDATE materials SET stock_quantity = ?, version = version + 1 WHERE id = ?", after, id);
        jdbc.update("""
                INSERT INTO stock_movements (material_id, movement_type, quantity_change,
                    quantity_before, quantity_after, reason, performed_by)
                VALUES (?, ?, ?, ?, ?, ?, (SELECT id FROM users WHERE email = ?))
                """, id, input.type(), change, before, after, reason.isEmpty() ? null : reason, auth.getName());
    }

    @GetMapping("/{id}/movements")
    List<Map<String, Object>> movements(@PathVariable long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) throw invalid("Invalid page or size.");
        return jdbc.queryForList("""
                SELECT id, movement_type, quantity_change, quantity_before, quantity_after,
                    reason, created_at FROM stock_movements WHERE material_id = ?
                ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?
                """, id, size, page * size);
    }

    @GetMapping("/movements")
    List<Map<String, Object>> allMovements(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long materialId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String movementType,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (page < 0 || size < 1 || size > 100 || (materialId != null && materialId < 1)
                || (search != null && search.length() > 100)
                || (movementType != null && !List.of("INITIAL", "RESTOCK", "ADJUSTMENT", "REQUEST_APPROVED").contains(movementType))
                || (from != null && to != null && from.isAfter(to)))
            throw invalid("Invalid movement filter or page.");
        var conditions = new java.util.ArrayList<String>();
        var parameters = new java.util.ArrayList<Object>();
        if (materialId != null) {
            conditions.add("sm.material_id = ?");
            parameters.add(materialId);
        }
        if (search != null && !search.isBlank()) {
            conditions.add("(LOWER(m.name) LIKE ? OR CAST(sm.id AS CHAR) LIKE ? OR CAST(ri.request_id AS CHAR) LIKE ?)");
            String term = "%" + search.strip().toLowerCase(java.util.Locale.ROOT) + "%";
            parameters.add(term);
            parameters.add(term);
            parameters.add(term);
        }
        if (movementType != null) {
            conditions.add("sm.movement_type = ?");
            parameters.add(movementType);
        }
        if (from != null) {
            conditions.add("sm.created_at >= ?");
            parameters.add(from.atStartOfDay().minusHours(7));
        }
        if (to != null) {
            conditions.add("sm.created_at < ?");
            parameters.add(to.plusDays(1).atStartOfDay().minusHours(7));
        }
        String sql = """
                SELECT sm.id, sm.material_id, m.name AS material_name, m.unit,
                    sm.movement_type, sm.quantity_change, sm.quantity_before,
                    sm.quantity_after, sm.reason, sm.created_at,
                    ri.request_id
                FROM stock_movements sm
                JOIN materials m ON m.id = sm.material_id
                LEFT JOIN material_request_items ri ON ri.id = sm.request_item_id
                """ + (conditions.isEmpty() ? "" : "WHERE " + String.join(" AND ", conditions) + " ")
                + "ORDER BY sm.created_at DESC, sm.id DESC LIMIT ? OFFSET ?";
        parameters.add(size);
        parameters.add(page * size);
        return jdbc.queryForList(sql, parameters.toArray());
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    private void checkCategory(String category) {
        if (category != null && !List.of("Hygiene", "Office", "Study").contains(category))
            throw invalid("Category must be Hygiene, Office or Study.");
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
