package com.sbom.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SbomDTO {
    private Long id;
    private String name;
    private String version;
    private String format;
    private String description;
    private String creatorUsername;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer componentCount;
    private Integer vulnerabilityCount;
}