package com.sbom.controller;

import com.sbom.dto.DependencyTreeNode;
import com.sbom.service.DependencyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sbom")
public class DependencyController {
    
    private final DependencyService dependencyService;
    
    public DependencyController(DependencyService dependencyService) {
        this.dependencyService = dependencyService;
    }
    
    @GetMapping("/{id}/dependency-tree")
    public ResponseEntity<DependencyTreeNode> getDependencyTree(@PathVariable Long id) {
        return ResponseEntity.ok(dependencyService.getDependencyTree(id));
    }
    
    @GetMapping("/{id}/dependency-graph")
    public ResponseEntity<Map<String, Object>> getDependencyGraph(@PathVariable Long id) {
        return ResponseEntity.ok(dependencyService.getDependencyGraph(id));
    }
}