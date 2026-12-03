package com.office.yancao.controller;

import com.office.yancao.untils.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 服务和网络连通性检查，不依赖数据库和 MQTT。
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", "yancao");
        data.put("status", "UP");
        data.put("time", LocalDateTime.now().toString());
        return Result.success(data);
    }
}
