package com.fatema.securepay_web.dto;

public class KeyExchangeRequest {
    private String ciphertext;
    private String signature;

    // Constructors
    public KeyExchangeRequest() {}

    public KeyExchangeRequest(String ciphertext, String signature) {
        this.ciphertext = ciphertext;
        this.signature = signature;
    }

    // Getters and Setters
    public String getCiphertext() { return ciphertext; }
    public void setCiphertext(String ciphertext) { this.ciphertext = ciphertext; }

    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
}