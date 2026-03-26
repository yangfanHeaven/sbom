package com.sbom.controller;

import com.sbom.dto.*;
import com.sbom.entity.User;
import com.sbom.service.AuthService;
import com.sbom.service.SbomService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sbom")
public class SbomController {
    
    private final SbomService sbomService;
    private final AuthService authService;
    
    public SbomController(SbomService sbomService, AuthService authService) {
        this.sbomService = sbomService;
        this.authService = authService;
    }
    
    @GetMapping
    public ResponseEntity<Page<SbomDTO>> getAllSboms(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        Sort sort = sortDir.equalsIgnoreCase("asc") ? 
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        
        Page<SbomDTO> sboms = sbomService.getAllSboms(PageRequest.of(page, size, sort));
        return ResponseEntity.ok(sboms);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<SbomDTO> getSbomById(@PathVariable Long id) {
        return ResponseEntity.ok(sbomService.getSbomById(id));
    }
    
    @PostMapping
    public ResponseEntity<SbomDTO> createSbom(
            @RequestBody CreateSbomRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        User creator = authService.getCurrentUser(userDetails.getUsername());
        return ResponseEntity.ok(sbomService.createSbom(request, creator));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<SbomDTO> updateSbom(
            @PathVariable Long id,
            @RequestBody CreateSbomRequest request) {
        
        return ResponseEntity.ok(sbomService.updateSbom(id, request));
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSbom(@PathVariable Long id) {
        sbomService.deleteSbom(id);
        return ResponseEntity.noContent().build();
    }
    
    // Component endpoints
    @GetMapping("/{id}/components")
    public ResponseEntity<List<ComponentDTO>> getComponents(@PathVariable Long id) {
        return ResponseEntity.ok(sbomService.getComponentsBySbomId(id));
    }
    
    @PostMapping("/{id}/components")
    public ResponseEntity<ComponentDTO> addComponent(
            @PathVariable Long id,
            @RequestBody ComponentDTO componentDTO) {
        
        return ResponseEntity.ok(sbomService.addComponent(id, componentDTO));
    }
    
    @DeleteMapping("/components/{componentId}")
    public ResponseEntity<Void> deleteComponent(@PathVariable Long componentId) {
        sbomService.deleteComponent(componentId);
        return ResponseEntity.noContent().build();
    }
    
    // Vulnerability endpoints
    @GetMapping("/{id}/vulnerabilities")
    public ResponseEntity<List<VulnerabilityDTO>> getVulnerabilities(@PathVariable Long id) {
        return ResponseEntity.ok(sbomService.getVulnerabilitiesBySbomId(id));
    }
}