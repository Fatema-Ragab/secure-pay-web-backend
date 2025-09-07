package com.fatema.securepay_web;

import com.fatema.securepay_web.dto.*;
import com.fatema.securepay_web.service.RsaService;
import com.fatema.securepay_web.service.HmacService;
import com.fatema.securepay_web.util.CryptoUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

/**
 * Test client controller to simulate client-side operations
 * This helps test the key exchange and transaction creation
 */
@RestController
@RequestMapping("/api/test-client")
@CrossOrigin(origins = "http://localhost:3000")
public class TestClientController {

    @Autowired
    private RsaService rsaService;

    @Autowired
    private HmacService hmacService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    // Store keys received from server for testing
    private final Map<Long, String> merchantAesKeys = new HashMap<>();
    private final Map<Long, String> merchantHmacKeys = new HashMap<>();

    @PostConstruct
    public void init() {
        // Keys are automatically initialized by RsaService @PostConstruct
        // No need to call initializeKeys() manually
    }

    /**
     * Test endpoint: Request keys for a merchant
     * POST /api/test-client/request-keys
     */
    @PostMapping("/request-keys")
    public ResponseEntity<?> requestKeys(@RequestBody Map<String, Long> request) {
        try {
            Long merchantId = request.get("merchantId");
            if (merchantId == null) {
                return ResponseEntity.badRequest().body("merchantId is required");
            }

            // 1. Create key request payload
            String nonce = CryptoUtils.generateRandomBase64(16);
            long timestamp = System.currentTimeMillis();

            KeyRequestPayload payload = new KeyRequestPayload(merchantId, nonce, timestamp);
            String payloadJson = objectMapper.writeValueAsString(payload);
            byte[] payloadBytes = CryptoUtils.stringToBytes(payloadJson);

            // 2. Sign with client private key
            byte[] signature = rsaService.signWithClientPrivate(payloadBytes);

            // 3. Encrypt with server public key
            byte[] encryptedPayload = rsaService.encryptWithServerPublic(payloadBytes);

            // 4. Create request
            KeyExchangeRequest keyExchangeRequest = new KeyExchangeRequest(
                    CryptoUtils.encodeBase64(encryptedPayload),
                    CryptoUtils.encodeBase64(signature)
            );

            // 5. Send request to key exchange endpoint
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<KeyExchangeRequest> requestEntity = new HttpEntity<>(keyExchangeRequest, headers);

            ResponseEntity<KeyExchangeRequest> response = restTemplate.postForEntity(
                    "http://localhost:8080/api/keys/exchange/request",
                    requestEntity,
                    KeyExchangeRequest.class
            );

            if (!response.getStatusCode().is2xxSuccessful()) {
                return ResponseEntity.status(response.getStatusCodeValue()).body("Key exchange failed");
            }

            // 6. Process response
            KeyExchangeRequest responseData = response.getBody();

            // Decrypt response with client private key
            byte[] encryptedResponse = CryptoUtils.decodeBase64(responseData.getCiphertext());
            byte[] responseSignature = CryptoUtils.decodeBase64(responseData.getSignature());

            byte[] decryptedResponse = rsaService.decryptWithClientPrivate(encryptedResponse);

            // Verify server signature
            if (!rsaService.verifyWithServerPublic(decryptedResponse, responseSignature)) {
                return ResponseEntity.status(401).body("Invalid server signature");
            }

            // 7. Parse response payload
            String responseJson = CryptoUtils.bytesToString(decryptedResponse);
            KeyResponsePayload responsePayload = objectMapper.readValue(responseJson, KeyResponsePayload.class);

            // 8. Verify nonce matches
            if (!nonce.equals(responsePayload.getNonce())) {
                return ResponseEntity.status(401).body("Nonce mismatch");
            }

            // 9. Store keys for future use
            merchantAesKeys.put(merchantId, responsePayload.getAesKeyBase64());
            merchantHmacKeys.put(merchantId, responsePayload.getHmacKeyBase64());

            // 10. Return success response
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("merchantId", merchantId);
            result.put("keysReceived", true);
            result.put("issuedAt", responsePayload.getIssuedAt());

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Key request failed: " + e.getMessage());
        }
    }

    /**
     * Test endpoint: Create transaction with HMAC
     * POST /api/test-client/create-transaction
     */
    @PostMapping("/create-transaction")
    public ResponseEntity<?> createTransaction(@RequestBody TestTransactionRequest request) {
        try {
            Long merchantId = request.getMerchantId();

            // 1. Check if we have keys for this merchant
            String aesKey = merchantAesKeys.get(merchantId);
            String hmacKey = merchantHmacKeys.get(merchantId);

            if (aesKey == null || hmacKey == null) {
                return ResponseEntity.status(400).body("No keys found for merchant. Request keys first.");
            }

            // 2. Create transaction request
            CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                    merchantId,
                    request.getAmount(),
                    request.getCurrency(),
                    request.getPan()
            );

            String requestBody = objectMapper.writeValueAsString(transactionRequest);
            String timestamp = String.valueOf(System.currentTimeMillis());

            // 3. Build signature base string
            String signatureBaseString = "POST\n/api/transactions\n" + requestBody + "\n" + timestamp;

            // 4. Generate HMAC signature
            String signature = hmacService.hmacSha256Base64(hmacKey, signatureBaseString);

            // 5. Send request
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Signature", signature);
            headers.set("X-Timestamp", timestamp);

            HttpEntity<CreateTransactionRequest> requestEntity = new HttpEntity<>(transactionRequest, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    "http://localhost:8080/api/transactions",
                    requestEntity,
                    Map.class
            );

            return ResponseEntity.status(response.getStatusCodeValue()).body(response.getBody());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Transaction creation failed: " + e.getMessage());
        }
    }

    /**
     * Get stored keys for a merchant (for testing)
     * GET /api/test-client/merchant/{id}/keys
     */
    @GetMapping("/merchant/{id}/keys")
    public ResponseEntity<?> getMerchantKeys(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        result.put("merchantId", id);
        result.put("hasAesKey", merchantAesKeys.containsKey(id));
        result.put("hasHmacKey", merchantHmacKeys.containsKey(id));
        result.put("aesKey", merchantAesKeys.get(id));
        result.put("hmacKey", merchantHmacKeys.get(id));

        return ResponseEntity.ok(result);
    }

    /**
     * Clear stored keys (for testing)
     * DELETE /api/test-client/keys
     */
    @DeleteMapping("/keys")
    public ResponseEntity<?> clearKeys() {
        merchantAesKeys.clear();
        merchantHmacKeys.clear();

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "All stored keys cleared");

        return ResponseEntity.ok(result);
    }

    /**
     * DTO for test transaction request
     */
    public static class TestTransactionRequest {
        private Long merchantId;
        private Double amount;
        private String currency;
        private String pan;

        public TestTransactionRequest() {}

        public Long getMerchantId() { return merchantId; }
        public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }

        public Double getAmount() { return amount; }
        public void setAmount(Double amount) { this.amount = amount; }

        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }

        public String getPan() { return pan; }
        public void setPan(String pan) { this.pan = pan; }
    }
}