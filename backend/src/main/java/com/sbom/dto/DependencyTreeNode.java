package com.sbom.dto;

import lombok.Data;
import java.util.List;

@Data
public class DependencyTreeNode {
    private Long componentId;
    private String name;
    private String version;
    private List<DependencyTreeNode> children;
}