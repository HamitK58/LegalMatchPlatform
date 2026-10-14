package com.hamitk.legalmatchplatform.repository;

import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExpertiseAreaRepository extends JpaRepository<ExpertiseArea, Long> {
    // Yapay zekanın döndürdüğü kategori ismini büyük/küçük harf duyarsız olarak arar
    Optional<ExpertiseArea> findByNameIgnoreCase(String name);
}