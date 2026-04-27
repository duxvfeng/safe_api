package com.example.safeapi.service;

import com.example.safeapi.config.AntiBrushProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlacklistService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final AntiBrushProperties properties;
    
    private static final String BLACKLIST_KEY = "blacklist:ips";
    private static final String BLACKLIST_PREFIX = "blacklist:ip:";
    
    @PostConstruct
    public void init() {
        AntiBrushProperties.Blacklist config = properties.getBlacklist();
        if (config.isEnabled() && config.getDefaultIps() != null) {
            for (String ip : config.getDefaultIps()) {
                addToBlacklist(ip, -1);
            }
            log.info("初始化黑名单完成，共加载 {} 个IP", config.getDefaultIps().size());
        }
    }
    
    public boolean isInBlacklist(String ip) {
        if (!properties.getBlacklist().isEnabled()) {
            return false;
        }
        
        String ipKey = BLACKLIST_PREFIX + ip;
        Boolean exists = redisTemplate.hasKey(ipKey);
        return Boolean.TRUE.equals(exists);
    }
    
    public void addToBlacklist(String ip, long expireSeconds) {
        String ipKey = BLACKLIST_PREFIX + ip;
        
        if (expireSeconds <= 0) {
            redisTemplate.opsForValue().set(ipKey, System.currentTimeMillis());
            log.info("IP [{}] 已永久加入黑名单", ip);
        } else {
            redisTemplate.opsForValue().set(ipKey, System.currentTimeMillis(), expireSeconds, TimeUnit.SECONDS);
            log.info("IP [{}] 已加入黑名单，有效期 {} 秒", ip, expireSeconds);
        }
        
        redisTemplate.opsForSet().add(BLACKLIST_KEY, ip);
    }
    
    public void removeFromBlacklist(String ip) {
        String ipKey = BLACKLIST_PREFIX + ip;
        redisTemplate.delete(ipKey);
        redisTemplate.opsForSet().remove(BLACKLIST_KEY, ip);
        log.info("IP [{}] 已从黑名单移除", ip);
    }
    
    public Set<Object> getAllBlacklistedIps() {
        return redisTemplate.opsForSet().members(BLACKLIST_KEY);
    }
    
    public Long getBlacklistExpireTime(String ip) {
        String ipKey = BLACKLIST_PREFIX + ip;
        Long ttl = redisTemplate.getExpire(ipKey, TimeUnit.SECONDS);
        return ttl == null ? -1 : ttl;
    }
}