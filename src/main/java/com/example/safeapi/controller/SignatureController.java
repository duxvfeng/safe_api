package com.example.safeapi.controller;

import com.example.safeapi.common.Result;
import com.example.safeapi.service.SignatureService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/sign")
@RequiredArgsConstructor
public class SignatureController {
    
    private final SignatureService signatureService;
    
    @GetMapping("/generate")
    public Result<Map<String, Object>> generateGetSignature(HttpServletRequest request) {
        Map<String, String> params = extractRequestParams(request);
        
        return generateSignature(params);
    }
    
    @PostMapping("/generate")
    public Result<Map<String, Object>> generatePostSignature(
            @RequestBody(required = false) Map<String, Object> bodyParams,
            HttpServletRequest request) {
        Map<String, String> params = extractRequestParams(request);
        
        if (bodyParams != null) {
            for (Map.Entry<String, Object> entry : bodyParams.entrySet()) {
                if (entry.getValue() != null) {
                    params.put(entry.getKey(), entry.getValue().toString());
                }
            }
        }
        
        return generateSignature(params);
    }
    
    @PostMapping("/verify")
    public Result<Map<String, Object>> verifySignature(
            @RequestBody(required = false) Map<String, Object> bodyParams,
            HttpServletRequest request) {
        Map<String, String> params = extractRequestParams(request);
        
        if (bodyParams != null) {
            for (Map.Entry<String, Object> entry : bodyParams.entrySet()) {
                if (entry.getValue() != null) {
                    params.put(entry.getKey(), entry.getValue().toString());
                }
            }
        }
        
        boolean valid = signatureService.verifySignature(params);
        
        Map<String, Object> result = new HashMap<>();
        result.put("valid", valid);
        result.put("params", params);
        result.put("message", valid ? "签名验证成功" : "签名验证失败");
        
        return Result.success(result);
    }
    
    private Result<Map<String, Object>> generateSignature(Map<String, String> params) {
        if (!params.containsKey("timestamp")) {
            params.put("timestamp", String.valueOf(System.currentTimeMillis()));
        }
        
        if (!params.containsKey("nonce")) {
            params.put("nonce", UUID.randomUUID().toString().replace("-", ""));
        }
        
        String sign = signatureService.generateTestSignature(params);
        params.put("sign", sign);
        
        Map<String, Object> result = new HashMap<>();
        result.put("params", params);
        result.put("sign", sign);
        result.put("urlExample", buildUrlExample(params));
        
        log.debug("生成签名: sign={}, params={}", sign, params);
        
        return Result.success(result);
    }
    
    private Map<String, String> extractRequestParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        
        Enumeration<String> parameterNames = request.getParameterNames();
        while (parameterNames.hasMoreElements()) {
            String paramName = parameterNames.nextElement();
            String paramValue = request.getParameter(paramName);
            if (!"sign".equals(paramName) && paramValue != null) {
                params.put(paramName, paramValue);
            }
        }
        
        return params;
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