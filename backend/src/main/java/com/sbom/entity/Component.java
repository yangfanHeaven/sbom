package com.sbom.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.util.List;

@Data
@Entity
@Table(name = "components")
public class Component {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sbom_id", nullable = false)
    private SbomRecord sbomRecord;
    
    @Column(nullable = false)
    private String name;
    
    @Column(length = 100)
    private String version;
    
    @Column(length = 255)
    private String supplier;
    
    @Column(length = 100)
    private String license;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(length = 255)
    private String purl; // Package URL
    
    @Column(length = 255)
    private String cpe; // Common Platform Enumeration
    
    @OneToMany(mappedBy = "component", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Vulnerability> vulnerabilities;
    
    @OneToMany(mappedBy = "targetComponent", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Dependency> dependentOn; // Components that depend on this
    
    @OneToMany(mappedBy = "sourceComponent", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Dependency> dependsOn; // Components this depends on
}