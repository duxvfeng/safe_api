package com.example.safeapi.service;

import com.example.safeapi.config.AntiBrushProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class IpRateLimitService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final AntiBrushProperties properties;
    
    private static final String RATE_LIMIT_PREFIX = "rate_limit:";
    private static final String BAN_PREFIX = "ban:";
    
    public boolean isAllowed(String ip) {
        AntiBrushProperties.IpRateLimit config = properties.getIpRateLimit();
        
        if (!config.isEnabled()) {
            return true;
        }
        
        if (isBanned(ip)) {
            log.warn("IP [{}] 在黑名单中，请求被拒绝", ip);
            return false;
        }
        
        String rateLimitKey = RATE_LIMIT_PREFIX + ip;
        
        Long currentCount = redisTemplate.opsForValue().increment(rateLimitKey);
        
        if (currentCount == null || currentCount == 1) {
            redisTemplate.expire(rateLimitKey, config.getTimeWindow(), TimeUnit.SECONDS);
            currentCount = 1L;
        }
        
        log.debug("IP [{}] 当前请求次数: {}/{}", ip, currentCount, config.getMaxRequests());
        
        if (currentCount > config.getMaxRequests()) {
            banIp(ip);
            log.warn("IP [{}] 超过请求限制，已被封禁 {} 秒", ip, config.getBanTime());
            return false;
        }
        
        return true;
    }
    
    public boolean isBanned(String ip) {
        String banKey = BAN_PREFIX + ip;
        return Boolean.TRUE.equals(redisTemplate.hasKey(banKey));
    }
    
    public void banIp(String ip) {
        String banKey = BAN_PREFIX + ip;
        AntiBrushProperties.IpRateLimit config = properties.getIpRateLimit();
        redisTemplate.opsForValue().set(banKey, System.currentTimeMillis(), config.getBanTime(), TimeUnit.SECONDS);
    }
    
    public void unbanIp(String ip) {
        String banKey = BAN_PREFIX + ip;
        redisTemplate.delete(banKey);
        log.info("IP [{}] 已解除封禁", ip);
    }
    
    public Long getRemainingRequests(String ip) {
        String rateLimitKey = RATE_LIMIT_PREFIX + ip;
        Object value = redisTemplate.opsForValue().get(rateLimitKey);
        if (value == null) {
            return (long) properties.getIpRateLimit().getMaxRequests();
        }
        long currentCount = ((Number) value).longValue();
        return Math.max(0, (long) properties.getIpRateLimit().getMaxRequests() - currentCount);
    }
    
    public Long getBanRemainingTime(String ip) {
        String banKey = BAN_PREFIX + ip;
        Long ttl = redisTemplate.getExpire(banKey, TimeUnit.SECONDS);
        return ttl == null || ttl < 0 ? 0 : ttl;
    }
}