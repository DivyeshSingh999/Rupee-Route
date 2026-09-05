package com.example.demo.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.constants.Category;
import com.example.demo.constants.TransactionType;
import com.example.demo.model.CategorySummary;
import com.example.demo.model.MonthlySummary;
import com.example.demo.model.Transaction;
import com.example.demo.service.ExpenseService;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    TransactionController.class
            );

    private final ExpenseService service;

    public TransactionController(ExpenseService service) {
        this.service = service;
    }

    // ============================================================
    // GET ALL TRANSACTIONS
    // ============================================================

    @GetMapping
    public List<Transaction> getAllTransactions() {

        logger.info("Fetching all transactions");

        return service.getAllTransactions();
    }

    // ============================================================
    // SAVE TRANSACTION
    // ============================================================

    @PostMapping
    public ResponseEntity<?> saveExpense(
            @RequestBody Transaction trans) {

        if (trans.getType() == null) {

            return ResponseEntity.badRequest()
                    .body(
                            "Transaction type must be INCOME or EXPENSE."
                    );
        }

        logger.info(
                "Saving transaction: {}",
                trans
        );

        Transaction saved =
                service.addExpense(trans);

        return ResponseEntity.ok(saved);
    }

    // ============================================================
    // UPDATE TRANSACTION
    // ============================================================

    @PutMapping("/{id}")
    public ResponseEntity<?> updateTransaction(
            @PathVariable Long id,
            @RequestBody Transaction trans) {

        if (trans.getType() == null) {

            return ResponseEntity.badRequest()
                    .body(
                            "Transaction type must be INCOME or EXPENSE."
                    );
        }

        logger.info(
                "Updating transaction with ID: {}",
                id
        );

        try {

            Transaction updated =
                    service.updateTransaction(
                            id,
                            trans
                    );

            return ResponseEntity.ok(updated);

        } catch (RuntimeException e) {

            logger.error(
                    "Unable to update transaction with ID: {}",
                    id,
                    e
            );

            return ResponseEntity
                    .notFound()
                    .build();
        }
    }

    // ============================================================
    // DELETE TRANSACTION
    // ============================================================

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTransaction(
            @PathVariable Long id) {

        logger.info(
                "Deleting transaction with ID: {}",
                id
        );

        try {

            service.deleteTransaction(id);

            return ResponseEntity.ok(
                    "Transaction deleted successfully."
            );

        } catch (RuntimeException e) {

            logger.error(
                    "Unable to delete transaction with ID: {}",
                    id,
                    e
            );

            return ResponseEntity
                    .notFound()
                    .build();
        }
    }

    // ============================================================
    // GET TRANSACTIONS BY DATE
    // ============================================================

    @GetMapping("/date")
    public List<Transaction> getByDate(
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date) {

        return service
                .getListOfTransactionsBasedOffOfDate(date);
    }

    // ============================================================
    // GET TRANSACTIONS BETWEEN DATES
    // ============================================================

    @GetMapping("/range")
    public List<Transaction> getByDateRange(
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate sourceDate,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate targetDate) {

        return service
                .getListOfTransactionsBasedOfFilter(
                        sourceDate,
                        targetDate
                );
    }

    // ============================================================
    // GET BY CATEGORY AND TYPE
    // ============================================================

    @GetMapping("/categoryandtype")
    public List<Transaction> getByCategoryAndType(
            @RequestParam Category category,
            @RequestParam TransactionType type) {

        return service
                .getTransactionsByCategoryAndType(
                        category,
                        type
                );
    }

    // ============================================================
    // GET BALANCE
    // ============================================================

    @GetMapping("/balance")
    public BigDecimal getBalance(
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate endDate) {

        return service.getBalanceByDate(
                startDate,
                endDate
        );
    }

    // ============================================================
    // DAILY SUMMARY
    // ============================================================

    @GetMapping("/dailySummary")
    public MonthlySummary getDailySummary(
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date) {

        return service.getDailySummary(date);
    }

    // ============================================================
    // WEEKLY SUMMARY
    // ============================================================

    @GetMapping("/weeklySummary")
    public MonthlySummary getWeeklySummary(
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date) {

        return service.getWeeklySummary(date);
    }

    // ============================================================
    // MONTHLY SUMMARY
    // ============================================================

    @GetMapping("/monthlySummary")
    public MonthlySummary getMonthlySummary(
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date) {

        return service.getMonthlySummary(date);
    }

    // ============================================================
    // YEARLY SUMMARY
    // ============================================================

    @GetMapping("/yearlySummary")
    public MonthlySummary getYearlySummary(
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date) {

        return service.getYearlySummary(date);
    }

    // ============================================================
    // DAILY CATEGORY SUMMARY
    // ============================================================

    @GetMapping("/daily-summary/grouped")
    public List<CategorySummary>
            getDailySummaryByCategory(
                    @RequestParam("date")
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE
                    )
                    LocalDate date) {

        return service
                .getDailySummaryGroupedByCategory(date);
    }

    // ============================================================
    // WEEKLY CATEGORY SUMMARY
    // ============================================================

    @GetMapping("/weekly-summary/grouped")
    public List<CategorySummary>
            getWeeklySummaryByCategory(
                    @RequestParam("date")
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE
                    )
                    LocalDate date) {

        return service
                .getWeeklySummaryGroupedByCategory(date);
    }

    // ============================================================
    // MONTHLY CATEGORY SUMMARY
    // ============================================================

    @GetMapping("/monthly-summary/grouped")
    public List<CategorySummary>
            getMonthlySummaryByCategory(
                    @RequestParam("date")
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE
                    )
                    LocalDate date) {

        return service
                .getMonthlySummaryGroupedByCategory(date);
    }

    // ============================================================
    // YEARLY CATEGORY SUMMARY
    // ============================================================

    @GetMapping("/yearly-summary/grouped")
    public List<CategorySummary>
            getYearlySummaryByCategory(
                    @RequestParam("date")
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE
                    )
                    LocalDate date) {

        return service
                .getYearlySummaryGroupedByCategory(date);
    }
}
