package com.fatema.securepay_web.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;

@Entity
@Table(name = "merchants")
public class Merchant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;  // ADD THIS FIELD

    @Column(name = "aes_key_base64")
    private String aesKeyBase64;

    @Column(name = "hmac_key_base64")
    private String hmacKeyBase64;

    @Column(name = "created_at")
    private Timestamp createdAt;

    // Constructors
    public Merchant() {}

    // ADD GETTER/SETTER for passwordHash
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    // ... rest of your getters/setters stay the same
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAesKeyBase64() { return aesKeyBase64; }
    public void setAesKeyBase64(String aesKeyBase64) { this.aesKeyBase64 = aesKeyBase64; }

    public String getHmacKeyBase64() { return hmacKeyBase64; }
    public void setHmacKeyBase64(String hmacKeyBase64) { this.hmacKeyBase64 = hmacKeyBase64; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}