package com.sbom.repository;

import com.sbom.entity.SbomRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface SbomRepository extends JpaRepository<SbomRecord, Long> {
    Page<SbomRecord> findByCreatorId(Long creatorId, Pageable pageable);
    
    @Query("SELECT s FROM SbomRecord s LEFT JOIN FETCH s.creator WHERE s.id = :id")
    Optional<SbomRecord> findByIdWithCreator(Long id);
    
    List<SbomRecord> findByCreatorIdOrderByCreatedAtDesc(Long creatorId);
}