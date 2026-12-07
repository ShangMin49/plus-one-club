package com.plusoneclub.controller;

import com.plusoneclub.dto.ActivityCreatedResponse;
import com.plusoneclub.dto.ActivityDetailResponse;
import com.plusoneclub.dto.ActivitySummaryResponse;
import com.plusoneclub.dto.CreateActivityRequest;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.service.ActivityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * 活動 REST API 控制器，對應 OpenAPI Activities 標籤。
 */
@RestController
@RequestMapping("/api/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public ResponseEntity<List<ActivitySummaryResponse>> listActivities(
            @RequestParam(required = false) ActivityStatus status,
            @RequestParam(required = false) ActivityCategory category) {
        return ResponseEntity.ok(activityService.listActivities(status, category));
    }

    @PostMapping
    public ResponseEntity<ActivityCreatedResponse> createActivity(
            @Valid @RequestBody CreateActivityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activityService.createActivity(request));
    }

    @GetMapping("/{activityId}")
    public ResponseEntity<ActivityDetailResponse> getActivityDetail(@PathVariable UUID activityId) {
        return ResponseEntity.ok(activityService.getActivityDetail(activityId));
    }

    @PatchMapping("/{activityId}/close")
    public ResponseEntity<ActivitySummaryResponse> closeActivity(
            @PathVariable UUID activityId,
            @RequestHeader(value = "X-Host-Code", required = false) String hostCode) {
        return ResponseEntity.ok(activityService.closeActivity(activityId, hostCode));
    }
}
