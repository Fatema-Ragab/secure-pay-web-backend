package com.fatema.securepay_web.service;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.util.Base64;

@Service
public class HmacService {

    public String hmacSha256Base64(byte[] secret, byte[] message) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret, "HmacSHA256");
            mac.init(keySpec);
            byte[] hmac = mac.doFinal(message);
            return Base64.getEncoder().encodeToString(hmac);
        } catch (Exception e) {
            throw new RuntimeException("HMAC generation failed", e);
        }
    }

    public boolean hmacSha256Verify(byte[] secret, byte[] message, String base64Mac) {
        String computed = hmacSha256Base64(secret, message);
        return MessageDigest.isEqual(computed.getBytes(), base64Mac.getBytes());
    }
}