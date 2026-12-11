package com.pse.sob.materialrequest.config;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Profile("dev & !prod & !test")
class DevSeedRepository {

    private final JdbcTemplate jdbc;

    DevSeedRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    long lockAdmin() {
        return jdbc.queryForObject("SELECT id FROM users WHERE admin_slot = 1 FOR UPDATE", Long.class);
    }

    boolean teacherExists(String email) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM users WHERE email = ?)", Boolean.class, email));
    }

    void insertTeacher(String name, String email, String hash) {
        jdbc.update("""
                INSERT INTO users (full_name, email, password_hash, role)
                VALUES (?, ?, ?, 'TEACHER')
                """, name, email, hash);
    }

    List<SeedMaterial> lockUnstockedSampleMaterials() {
        return jdbc.query("""
                SELECT m.id, m.name
                FROM materials m
                WHERE m.name COLLATE utf8mb4_bin IN ('A4 copy paper', 'Whiteboard marker')
                  AND m.stock_quantity = 0
                  AND NOT EXISTS (SELECT 1 FROM stock_movements s WHERE s.material_id = m.id)
                ORDER BY m.id
                FOR UPDATE
                """, (row, index) -> new SeedMaterial(row.getLong("id"), row.getString("name")));
    }

    void addInitialStock(long materialId, int quantity, long adminId) {
        jdbc.update("""
                UPDATE materials SET stock_quantity = ?, version = version + 1 WHERE id = ?
                """, quantity, materialId);
        jdbc.update("""
                INSERT INTO stock_movements
                    (material_id, movement_type, quantity_change, quantity_before, quantity_after, performed_by)
                VALUES (?, 'INITIAL', ?, 0, ?, ?)
                """, materialId, quantity, quantity, adminId);
    }

    record SeedMaterial(long id, String name) {
    }
}
