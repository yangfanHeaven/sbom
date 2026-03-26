package com.sbom.service;

import com.sbom.entity.*;
import com.sbom.repository.*;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.*;

@Service
public class ImportExportService {
    
    private final SbomRepository sbomRepository;
    private final ComponentRepository componentRepository;
    private final DependencyRepository dependencyRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    
    public ImportExportService(SbomRepository sbomRepository, ComponentRepository componentRepository,
                               DependencyRepository dependencyRepository, VulnerabilityRepository vulnerabilityRepository) {
        this.sbomRepository = sbomRepository;
        this.componentRepository = componentRepository;
        this.dependencyRepository = dependencyRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
    }
    
    @Transactional
    public SbomRecord importSbom(MultipartFile file, String format, User creator) throws Exception {
        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }
        
        String filename = file.getOriginalFilename();
        String detectedFormat = detectFormat(filename, format);
        
        SbomRecord sbom = new SbomRecord();
        sbom.setName(extractNameFromFilename(filename));
        sbom.setFormat(detectedFormat);
        sbom.setCreator(creator);
        
        switch (detectedFormat.toUpperCase()) {
            case "SPDX":
                return importSpdx(file, sbom);
            case "CYCLONEDX":
                return importCycloneDx(file, sbom);
            case "SWID":
                return importSwid(file, sbom);
            default:
                throw new RuntimeException("Unsupported format: " + detectedFormat);
        }
    }
    
    private String detectFormat(String filename, String format) {
        if (format != null && !format.isEmpty()) {
            return format.toUpperCase();
        }
        if (filename != null) {
            String lower = filename.toLowerCase();
            if (lower.contains("spdx")) return "SPDX";
            if (lower.contains("cyclonedx") || lower.contains("bom")) return "CYCLONEDX";
            if (lower.contains("swid")) return "SWID";
        }
        return "JSON";
    }
    
    private String extractNameFromFilename(String filename) {
        if (filename == null) return "Untitled";
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex > 0) {
            return filename.substring(0, dotIndex);
        }
        return filename;
    }
    
    private SbomRecord importSpdx(MultipartFile file, SbomRecord sbom) throws Exception {
        try (InputStream inputStream = file.getInputStream()) {
            SAXReader reader = new SAXReader();
            Document document = reader.read(inputStream);
            Element root = document.getRootElement();
            
            // Extract SBOM metadata
            String docName = root.elementText("name");
            if (docName != null && !docName.isEmpty()) {
                sbom.setName(docName);
            }
            
            // Extract creation info
            Element creationInfo = root.element("creationInfo");
            if (creationInfo != null) {
                String version = creationInfo.elementText("version");
                if (version != null) {
                    sbom.setVersion(version);
                }
            }
            
            SbomRecord saved = sbomRepository.save(sbom);
            
            // Extract packages (components)
            Element packages = root.element("packages");
            if (packages != null) {
                for (Object pkgObj : packages.elements("package")) {
                    Element pkgElement = (Element) pkgObj;
                    Component component = parseSpdxPackage(pkgElement, saved);
                    componentRepository.save(component);
                }
            }
            
            return saved;
        }
    }
    
    private Component parseSpdxPackage(Element pkgElement, SbomRecord sbom) {
        Component component = new Component();
        component.setSbomRecord(sbom);
        
        Element nameElement = pkgElement.element("name");
        if (nameElement != null) {
            component.setName(nameElement.getText());
        }
        
        Element versionElement = pkgElement.element("versionInfo");
        if (versionElement != null) {
            component.setVersion(versionElement.getText());
        }
        
        Element supplierElement = pkgElement.element("supplier");
        if (supplierElement != null) {
            component.setSupplier(supplierElement.getText());
        }
        
        Element licenseElement = pkgElement.element("licenseConcluded");
        if (licenseElement != null) {
            component.setLicense(licenseElement.getText());
        }
        
        Element descElement = pkgElement.element("description");
        if (descElement != null) {
            component.setDescription(descElement.getText());
        }
        
        // Extract external references for PURL
        Element extRefs = pkgElement.element("externalRefs");
        if (extRefs != null) {
            for (Object refObj : extRefs.elements("externalRef")) {
                Element ref = (Element) refObj;
                String refType = ref.elementText("referenceType");
                if (refType != null && refType.contains("purl")) {
                    component.setPurl(ref.elementText("referenceLocator"));
                }
            }
        }
        
        return component;
    }
    
    private SbomRecord importCycloneDx(MultipartFile file, SbomRecord sbom) throws Exception {
        try (InputStream inputStream = file.getInputStream()) {
            SAXReader reader = new SAXReader();
            Document document = reader.read(inputStream);
            Element root = document.getRootElement();
            
            // Extract metadata
            Element metadata = root.element("metadata");
            if (metadata != null) {
                Element comp = metadata.element("component");
                if (comp != null) {
                    String name = comp.attributeValue("name");
                    String version = comp.attributeValue("version");
                    if (name != null && !name.isEmpty()) {
                        sbom.setName(name);
                    }
                    if (version != null) {
                        sbom.setVersion(version);
                    }
                }
            }
            
            SbomRecord saved = sbomRepository.save(sbom);
            
            // Extract components
            Element components = root.element("components");
            if (components != null) {
                for (Object compObj : components.elements("component")) {
                    Element compElement = (Element) compObj;
                    Component component = parseCycloneDxComponent(compElement, saved);
                    componentRepository.save(component);
                }
            }
            
            return saved;
        }
    }
    
    private Component parseCycloneDxComponent(Element compElement, SbomRecord sbom) {
        Component component = new Component();
        component.setSbomRecord(sbom);
        
        component.setName(compElement.attributeValue("name"));
        component.setVersion(compElement.attributeValue("version"));
        component.setSupplier(compElement.attributeValue("supplier"));
        
        Element licenseElement = compElement.element("license");
        if (licenseElement != null) {
            component.setLicense(licenseElement.attributeValue("name"));
        }
        
        Element descElement = compElement.element("description");
        if (descElement != null) {
            component.setDescription(descElement.getText());
        }
        
        // Extract purl
        Element purlElement = compElement.element("purl");
        if (purlElement != null) {
            component.setPurl(purlElement.getText());
        }
        
        // Extract CPE
        Element cpeElement = compElement.element("cpe");
        if (cpeElement != null) {
            component.setCpe(cpeElement.getText());
        }
        
        return component;
    }
    
    private SbomRecord importSwid(MultipartFile file, SbomRecord sbom) throws Exception {
        try (InputStream inputStream = file.getInputStream()) {
            SAXReader reader = new SAXReader();
            Document document = reader.read(inputStream);
            Element root = document.getRootElement();
            
            // Extract TagId as name
            String tagId = root.attributeValue("tagId");
            if (tagId != null && !tagId.isEmpty()) {
                sbom.setName(tagId);
            }
            
            String version = root.attributeValue("version");
            if (version != null) {
                sbom.setVersion(version);
            }
            
            SbomRecord saved = sbomRepository.save(sbom);
            
            // Extract Entity (supplier info)
            Element entity = root.element("Entity");
            if (entity != null) {
                String entityName = entity.attributeValue("name");
                Component component = new Component();
                component.setSbomRecord(saved);
                component.setName(saved.getName());
                component.setVersion(saved.getVersion());
                component.setSupplier(entityName);
                componentRepository.save(component);
            }
            
            return saved;
        }
    }
    
    public String exportSbom(Long sbomId, String format) {
        SbomRecord sbom = sbomRepository.findById(sbomId)
                .orElseThrow(() -> new RuntimeException("SBOM not found"));
        
        List<Component> components = componentRepository.findBySbomRecordId(sbomId);
        
        String exportFormat = format != null ? format.toUpperCase() : sbom.getFormat();
        
        switch (exportFormat) {
            case "SPDX":
                return exportSpdx(sbom, components);
            case "CYCLONEDX":
                return exportCycloneDx(sbom, components);
            case "SWID":
                return exportSwid(sbom, components);
            default:
                return exportJson(sbom, components);
        }
    }
    
    private String exportSpdx(SbomRecord sbom, List<Component> components) {
        StringBuilder sb = new StringBuilder();
        sb.append("SPDXVersion: SPDX-2.3\n");
        sb.append("DataLicense: CC0-1.0\n");
        sb.append("SPDXID: SPDXRef-DOCUMENT\n");
        sb.append("DocumentName: ").append(sbom.getName()).append("\n");
        sb.append("DocumentNamespace: https://sbom.example.com/").append(sbom.getId()).append("\n");
        
        if (sbom.getCreator() != null) {
            sb.append("Creator: Tool: SBOM Platform\n");
            sb.append("Creator: Person: ").append(sbom.getCreator().getUsername()).append("\n");
        }
        
        sb.append("\n---\n\n");
        
        for (Component comp : components) {
            sb.append("PackageName: ").append(comp.getName()).append("\n");
            if (comp.getVersion() != null) {
                sb.append("PackageVersion: ").append(comp.getVersion()).append("\n");
            }
            if (comp.getSupplier() != null) {
                sb.append("PackageSupplier: ").append(comp.getSupplier()).append("\n");
            }
            if (comp.getLicense() != null) {
                sb.append("PackageLicenseConcluded: ").append(comp.getLicense()).append("\n");
            }
            if (comp.getPurl() != null) {
                sb.append("ExternalRef: PACKAGE_MANAGER pkg:").append(comp.getPurl()).append("\n");
            }
            sb.append("SPDXID: SPDXRef-Package-").append(comp.getId()).append("\n\n");
        }
        
        return sb.toString();
    }
    
    private String exportCycloneDx(SbomRecord sbom, List<Component> components) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<bom xmlns=\"http://cyclonedx.org/schema/bom/1.5\" serialNumber=\"urn:uuid:")
            .append(UUID.randomUUID()).append("\" version=\"1\">\n");
        sb.append("  <metadata>\n");
        sb.append("    <timestamp>").append(new Date()).append("</timestamp>\n");
        sb.append("    <component type=\"application\" name=\"").append(sbom.getName()).append("\"");
        if (sbom.getVersion() != null) {
            sb.append(" version=\"").append(sbom.getVersion()).append("\"");
        }
        sb.append("/>\n");
        sb.append("  </metadata>\n");
        sb.append("  <components>\n");
        
        for (Component comp : components) {
            sb.append("    <component type=\"library\" name=\"").append(comp.getName()).append("\"");
            if (comp.getVersion() != null) {
                sb.append(" version=\"").append(comp.getVersion()).append("\"");
            }
            sb.append(">\n");
            if (comp.getSupplier() != null) {
                sb.append("      <supplier>").append(comp.getSupplier()).append("</supplier>\n");
            }
            if (comp.getLicense() != null) {
                sb.append("      <license name=\"").append(comp.getLicense()).append("\"/>\n");
            }
            if (comp.getPurl() != null) {
                sb.append("      <purl>").append(comp.getPurl()).append("</purl>\n");
            }
            if (comp.getCpe() != null) {
                sb.append("      <cpe>").append(comp.getCpe()).append("</cpe>\n");
            }
            sb.append("    </component>\n");
        }
        
        sb.append("  </components>\n");
        sb.append("</bom>\n");
        
        return sb.toString();
    }
    
    private String exportSwid(SbomRecord sbom, List<Component> components) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<SoftwareIdentity xmlns=\"http://standards.iso.org/iso/19770/-2/2015/schema.xsd\"\n");
        sb.append("  tagId=\"").append(sbom.getName()).append("\"\n");
        sb.append("  name=\"").append(sbom.getName()).append("\"\n");
        if (sbom.getVersion() != null) {
            sb.append("  version=\"").append(sbom.getVersion()).append("\"\n");
        }
        sb.append("  tagVersion=\"1\"\n");
        sb.append("  patchLevel=\"1\">\n");
        
        if (sbom.getCreator() != null) {
            sb.append("  <Entity name=\"").append(sbom.getCreator().getUsername()).append("\" role=\"creator\"/>\n");
        }
        
        sb.append("</SoftwareIdentity>\n");
        
        return sb.toString();
    }
    
    private String exportJson(SbomRecord sbom, List<Component> components) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"id\": ").append(sbom.getId()).append(",\n");
        sb.append("  \"name\": \"").append(sbom.getName()).append("\",\n");
        sb.append("  \"version\": \"").append(sbom.getVersion() != null ? sbom.getVersion() : "").append("\",\n");
        sb.append("  \"format\": \"").append(sbom.getFormat() != null ? sbom.getFormat() : "JSON").append("\",\n");
        sb.append("  \"components\": [\n");
        
        for (int i = 0; i < components.size(); i++) {
            Component comp = components.get(i);
            sb.append("    {\n");
            sb.append("      \"name\": \"").append(comp.getName()).append("\",\n");
            sb.append("      \"version\": \"").append(comp.getVersion() != null ? comp.getVersion() : "").append("\",\n");
            sb.append("      \"supplier\": \"").append(comp.getSupplier() != null ? comp.getSupplier() : "").append("\",\n");
            sb.append("      \"license\": \"").append(comp.getLicense() != null ? comp.getLicense() : "").append("\",\n");
            sb.append("      \"purl\": \"").append(comp.getPurl() != null ? comp.getPurl() : "").append("\"\n");
            sb.append("    }");
            if (i < components.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        
        sb.append("  ]\n");
        sb.append("}\n");
        
        return sb.toString();
    }
}