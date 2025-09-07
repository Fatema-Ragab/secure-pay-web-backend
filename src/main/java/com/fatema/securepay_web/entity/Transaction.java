package com.fatema.securepay_web.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.sql.Timestamp;

@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_id")
    private Long merchantId;

    private BigDecimal amount;
    private String currency;

    @Column(name = "pan_ciphertext")
    private String panCiphertext;

    @Column(name = "pan_iv")
    private String panIv;

    @Column(name = "pan_last4")
    private String panLast4;

    private String status;

    @Column(name = "created_at")
    private Timestamp createdAt;

    // Constructors
    public Transaction() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getPanCiphertext() { return panCiphertext; }
    public void setPanCiphertext(String panCiphertext) { this.panCiphertext = panCiphertext; }

    public String getPanIv() { return panIv; }
    public void setPanIv(String panIv) { this.panIv = panIv; }

    public String getPanLast4() { return panLast4; }
    public void setPanLast4(String panLast4) { this.panLast4 = panLast4; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}