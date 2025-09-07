package com.fatema.securepay_web.controller;

import com.fatema.securepay_web.entity.Merchant;
import com.fatema.securepay_web.repository.MerchantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.util.Map;

import org.springframework.web.bind.annotation.CrossOrigin;

@CrossOrigin(origins = "http://localhost:3000")

@RestController
@RequestMapping("/api/merchants")
public class MerchantController {

    @Autowired
    private MerchantRepository merchantRepository;

    @PostMapping
    public ResponseEntity<Merchant> createMerchant(@RequestBody Map<String, String> request) {
        Merchant merchant = new Merchant();
        merchant.setName(request.get("name"));
        merchant.setEmail(request.get("email"));
        merchant.setPasswordHash("temporary_password_hash"); // Add temporary value
        merchant.setCreatedAt(new Timestamp(System.currentTimeMillis()));

        Merchant saved = merchantRepository.save(merchant);
        return ResponseEntity.status(201).body(saved);
    }
}