package com.example.safeapi.service;

import com.example.safeapi.config.AntiBrushProperties;
import com.example.safeapi.util.SignatureUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class SignatureService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final AntiBrushProperties properties;
    
    private static final String NONCE_PREFIX = "nonce:";
    
    public boolean verifySignature(Map<String, String> params) {
        AntiBrushProperties.Signature config = properties.getSignature();
        
        if (!config.isEnabled()) {
            return true;
        }
        
        String timestamp = params.get("timestamp");
        String nonce = params.get("nonce");
        
        if (timestamp == null || nonce == null) {
            log.warn("请求参数缺失: timestamp 或 nonce");
            return false;
        }
        
        if (!SignatureUtil.isTimestampValid(timestamp, config.getExpireTime())) {
            log.warn("请求已过期，时间戳: {}", timestamp);
            return false;
        }
        
        if (isNonceUsed(nonce)) {
            log.warn("nonce 已被使用: {}", nonce);
            return false;
        }
        
        boolean valid = SignatureUtil.verifySignature(params, config.getSecretKey());
        
        if (!valid) {
            log.warn("签名验证失败");
            return false;
        }
        
        saveNonce(nonce);
        
        log.debug("签名验证成功");
        return true;
    }
    
    private boolean isNonceUsed(String nonce) {
        String nonceKey = NONCE_PREFIX + nonce;
        return Boolean.TRUE.equals(redisTemplate.hasKey(nonceKey));
    }
    
    private void saveNonce(String nonce) {
        String nonceKey = NONCE_PREFIX + nonce;
        redisTemplate.opsForValue().set(nonceKey, System.currentTimeMillis(), 
                properties.getSignature().getExpireTime(), TimeUnit.SECONDS);
    }
    
    public String generateTestSignature(Map<String, String> params) {
        return SignatureUtil.generateSignature(params, properties.getSignature().getSecretKey());
    }
}