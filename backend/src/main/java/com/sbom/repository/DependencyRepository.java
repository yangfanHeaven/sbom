package com.sbom.repository;

import com.sbom.entity.Dependency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DependencyRepository extends JpaRepository<Dependency, Long> {
    List<Dependency> findBySbomRecordId(Long sbomId);
    List<Dependency> findBySourceComponentId(Long sourceComponentId);
    List<Dependency> findByTargetComponentId(Long targetComponentId);
}