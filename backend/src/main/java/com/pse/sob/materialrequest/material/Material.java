package com.pse.sob.materialrequest.material;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "materials")
public class Material {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(name = "category")
    private String category;
    @Column(name = "budget_code")
    private String budgetCode;
    @Column(nullable = false)
    private String unit;
    @Column(name = "description")
    private String description;
    @Column(name = "image_filename")
    private String imageFilename;
    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;
    @Column(name = "low_stock_threshold", nullable = false)
    private int lowStockThreshold;
    @Column(nullable = false)
    private boolean active;
    @Version
    private long version;

    protected Material() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getUnit() { return unit; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getImageFilename() { return imageFilename; }
    public int getStockQuantity() { return stockQuantity; }
    public int getLowStockThreshold() { return lowStockThreshold; }
    public boolean isActive() { return active; }
}
