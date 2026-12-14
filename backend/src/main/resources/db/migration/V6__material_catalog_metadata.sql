ALTER TABLE materials
    ADD COLUMN category VARCHAR(20) NULL AFTER name,
    ADD COLUMN budget_code VARCHAR(40) NULL AFTER category,
    ADD COLUMN description VARCHAR(500) NULL AFTER unit,
    ADD COLUMN image_filename VARCHAR(100) NULL AFTER description,
    ADD INDEX idx_materials_category_active (category, active),
    ADD CONSTRAINT chk_materials_category CHECK (category IS NULL OR category IN ('Hygiene', 'Office', 'Study'));
