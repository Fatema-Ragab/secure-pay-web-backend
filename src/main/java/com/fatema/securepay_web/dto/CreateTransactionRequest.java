package com.fatema.securepay_web.dto;

import java.math.BigDecimal;

public class CreateTransactionRequest {
    private Long merchantId;
    private BigDecimal amount;
    private String currency;
    private EncryptedPan pan;

    // Constructors
    public CreateTransactionRequest() {}

    // Getters and Setters
    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public EncryptedPan getPan() { return pan; }
    public void setPan(EncryptedPan pan) { this.pan = pan; }
}