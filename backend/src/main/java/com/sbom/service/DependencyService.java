package com.sbom.service;

import com.sbom.dto.DependencyTreeNode;
import com.sbom.entity.*;
import com.sbom.repository.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class DependencyService {
    
    private final SbomRepository sbomRepository;
    private final ComponentRepository componentRepository;
    private final DependencyRepository dependencyRepository;
    
    public DependencyService(SbomRepository sbomRepository, ComponentRepository componentRepository,
                             DependencyRepository dependencyRepository) {
        this.sbomRepository = sbomRepository;
        this.componentRepository = componentRepository;
        this.dependencyRepository = dependencyRepository;
    }
    
    public DependencyTreeNode getDependencyTree(Long sbomId) {
        if (!sbomRepository.existsById(sbomId)) {
            throw new RuntimeException("SBOM not found");
        }
        
        List<Component> components = componentRepository.findBySbomRecordId(sbomId);
        List<Dependency> dependencies = dependencyRepository.findBySbomRecordId(sbomId);
        
        // Find root components (not depended upon by others)
        Set<Long> targetIds = dependencies.stream()
                .map(d -> d.getTargetComponent().getId())
                .collect(Collectors.toSet());
        
        List<Component> roots = components.stream()
                .filter(c -> !targetIds.contains(c.getId()))
                .collect(Collectors.toList());
        
        if (roots.isEmpty() && !components.isEmpty()) {
            roots.add(components.get(0));
        }
        
        Map<Long, List<Component>> childrenMap = new HashMap<>();
        for (Dependency dep : dependencies) {
            Long sourceId = dep.getSourceComponent().getId();
            Long targetId = dep.getTargetComponent().getId();
            childrenMap.computeIfAbsent(sourceId, k -> new ArrayList<>())
                    .add(components.stream().filter(c -> c.getId().equals(targetId)).findFirst().orElse(null));
        }
        
        List<DependencyTreeNode> children = new ArrayList<>();
        for (Component root : roots) {
            children.add(buildTreeNode(root, childrenMap, new HashSet<>()));
        }
        
        DependencyTreeNode rootNode = new DependencyTreeNode();
        rootNode.setComponentId(0L);
        rootNode.setName("Root");
        rootNode.setVersion("");
        rootNode.setChildren(children);
        
        return rootNode;
    }
    
    private DependencyTreeNode buildTreeNode(Component component, Map<Long, List<Component>> childrenMap, 
                                             Set<Long> visited) {
        if (visited.contains(component.getId())) {
            return null;
        }
        visited.add(component.getId());
        
        DependencyTreeNode node = new DependencyTreeNode();
        node.setComponentId(component.getId());
        node.setName(component.getName());
        node.setVersion(component.getVersion());
        
        List<Component> children = childrenMap.getOrDefault(component.getId(), Collections.emptyList());
        List<DependencyTreeNode> childNodes = new ArrayList<>();
        for (Component child : children) {
            if (child != null) {
                DependencyTreeNode childNode = buildTreeNode(child, childrenMap, visited);
                if (childNode != null) {
                    childNodes.add(childNode);
                }
            }
        }
        node.setChildren(childNodes);
        
        return node;
    }
    
    public Map<String, Object> getDependencyGraph(Long sbomId) {
        if (!sbomRepository.existsById(sbomId)) {
            throw new RuntimeException("SBOM not found");
        }
        
        List<Component> components = componentRepository.findBySbomRecordId(sbomId);
        List<Dependency> dependencies = dependencyRepository.findBySbomRecordId(sbomId);
        
        // Build nodes
        List<Map<String, Object>> nodes = components.stream()
                .map(c -> {
                    Map<String, Object> node = new HashMap<>();
                    node.put("id", c.getId());
                    node.put("name", c.getName());
                    node.put("version", c.getVersion());
                    node.put("license", c.getLicense());
                    
                    // Count vulnerabilities
                    int vulnCount = c.getVulnerabilities() != null ? c.getVulnerabilities().size() : 0;
                    node.put("vulnerabilityCount", vulnCount);
                    
                    // Determine severity based on vulnerabilities
                    if (vulnCount > 0) {
                        node.put("hasVulnerabilities", true);
                    } else {
                        node.put("hasVulnerabilities", false);
                    }
                    
                    return node;
                })
                .collect(Collectors.toList());
        
        // Build edges
        List<Map<String, Object>> edges = dependencies.stream()
                .map(d -> {
                    Map<String, Object> edge = new HashMap<>();
                    edge.put("source", d.getSourceComponent().getId());
                    edge.put("target", d.getTargetComponent().getId());
                    edge.put("type", d.getDependencyType());
                    return edge;
                })
                .collect(Collectors.toList());
        
        Map<String, Object> graph = new HashMap<>();
        graph.put("nodes", nodes);
        graph.put("edges", edges);
        
        return graph;
    }
}