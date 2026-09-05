package com.example.demo.gmail;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.model.GmailAccount;
import com.example.demo.repository.GmailAccountRepository;


@RestController
@RequestMapping("/gmail/accounts")
public class GmailAccountController {


    private final GmailAccountRepository repository;


    public GmailAccountController(
            GmailAccountRepository repository) {

        this.repository = repository;
    }



    // ============================================================
    // GET ALL GMAIL ACCOUNTS
    // ============================================================

    @GetMapping
    public List<GmailAccount> getAllAccounts() {

        return repository.findAll();
    }




    // ============================================================
    // ADD OR UPDATE GMAIL ACCOUNT
    // ============================================================

    @PostMapping
    public ResponseEntity<?> addAccount(
            @RequestBody GmailAccount account) {



        // Only Account 1 and Account 2 allowed

        if(account.getAccountNumber() == null ||
                (account.getAccountNumber() != 1 &&
                 account.getAccountNumber() != 2)) {


            return ResponseEntity.badRequest()
                    .body(
                        "Account number must be 1 or 2"
                    );
        }




        // Gmail required

        if(account.getEmail() == null ||
                account.getEmail()
                .trim()
                .isEmpty()) {


            return ResponseEntity.badRequest()
                    .body(
                        "Gmail address required"
                    );
        }





        // Bank required

        if(account.getBank() == null ||
                account.getBank()
                .trim()
                .isEmpty()) {


            return ResponseEntity.badRequest()
                    .body(
                        "Bank name required"
                    );
        }




        // Bank email required

        if(account.getBankEmail() == null ||
                account.getBankEmail()
                .trim()
                .isEmpty()) {


            return ResponseEntity.badRequest()
                    .body(
                        "Bank notification email required"
                    );
        }





        GmailAccount existing =
                repository.findByAccountNumber(
                        account.getAccountNumber()
                );



        // If Account 1 or Account 2 already exists
        // update it

        if(existing != null) {


            existing.setEmail(
                    account.getEmail().trim()
            );


            existing.setBank(
                    account.getBank().trim()
            );


            existing.setBankEmail(
                    account.getBankEmail().trim()
            );


            existing.setEnabled(
                    account.isEnabled()
            );


            return ResponseEntity.ok(
                    repository.save(existing)
            );
        }





        // New account

        account.setEmail(
                account.getEmail().trim()
        );


        account.setBank(
                account.getBank().trim()
        );


        account.setBankEmail(
                account.getBankEmail().trim()
        );



        return ResponseEntity.ok(
                repository.save(account)
        );

    }






    // ============================================================
    // DELETE ACCOUNT 1 OR ACCOUNT 2
    // ============================================================


    @DeleteMapping("/{accountNumber}")
    public ResponseEntity<?> deleteAccount(
            @PathVariable Integer accountNumber) {



        GmailAccount account =
                repository.findByAccountNumber(
                        accountNumber
                );



        if(account == null) {


            return ResponseEntity.notFound()
                    .build();

        }



        repository.delete(account);



        return ResponseEntity.ok(
                "Gmail Account "
                + accountNumber
                + " deleted successfully"
        );
    }


}