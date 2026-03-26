package com.sbom.dto;

import lombok.Data;

@Data
public class CreateSbomRequest {
    private String name;
    private String version;
    private String format;
    private String description;
}