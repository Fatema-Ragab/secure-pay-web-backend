package com.fatema.securepay_web.util;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.Security;
import java.util.Base64;

@Component
public class CryptoUtils {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    // String to byte[] conversions
    public static byte[] stringToBytes(String str) {

        return str.getBytes(StandardCharsets.UTF_8);
    }

    public static String bytesToString(byte[] bytes) {

        return new String(bytes, StandardCharsets.UTF_8);
    }

    // Base64 encode/decode
    public static String toBase64(byte[] bytes) {

        return Base64.getEncoder().encodeToString(bytes);
    }

    public static byte[] fromBase64(String base64) {

        return Base64.getDecoder().decode(base64);
    }

    // Random IV generation
    public static byte[] generateRandomIV(int length) {
        byte[] iv = new byte[length];
        new SecureRandom().nextBytes(iv);
        return iv;
    }
}