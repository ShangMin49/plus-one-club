package com.plusoneclub.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 系統健康檢查控制器，供容器與反向代理探針確認服務狀態。
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    /**
     * 回傳服務健康狀態。
     *
     * @return HTTP 200 與 {@code {"status": "UP"}}
     */
    @GetMapping
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}
