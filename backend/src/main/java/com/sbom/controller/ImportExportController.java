package com.sbom.controller;

import com.sbom.entity.User;
import com.sbom.service.AuthService;
import com.sbom.service.ImportExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ImportExportController {
    
    private final ImportExportService importExportService;
    private final AuthService authService;
    
    public ImportExportController(ImportExportService importExportService, AuthService authService) {
        this.importExportService = importExportService;
        this.authService = authService;
    }
    
    @PostMapping("/sbom/import")
    public ResponseEntity<?> importSbom(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "format", required = false) String format,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        try {
            User creator = authService.getCurrentUser(userDetails.getUsername());
            var sbom = importExportService.importSbom(file, format, creator);
            
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", sbom.getId());
            response.put("name", sbom.getName());
            response.put("format", sbom.getFormat());
            response.put("message", "SBOM imported successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/sbom/{id}/export")
    public ResponseEntity<String> exportSbom(
            @PathVariable Long id,
            @RequestParam(value = "format", required = false) String format) {
        
        try {
            String content = importExportService.exportSbom(id, format);
            
            String mediaType = "JSON".equalsIgnoreCase(format) ? 
                    MediaType.APPLICATION_JSON_VALUE : MediaType.APPLICATION_XML_VALUE;
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"sbom-" + id + "." + 
                            (format != null ? format.toLowerCase() : "json") + "\"")
                    .contentType(MediaType.parseMediaType(mediaType))
                    .body(content);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
}