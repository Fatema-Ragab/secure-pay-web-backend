package com.fatema.securepay_web.controller;

import com.fatema.securepay_web.dto.*;
import com.fatema.securepay_web.entity.Merchant;
import com.fatema.securepay_web.repository.MerchantRepository;
import com.fatema.securepay_web.service.RsaService;
import com.fatema.securepay_web.util.CryptoUtils;
import com.fatema.securepay_web.util.PemLoader;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/keys")
public class KeyExchangeController {

    @Autowired
    private RsaService rsaService;
    @Autowired
    private MerchantRepository merchantRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PublicKey clientPublicKey;
    private final PrivateKey serverPrivateKey;
    private final PublicKey serverPublicKey;

    public KeyExchangeController() {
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
            byte[] decryptedBytes = rsaService.rsaDecryptWithPrivate(serverPrivateKey,
                    CryptoUtils.fromBase64(request.getCiphertext()));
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

            // 4. Store keys in database
            Merchant merchant = merchantRepository.findById(payload.getMerchantId())
                    .orElseThrow(() -> new RuntimeException("Merchant not found"));
            merchant.setAesKeyBase64(CryptoUtils.toBase64(aesKey));
            merchant.setHmacKeyBase64(CryptoUtils.toBase64(hmacKey));
            merchantRepository.save(merchant);

            // 5. Prepare response
            KeyResponsePayload responsePayload = new KeyResponsePayload();
            responsePayload.setMerchantId(payload.getMerchantId());
            responsePayload.setAesKeyBase64(CryptoUtils.toBase64(aesKey));
            responsePayload.setHmacKeyBase64(CryptoUtils.toBase64(hmacKey));
            responsePayload.setIssuedAt(Instant.now().toString());
            responsePayload.setNonce(payload.getNonce());

            String responseJson = objectMapper.writeValueAsString(responsePayload);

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
            return ResponseEntity.status(500).build();
        }
    }
}