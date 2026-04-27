package com.example.safeapi.controller;

import com.example.safeapi.common.Result;
import com.example.safeapi.service.BlacklistService;
import com.example.safeapi.service.IpRateLimitService;
import com.example.safeapi.service.SignatureService;
import com.example.safeapi.util.IpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TestController {
    
    private final IpRateLimitService ipRateLimitService;
    private final SignatureService signatureService;
    private final BlacklistService blacklistService;
    
    @GetMapping("/health")
    public Result<String> health() {
        return Result.success("服务正常运行");
    }
    
    @GetMapping("/protected")
    public Result<Map<String, Object>> protectedEndpoint(HttpServletRequest request) {
        String clientIp = IpUtil.getClientIp(request);
        Long remainingRequests = ipRateLimitService.getRemainingRequests(clientIp);
        
        Map<String, Object> data = new HashMap<>();
        data.put("message", "这是受保护的接口");
        data.put("clientIp", clientIp);
        data.put("remainingRequests", remainingRequests);
        data.put("timestamp", System.currentTimeMillis());
        
        return Result.success(data);
    }
    
    @PostMapping("/protected/data")
    public Result<Map<String, Object>> protectedDataEndpoint(
            @RequestBody Map<String, Object> requestBody,
            HttpServletRequest request) {
        String clientIp = IpUtil.getClientIp(request);
        Long remainingRequests = ipRateLimitService.getRemainingRequests(clientIp);
        
        Map<String, Object> data = new HashMap<>();
        data.put("message", "数据处理成功");
        data.put("clientIp", clientIp);
        data.put("remainingRequests", remainingRequests);
        data.put("receivedData", requestBody);
        
        return Result.success(data);
    }
    
    @GetMapping("/test/signature")
    public Result<Map<String, Object>> generateTestSignature(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String action) {
        Map<String, String> params = new HashMap<>();
        
        if (userId != null) {
            params.put("userId", userId);
        } else {
            params.put("userId", "test_user_001");
        }
        
        if (action != null) {
            params.put("action", action);
        } else {
            params.put("action", "query");
        }
        
        params.put("timestamp", String.valueOf(System.currentTimeMillis()));
        params.put("nonce", UUID.randomUUID().toString().replace("-", ""));
        
        String sign = signatureService.generateTestSignature(params);
        params.put("sign", sign);
        
        Map<String, Object> result = new HashMap<>();
        result.put("params", params);
        result.put("urlExample", buildUrlExample(params));
        
        return Result.success(result);
    }
    
    @GetMapping("/admin/blacklist")
    public Result<Set<Object>> getBlacklist() {
        return Result.success(blacklistService.getAllBlacklistedIps());
    }
    
    @PostMapping("/admin/blacklist/add")
    public Result<String> addToBlacklist(
            @RequestParam String ip,
            @RequestParam(required = false, defaultValue = "-1") long expireSeconds) {
        blacklistService.addToBlacklist(ip, expireSeconds);
        return Result.success("IP已添加到黑名单");
    }
    
    @PostMapping("/admin/blacklist/remove")
    public Result<String> removeFromBlacklist(@RequestParam String ip) {
        blacklistService.removeFromBlacklist(ip);
        return Result.success("IP已从黑名单移除");
    }
    
    @PostMapping("/admin/unban")
    public Result<String> unbanIp(@RequestParam String ip) {
        ipRateLimitService.unbanIp(ip);
        return Result.success("IP已解除临时封禁");
    }
    
    private String buildUrlExample(Map<String, String> params) {
        StringBuilder sb = new StringBuilder("/api/protected?");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
        }
        if (sb.length() > 0) {
            sb.setLength(sb.length() - 1);
        }
        return sb.toString();
    }
}