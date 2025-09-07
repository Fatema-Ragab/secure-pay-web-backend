package com.fatema.securepay_web.dto;

public class KeyResponsePayload {
    private Long merchantId;
    private String aesKeyBase64;
    private String hmacKeyBase64;
    private String issuedAt;
    private String nonce;

    // Constructors
    public KeyResponsePayload() {}

    // Getters and Setters
    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }

    public String getAesKeyBase64() { return aesKeyBase64; }
    public void setAesKeyBase64(String aesKeyBase64) { this.aesKeyBase64 = aesKeyBase64; }

    public String getHmacKeyBase64() { return hmacKeyBase64; }
    public void setHmacKeyBase64(String hmacKeyBase64) { this.hmacKeyBase64 = hmacKeyBase64; }

    public String getIssuedAt() { return issuedAt; }
    public void setIssuedAt(String issuedAt) { this.issuedAt = issuedAt; }

    public String getNonce() { return nonce; }
    public void setNonce(String nonce) { this.nonce = nonce; }
}