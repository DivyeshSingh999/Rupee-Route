package com.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.GmailAccount;

public interface GmailAccountRepository
        extends JpaRepository<GmailAccount, Long> {


    GmailAccount findByAccountNumber(
            Integer accountNumber
    );


}