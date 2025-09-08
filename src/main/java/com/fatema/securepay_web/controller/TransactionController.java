package com.fatema.securepay_web.controller;

import com.fatema.securepay_web.dto.CreateTransactionRequest;
import com.fatema.securepay_web.entity.Merchant;
import com.fatema.securepay_web.entity.Transaction;
import com.fatema.securepay_web.repository.MerchantRepository;
import com.fatema.securepay_web.repository.TransactionRepository;
import com.fatema.securepay_web.service.AesGcmService;
import com.fatema.securepay_web.service.HmacService;
import com.fatema.securepay_web.util.CryptoUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private static final Logger logger = LoggerFactory.getLogger(KeyExchangeController.class);

    @Autowired
    private AesGcmService aesGcmService;
    @Autowired
    private HmacService hmacService;
    @Autowired
    private MerchantRepository merchantRepository;
    @Autowired
    private TransactionRepository transactionRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping
    public ResponseEntity<Map<String, Object>> createTransaction(
            @RequestBody CreateTransactionRequest request,
            @RequestHeader("X-Signature") String signature,
            @RequestHeader("X-Timestamp") String timestamp) {



        try {
            // 1. Verify timestamp (within 5 minutes)
            long requestTime = Long.parseLong(timestamp);
            long currentTime = System.currentTimeMillis();
            if (Math.abs(currentTime - requestTime) > 300000) { // 5 minutes
                logger.warn("Request time is out of range, Merchant ID: " + request.getMerchantId());
                return ResponseEntity.status(401).body(Map.of("error", "Request expired"));
            }

            // 2. Get merchant and keys
            Merchant merchant = merchantRepository.findById(request.getMerchantId())
                    .orElse(null);

            if (merchant == null || merchant.getHmacKeyBase64() == null) {
                logger.warn("Merchant not found or has no Hmac key, Merchant ID: " + request.getMerchantId());
                return ResponseEntity.status(401).body(Map.of("error", "Invalid merchant or no keys"));
            }

            // 3. Build signature base string
            String signatureBase = objectMapper.writeValueAsString(request) + timestamp;

            // 4. Verify HMAC
            byte[] hmacKey = CryptoUtils.fromBase64(merchant.getHmacKeyBase64());
            boolean hmacValid = hmacService.hmacSha256Verify(hmacKey,
                    CryptoUtils.stringToBytes(signatureBase), signature);

            if (!hmacValid) {
                logger.warn("Signature verification failed, Merchant ID: " + request.getMerchantId());
                return ResponseEntity.status(401).body(Map.of("error", "Invalid HMAC signature"));
            }

            // 5. Decrypt PAN
            byte[] aesKey = CryptoUtils.fromBase64(merchant.getAesKeyBase64());
            byte[] iv = CryptoUtils.fromBase64(request.getPan().getIv());
            byte[] panCiphertext = CryptoUtils.fromBase64(request.getPan().getPanCiphertext());

            byte[] decryptedPan = aesGcmService.aesOcbDecrypt(aesKey, iv, panCiphertext);
            String pan = CryptoUtils.bytesToString(decryptedPan);

            // 6. Create transaction
            Transaction transaction = new Transaction();
            transaction.setMerchantId(request.getMerchantId());
            transaction.setAmount(request.getAmount());
            transaction.setCurrency(request.getCurrency());
            transaction.setPanCiphertext(request.getPan().getPanCiphertext());
            transaction.setPanIv(request.getPan().getIv());
            transaction.setPanLast4(pan.length() >= 4 ? pan.substring(pan.length() - 4) : pan);
            transaction.setStatus("CREATED");
            transaction.setCreatedAt(new Timestamp(System.currentTimeMillis()));

            Transaction saved = transactionRepository.save(transaction);

            return ResponseEntity.status(201).body(Map.of(
                    "transactionId", saved.getId(),
                    "status", "CREATED"
            ));

        } catch (Exception e) {
            logger.error(e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Transaction failed"));
        }
    }
}