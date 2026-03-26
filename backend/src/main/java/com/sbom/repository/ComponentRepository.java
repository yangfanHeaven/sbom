package com.sbom.repository;

import com.sbom.entity.Component;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ComponentRepository extends JpaRepository<Component, Long> {
    List<Component> findBySbomRecordId(Long sbomId);
    
    @Query("SELECT c FROM Component c LEFT JOIN FETCH c.vulnerabilities WHERE c.id = :id")
    Optional<Component> findByIdWithVulnerabilities(Long id);
    
    @Query("SELECT c FROM Component c LEFT JOIN FETCH c.dependsOn LEFT JOIN FETCH c.dependentOn WHERE c.id = :id")
    Optional<Component> findByIdWithDependencies(Long id);
}