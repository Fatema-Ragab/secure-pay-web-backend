package com.fatema.securepay_web.dto;

public class KeyRequestPayload {
    private Long merchantId;
    private String nonce;
    private Long timestamp;

    // Constructors
    public KeyRequestPayload() {}

    public KeyRequestPayload(Long merchantId, String nonce, Long timestamp) {
        this.merchantId = merchantId;
        this.nonce = nonce;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }

    public String getNonce() { return nonce; }
    public void setNonce(String nonce) { this.nonce = nonce; }

    public Long getTimestamp() { return timestamp; }
    public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }
}