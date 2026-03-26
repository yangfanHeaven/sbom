package com.sbom.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "dependencies")
public class Dependency {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sbom_id", nullable = false)
    private SbomRecord sbomRecord;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_component_id")
    private Component sourceComponent;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_component_id")
    private Component targetComponent;
    
    @Column(length = 50)
    private String dependencyType; // runtime, development, test
}