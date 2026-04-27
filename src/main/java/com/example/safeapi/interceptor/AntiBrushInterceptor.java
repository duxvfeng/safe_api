package com.example.safeapi.interceptor;

import com.example.safeapi.common.Result;
import com.example.safeapi.service.BlacklistService;
import com.example.safeapi.service.IpRateLimitService;
import com.example.safeapi.service.SignatureService;
import com.example.safeapi.util.IpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AntiBrushInterceptor implements HandlerInterceptor {
    
    private final IpRateLimitService ipRateLimitService;
    private final SignatureService signatureService;
    private final BlacklistService blacklistService;
    private final ObjectMapper objectMapper;
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String clientIp = IpUtil.getClientIp(request);
        String requestUri = request.getRequestURI();
        String method = request.getMethod();
        
        log.info("处理请求: {} {} - IP: {}", method, requestUri, clientIp);
        
        if (blacklistService.isInBlacklist(clientIp)) {
            log.warn("IP [{}] 在黑名单中，拒绝访问", clientIp);
            writeResponse(response, Result.forbidden("您的IP已被限制访问"));
            return false;
        }
        
        if (!ipRateLimitService.isAllowed(clientIp)) {
            Long banTime = ipRateLimitService.getBanRemainingTime(clientIp);
            log.warn("IP [{}] 请求过于频繁，已被限制 {} 秒", clientIp, banTime);
            writeResponse(response, Result.tooManyRequests("请求过于频繁，请稍后再试。剩余限制时间: " + banTime + "秒"));
            return false;
        }
        
        Map<String, String> params = extractRequestParams(request);
        if (!signatureService.verifySignature(params)) {
            log.warn("请求签名验证失败 - IP: {}, URI: {}", clientIp, requestUri);
            writeResponse(response, Result.forbidden("签名验证失败"));
            return false;
        }
        
        log.debug("防盗刷验证通过 - IP: {}", clientIp);
        return true;
    }
    
    private Map<String, String> extractRequestParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        
        Enumeration<String> parameterNames = request.getParameterNames();
        while (parameterNames.hasMoreElements()) {
            String paramName = parameterNames.nextElement();
            String paramValue = request.getParameter(paramName);
            params.put(paramName, paramValue);
        }
        
        return params;
    }
    
    private void writeResponse(HttpServletResponse response, Result<?> result) throws IOException {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(result));
        response.getWriter().flush();
    }
}