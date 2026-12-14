package com.pse.sob.materialrequest.material;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/materials")
class MaterialController {
    private final MaterialRepository materials;

    MaterialController(MaterialRepository materials) {
        this.materials = materials;
    }

    record MaterialView(long id, String name, String unit, String category, String description, String imageUrl) {
        static MaterialView from(Material material) {
            return new MaterialView(material.getId(), material.getName(), material.getUnit(),
                    material.getCategory(), material.getDescription(),
                    material.getImageFilename() == null ? null : "/api/materials/" + material.getId() + "/image");
        }
    }

    @GetMapping
    List<MaterialView> list() {
        return materials.findByActiveTrueOrderByNameAsc().stream().map(MaterialView::from).toList();
    }
}
