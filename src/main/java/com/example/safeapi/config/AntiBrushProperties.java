package com.example.safeapi.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "anti-brush")
public class AntiBrushProperties {
    
    private IpRateLimit ipRateLimit = new IpRateLimit();
    
    private Signature signature = new Signature();
    
    private Blacklist blacklist = new Blacklist();
    
    @Data
    public static class IpRateLimit {
        private boolean enabled = true;
        private int timeWindow = 60;
        private int maxRequests = 100;
        private int banTime = 300;
    }
    
    @Data
    public static class Signature {
        private boolean enabled = true;
        private String secretKey = "default-secret-key";
        private int expireTime = 300;
    }
    
    @Data
    public static class Blacklist {
        private boolean enabled = true;
        private List<String> defaultIps;
    }
}