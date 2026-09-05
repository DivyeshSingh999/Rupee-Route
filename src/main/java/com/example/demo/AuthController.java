package com.example.demo;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.gmail.GmailService;
import com.example.demo.model.GmailAccount;
import com.example.demo.repository.GmailAccountRepository;
import com.google.api.services.gmail.Gmail;

import jakarta.servlet.http.HttpSession;

@RestController
public class AuthController {

    private final GmailAccountRepository accountRepository;
    private final GmailService gmailService;

    public AuthController(
            GmailAccountRepository accountRepository,
            GmailService gmailService) {

        this.accountRepository = accountRepository;
        this.gmailService = gmailService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestParam String email,
            HttpSession session) {

        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("Gmail address is required.");
        }

        String enteredEmail = email.trim();

        GmailAccount account =
                findAccountByEmail(enteredEmail);

        if (account == null) {
            return ResponseEntity.status(401)
                    .body("This Gmail account is not authorized for Rupee Route.");
        }

        try {

            /*
             * This uses the existing Google OAuth system
             * already present in your project.
             *
             * Google authentication happens here.
             * Rupee Route does NOT receive or store
             * the Gmail password.
             */

            Gmail gmail =
                    gmailService.getGmailService();

            String authenticatedEmail =
                    gmail.users()
                         .getProfile("me")
                         .execute()
                         .getEmailAddress();

            if (authenticatedEmail == null ||
                    !authenticatedEmail.equalsIgnoreCase(
                            enteredEmail)) {

                return ResponseEntity.status(401)
                        .body(
                            "The Google account authenticated does not match the authorized Gmail account."
                        );
            }

            session.setAttribute(
                    "loggedIn",
                    true
            );

            session.setAttribute(
                    "gmail",
                    authenticatedEmail
            );

            session.setAttribute(
                    "accountNumber",
                    account.getAccountNumber()
            );

            return ResponseEntity.ok(
                    "Login successful."
            );

        } catch (Exception e) {

            return ResponseEntity.status(500)
                    .body(
                        "Google authentication failed: "
                        + e.getMessage()
                    );
        }
    }

    @GetMapping("/auth/status")
    public ResponseEntity<?> status(
            HttpSession session) {

        Boolean loggedIn =
                (Boolean) session.getAttribute("loggedIn");

        if (!Boolean.TRUE.equals(loggedIn)) {

            return ResponseEntity.ok(
                    "{\"loggedIn\":false}"
            );
        }

        String gmail =
                (String) session.getAttribute("gmail");

        return ResponseEntity.ok(
                "{\"loggedIn\":true,\"gmail\":\""
                + gmail
                + "\"}"
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            HttpSession session) {

        session.invalidate();

        return ResponseEntity.ok(
                "Logged out successfully."
        );
    }

    private GmailAccount findAccountByEmail(
            String email) {

        List<GmailAccount> accounts =
                accountRepository.findAll();

        for (GmailAccount account : accounts) {

            if (account.getEmail() != null &&
                    account.getEmail()
                           .equalsIgnoreCase(email)) {

                return account;
            }
        }

        return null;
    }
}