package com.sbom.service;

import com.sbom.dto.*;
import com.sbom.entity.*;
import com.sbom.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SbomService {
    
    private final SbomRepository sbomRepository;
    private final ComponentRepository componentRepository;
    private final DependencyRepository dependencyRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    
    public SbomService(SbomRepository sbomRepository, ComponentRepository componentRepository,
                       DependencyRepository dependencyRepository, VulnerabilityRepository vulnerabilityRepository) {
        this.sbomRepository = sbomRepository;
        this.componentRepository = componentRepository;
        this.dependencyRepository = dependencyRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
    }
    
    public Page<SbomDTO> getAllSboms(Pageable pageable) {
        return sbomRepository.findAll(pageable).map(this::toDTO);
    }
    
    public SbomDTO getSbomById(Long id) {
        SbomRecord sbom = sbomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("SBOM not found"));
        return toDTO(sbom);
    }
    
    @Transactional
    public SbomDTO createSbom(CreateSbomRequest request, User creator) {
        SbomRecord sbom = new SbomRecord();
        sbom.setName(request.getName());
        sbom.setVersion(request.getVersion());
        sbom.setFormat(request.getFormat());
        sbom.setDescription(request.getDescription());
        sbom.setCreator(creator);
        
        SbomRecord saved = sbomRepository.save(sbom);
        return toDTO(saved);
    }
    
    @Transactional
    public SbomDTO updateSbom(Long id, CreateSbomRequest request) {
        SbomRecord sbom = sbomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("SBOM not found"));
        
        sbom.setName(request.getName());
        sbom.setVersion(request.getVersion());
        sbom.setFormat(request.getFormat());
        sbom.setDescription(request.getDescription());
        
        SbomRecord updated = sbomRepository.save(sbom);
        return toDTO(updated);
    }
    
    @Transactional
    public void deleteSbom(Long id) {
        if (!sbomRepository.existsById(id)) {
            throw new RuntimeException("SBOM not found");
        }
        sbomRepository.deleteById(id);
    }
    
    public List<ComponentDTO> getComponentsBySbomId(Long sbomId) {
        return componentRepository.findBySbomRecordId(sbomId).stream()
                .map(this::toComponentDTO)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public ComponentDTO addComponent(Long sbomId, ComponentDTO componentDTO) {
        SbomRecord sbom = sbomRepository.findById(sbomId)
                .orElseThrow(() -> new RuntimeException("SBOM not found"));
        
        Component component = new Component();
        component.setSbomRecord(sbom);
        component.setName(componentDTO.getName());
        component.setVersion(componentDTO.getVersion());
        component.setSupplier(componentDTO.getSupplier());
        component.setLicense(componentDTO.getLicense());
        component.setDescription(componentDTO.getDescription());
        component.setPurl(componentDTO.getPurl());
        component.setCpe(componentDTO.getCpe());
        
        Component saved = componentRepository.save(component);
        return toComponentDTO(saved);
    }
    
    @Transactional
    public void deleteComponent(Long id) {
        if (!componentRepository.existsById(id)) {
            throw new RuntimeException("Component not found");
        }
        componentRepository.deleteById(id);
    }
    
    public List<VulnerabilityDTO> getVulnerabilitiesBySbomId(Long sbomId) {
        return vulnerabilityRepository.findByComponentSbomRecordId(sbomId).stream()
                .map(this::toVulnerabilityDTO)
                .collect(Collectors.toList());
    }
    
    public List<VulnerabilityDTO> getVulnerabilitiesByComponentId(Long componentId) {
        return vulnerabilityRepository.findByComponentId(componentId).stream()
                .map(this::toVulnerabilityDTO)
                .collect(Collectors.toList());
    }
    
    private SbomDTO toDTO(SbomRecord sbom) {
        SbomDTO dto = new SbomDTO();
        dto.setId(sbom.getId());
        dto.setName(sbom.getName());
        dto.setVersion(sbom.getVersion());
        dto.setFormat(sbom.getFormat());
        dto.setDescription(sbom.getDescription());
        dto.setCreatedAt(sbom.getCreatedAt());
        dto.setUpdatedAt(sbom.getUpdatedAt());
        
        if (sbom.getCreator() != null) {
            dto.setCreatorUsername(sbom.getCreator().getUsername());
        }
        
        if (sbom.getComponents() != null) {
            dto.setComponentCount(sbom.getComponents().size());
            int vulnCount = sbom.getComponents().stream()
                    .mapToInt(c -> c.getVulnerabilities() != null ? c.getVulnerabilities().size() : 0)
                    .sum();
            dto.setVulnerabilityCount(vulnCount);
        } else {
            dto.setComponentCount(0);
            dto.setVulnerabilityCount(0);
        }
        
        return dto;
    }
    
    private ComponentDTO toComponentDTO(Component component) {
        ComponentDTO dto = new ComponentDTO();
        dto.setId(component.getId());
        dto.setName(component.getName());
        dto.setVersion(component.getVersion());
        dto.setSupplier(component.getSupplier());
        dto.setLicense(component.getLicense());
        dto.setDescription(component.getDescription());
        dto.setPurl(component.getPurl());
        dto.setCpe(component.getCpe());
        
        if (component.getVulnerabilities() != null) {
            dto.setVulnerabilityCount(component.getVulnerabilities().size());
        } else {
            dto.setVulnerabilityCount(0);
        }
        
        return dto;
    }
    
    private VulnerabilityDTO toVulnerabilityDTO(Vulnerability vuln) {
        VulnerabilityDTO dto = new VulnerabilityDTO();
        dto.setId(vuln.getId());
        dto.setCveId(vuln.getCveId());
        dto.setCvssScore(vuln.getCvssScore());
        dto.setSeverity(vuln.getSeverity());
        dto.setDescription(vuln.getDescription());
        dto.setFixedVersion(vuln.getFixedVersion());
        
        if (vuln.getComponent() != null) {
            dto.setComponentName(vuln.getComponent().getName());
        }
        
        return dto;
    }
}