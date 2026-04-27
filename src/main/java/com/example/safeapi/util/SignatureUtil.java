package com.example.safeapi.util;

import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.TreeMap;

@Slf4j
public class SignatureUtil {
    
    private static final String SIGNATURE_FIELD = "sign";
    private static final String TIMESTAMP_FIELD = "timestamp";
    private static final String NONCE_FIELD = "nonce";
    
    public static String generateSignature(Map<String, String> params, String secretKey) {
        Map<String, String> sortedParams = new TreeMap<>(params);
        sortedParams.remove(SIGNATURE_FIELD);
        
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                sb.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
            }
        }
        
        sb.append("secret=").append(secretKey);
        
        return md5(sb.toString());
    }
    
    public static boolean verifySignature(Map<String, String> params, String secretKey) {
        String receivedSign = params.get(SIGNATURE_FIELD);
        if (receivedSign == null || receivedSign.isEmpty()) {
            log.warn("签名参数缺失");
            return false;
        }
        
        String generatedSign = generateSignature(params, secretKey);
        return receivedSign.equalsIgnoreCase(generatedSign);
    }
    
    public static boolean isTimestampValid(String timestamp, int expireTime) {
        try {
            long requestTime = Long.parseLong(timestamp);
            long currentTime = System.currentTimeMillis();
            long diff = (currentTime - requestTime) / 1000;
            return diff >= 0 && diff <= expireTime;
        } catch (NumberFormatException e) {
            log.warn("时间戳格式错误: {}", timestamp);
            return false;
        }
    }
    
    private static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString().toUpperCase();
        } catch (NoSuchAlgorithmException e) {
            log.error("MD5算法不可用", e);
            throw new RuntimeException("MD5算法不可用", e);
        }
    }
}