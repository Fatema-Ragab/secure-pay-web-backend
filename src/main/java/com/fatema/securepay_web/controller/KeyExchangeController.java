package com.fatema.securepay_web.controller;

import com.fatema.securepay_web.dto.*;
import com.fatema.securepay_web.entity.Merchant;
import com.fatema.securepay_web.repository.MerchantRepository;
import com.fatema.securepay_web.service.RsaService;
import com.fatema.securepay_web.util.CryptoUtils;
import com.fatema.securepay_web.util.PemLoader;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/keys")
public class KeyExchangeController {

    private static final Logger logger = LoggerFactory.getLogger(KeyExchangeController.class);

    @Autowired
    private RsaService rsaService;
    @Autowired
    private MerchantRepository merchantRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PublicKey clientPublicKey;
    private final PrivateKey serverPrivateKey;
    private final PublicKey serverPublicKey;

    public KeyExchangeController() {
        logger.info(">>> init KeyExchangeController");
        try {
            this.clientPublicKey = PemLoader.loadPublicKey("keys/client_rsa_public.pem");
            this.serverPrivateKey = PemLoader.loadPrivateKey("keys/rsa_private.pem");
            this.serverPublicKey = PemLoader.loadPublicKey("keys/rsa_public.pem");
        } catch (Exception e) {
            throw new RuntimeException("Failed to load RSA keys", e);
        }
    }

    @PostMapping("/exchange/request")
    public ResponseEntity<Map<String, String>> exchangeKeys(@RequestBody KeyExchangeRequest request) {
        try {
            // 1. Decrypt the request
            byte[] cypherData = CryptoUtils.fromBase64(request.getCiphertext());
            byte[] decryptedBytes = rsaService.rsaDecryptWithPrivate(serverPrivateKey, cypherData);
            String decryptedJson = CryptoUtils.bytesToString(decryptedBytes);

            // 2. Verify signature
            KeyRequestPayload payload = objectMapper.readValue(decryptedJson, KeyRequestPayload.class);
            boolean signatureValid = rsaService.rsaVerify(clientPublicKey,
                    CryptoUtils.stringToBytes(decryptedJson),
                    CryptoUtils.fromBase64(request.getSignature()));

            if (!signatureValid) {
                return ResponseEntity.status(401).build();
            }

            // 3. Generate keys for merchant
            byte[] aesKey = CryptoUtils.generateRandomIV(32); // 256-bit key
            byte[] hmacKey = CryptoUtils.generateRandomIV(32);
//            byte[] aesKey = Files.readAllBytes(Paths.get("resources/keys/aes_key_1.txt"));
//            byte[] hmacKey = Files.readAllBytes(Paths.get("resources/keys/aes_key_2.txt"));

            // Validate key lengths
            if (aesKey.length != 32) {
                throw new IllegalArgumentException("AES key must be 32 bytes (256 bits)");
            }
            if (hmacKey.length != 32) {
                throw new IllegalArgumentException("HMAC key must be 32 bytes");
            }

            logger.info(">>> step 3 - key lengths: " + aesKey.length + " , " + hmacKey.length);



            // 4. Store keys in database
            Merchant merchant = merchantRepository.findById(payload.getMerchantId())
                    .orElseThrow(() -> new RuntimeException("Merchant not found"));
            merchant.setAesKeyBase64(CryptoUtils.toBase64(aesKey));
            merchant.setHmacKeyBase64(CryptoUtils.toBase64(hmacKey));
            merchantRepository.save(merchant);

            logger.info(">>> step 4 - merchant id updated: " + merchant.getId());

            // 5. Prepare response
            KeyResponsePayload responsePayload = new KeyResponsePayload();
            responsePayload.setMerchantId(payload.getMerchantId());
            responsePayload.setAesKeyBase64(CryptoUtils.toBase64(aesKey));
            responsePayload.setHmacKeyBase64(CryptoUtils.toBase64(hmacKey));
            responsePayload.setIssuedAt(Instant.now().toString());
            responsePayload.setNonce(payload.getNonce());

            String responseJson = objectMapper.writeValueAsString(responsePayload);

            logger.info(">>> step 5 - response json: " + responseJson);

            // 6. Sign and encrypt response
            byte[] responseSignature = rsaService.rsaSign(serverPrivateKey,
                    CryptoUtils.stringToBytes(responseJson));
            byte[] encryptedResponse = rsaService.rsaEncryptWithPublic(clientPublicKey,
                    CryptoUtils.stringToBytes(responseJson));

            Map<String, String> response = new HashMap<>();
            response.put("ciphertext", CryptoUtils.toBase64(encryptedResponse));
            response.put("signature", CryptoUtils.toBase64(responseSignature));

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Exception in KeyExchangeController", e);
            return ResponseEntity.status(500).build();
        }
    }
}