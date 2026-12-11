package com.pse.sob.materialrequest.material;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface MaterialRepository extends JpaRepository<Material, Long> {
    List<Material> findByActiveTrueOrderByNameAsc();
}
