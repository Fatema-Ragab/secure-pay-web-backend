package com.fatema.securepay_web.service;

import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.MGF1ParameterSpec;

@Service
public class RsaService {

    public byte[] rsaEncryptWithPublic(PublicKey key, byte[] data) {
        try {
            // Create OAEP parameter spec with SHA-256 (to match frontend)
            OAEPParameterSpec oaepSpec = new OAEPParameterSpec(
                    "SHA-256",           // Hash algorithm - matches frontend
                    "MGF1",              // Mask generation function
                    MGF1ParameterSpec.SHA256,  // MGF parameter - also SHA-256
                    PSource.PSpecified.DEFAULT // PSource
            );

            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            //cipher.init(Cipher.ENCRYPT_MODE, key, oaepSpec); // <- ADD oaepSpec HERE!
            return cipher.doFinal(data);
        } catch (Exception e) {
            throw new RuntimeException("RSA encryption failed", e);
        }
    }

    public byte[] rsaDecryptWithPrivate(PrivateKey key, byte[] data) {
        try {
            // Create OAEP parameter spec with SHA-256 (to match frontend)
            OAEPParameterSpec oaepSpec = new OAEPParameterSpec(
                    "SHA-256",           // Hash algorithm - matches frontend
                    "MGF1",              // Mask generation function
                    MGF1ParameterSpec.SHA256,  // MGF parameter - also SHA-256
                    PSource.PSpecified.DEFAULT // PSource
            );

            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
//            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");

//            cipher.init(Cipher.DECRYPT_MODE, key);
            cipher.init(Cipher.DECRYPT_MODE, key, oaepSpec);

            return cipher.doFinal(data);
        } catch (Exception e) {
            throw new RuntimeException("RSA decryption failed", e);
        }
    }

    public byte[] rsaSign(PrivateKey key, byte[] message) {
        try {
            Signature signature = Signature.getInstance("SHA256withRSA/PSS");
            signature.initSign(key);
            signature.update(message);
            return signature.sign();
        } catch (Exception e) {
            throw new RuntimeException("RSA signing failed", e);
        }
    }

    public boolean rsaVerify(PublicKey key, byte[] message, byte[] signature) {
        try {
            Signature sig = Signature.getInstance("SHA256withRSA/PSS");
            sig.initVerify(key);
            sig.update(message);
            return sig.verify(signature);
        } catch (Exception e) {
            return false;
        }
    }
}