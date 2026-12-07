package com.plusoneclub.controller;

import com.plusoneclub.dto.ActivityTemplateCreatedResponse;
import com.plusoneclub.dto.ActivityTemplateResponse;
import com.plusoneclub.dto.CreateTemplateRequest;
import com.plusoneclub.dto.TemplateConfigResponse;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.service.TemplateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * 團購範本 REST API 控制器，對應 OpenAPI Templates 標籤。
 */
@RestController
@RequestMapping("/api/templates")
public class TemplateController {

    private final TemplateService templateService;

    public TemplateController(TemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping("/config")
    public ResponseEntity<TemplateConfigResponse> getTemplateConfig() {
        return ResponseEntity.ok(templateService.getConfig());
    }

    @GetMapping
    public ResponseEntity<List<ActivityTemplateResponse>> listTemplates(
            @RequestParam(required = false) ActivityCategory category) {
        return ResponseEntity.ok(templateService.listTemplates(category));
    }

    @PostMapping
    public ResponseEntity<ActivityTemplateCreatedResponse> createTemplate(
            @Valid @RequestBody CreateTemplateRequest request,
            @RequestHeader(value = "X-Admin-Code", required = false) String adminCode) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(templateService.createTemplate(request, adminCode));
    }

    @GetMapping("/{templateId}")
    public ResponseEntity<ActivityTemplateResponse> getTemplate(@PathVariable UUID templateId) {
        return ResponseEntity.ok(templateService.getTemplate(templateId));
    }

    @PutMapping("/{templateId}")
    public ResponseEntity<ActivityTemplateResponse> updateTemplate(
            @PathVariable UUID templateId,
            @Valid @RequestBody CreateTemplateRequest request,
            @RequestHeader(value = "X-Admin-Code", required = false) String adminCode,
            @RequestHeader(value = "X-Template-Code", required = false) String templateCode) {
        return ResponseEntity.ok(templateService.updateTemplate(templateId, request, adminCode, templateCode));
    }

    @DeleteMapping("/{templateId}")
    public ResponseEntity<Void> deleteTemplate(
            @PathVariable UUID templateId,
            @RequestHeader(value = "X-Admin-Code", required = false) String adminCode,
            @RequestHeader(value = "X-Template-Code", required = false) String templateCode) {
        templateService.deleteTemplate(templateId, adminCode, templateCode);
        return ResponseEntity.noContent().build();
    }
}
