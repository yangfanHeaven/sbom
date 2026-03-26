package com.sbom.dto;

import lombok.Data;

@Data
public class ComponentDTO {
    private Long id;
    private String name;
    private String version;
    private String supplier;
    private String license;
    private String description;
    private String purl;
    private String cpe;
    private Integer vulnerabilityCount;
}