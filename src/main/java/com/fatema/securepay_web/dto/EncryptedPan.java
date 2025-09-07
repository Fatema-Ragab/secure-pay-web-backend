package com.fatema.securepay_web.dto;

public class EncryptedPan {
    private String panCiphertext;
    private String iv;

    // Constructors
    public EncryptedPan() {}

    public EncryptedPan(String panCiphertext, String iv) {
        this.panCiphertext = panCiphertext;
        this.iv = iv;
    }

    // Getters and Setters
    public String getPanCiphertext() { return panCiphertext; }
    public void setPanCiphertext(String panCiphertext) { this.panCiphertext = panCiphertext; }

    public String getIv() { return iv; }
    public void setIv(String iv) { this.iv = iv; }
}