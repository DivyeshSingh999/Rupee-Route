
package com.example.demo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.demo.constants.Category;
import com.example.demo.constants.TransactionType;
import com.example.demo.model.CategorySummary;
import com.example.demo.model.MonthlySummary;
import com.example.demo.model.Transaction;
import com.example.demo.repository.ExpenseRepository;

@Service
public class ExpenseService {

    private final ExpenseRepository repo;

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.repo = expenseRepository;
    }

    // ============================================================
    // GET ALL TRANSACTIONS
    // ============================================================

    public List<Transaction> getAllTransactions() {
        return repo.findAll();
    }

    // ============================================================
    // SAVE NORMAL TRANSACTION
    // ============================================================

    public Transaction addExpense(Transaction trans) {

        if (trans == null) {
            throw new IllegalArgumentException("Transaction cannot be null");
        }

        if (trans.getBank() == null ||
                trans.getBank().trim().isEmpty()) {

            trans.setBank("Unknown Bank");

        } else {
            trans.setBank(trans.getBank().trim());
        }

        return repo.save(trans);
    }

    // ============================================================
    // SAVE GMAIL IMPORTED TRANSACTION
    // ============================================================

    public Transaction saveImportedTransaction(
            Transaction trans,
            String sourceMessageId) {

        if (trans == null) {
            throw new IllegalArgumentException("Transaction cannot be null");
        }

        if (sourceMessageId == null ||
                sourceMessageId.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Gmail message ID cannot be empty"
            );
        }

        String messageId = sourceMessageId.trim();

        // Prevent duplicate Gmail imports
        if (repo.existsBySourceMessageId(messageId)) {
            return null;
        }

        trans.setSourceMessageId(messageId);

        return addExpense(trans);
    }

    // ============================================================
    // UPDATE TRANSACTION
    // ============================================================

    public Transaction updateTransaction(
            Long id,
            Transaction updatedTransaction) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Transaction ID cannot be null"
            );
        }

        if (updatedTransaction == null) {
            throw new IllegalArgumentException(
                    "Updated transaction cannot be null"
            );
        }

        Transaction existingTransaction =
                repo.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Transaction not found with ID: " + id
                                )
                        );

        existingTransaction.setDescription(
                updatedTransaction.getDescription()
        );

        existingTransaction.setAmount(
                updatedTransaction.getAmount()
        );

        existingTransaction.setType(
                updatedTransaction.getType()
        );

        existingTransaction.setCategory(
                updatedTransaction.getCategory()
        );

        existingTransaction.setDate(
                updatedTransaction.getDate()
        );

        if (updatedTransaction.getBank() != null &&
                !updatedTransaction.getBank().trim().isEmpty()) {

            existingTransaction.setBank(
                    updatedTransaction.getBank().trim()
            );
        }

        return repo.save(existingTransaction);
    }

    // ============================================================
    // DELETE TRANSACTION
    // ============================================================

    public void deleteTransaction(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Transaction ID cannot be null"
            );
        }

        if (!repo.existsById(id)) {
            throw new RuntimeException(
                    "Transaction not found with ID: " + id
            );
        }

        repo.deleteById(id);
    }

    // ============================================================
    // GET TRANSACTIONS BY DATE
    // ============================================================

    public List<Transaction> getListOfTransactionsBasedOffOfDate(
            LocalDate date) {

        if (date == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        return repo.getListOfTransactionsBasedOffOfDate(date);
    }

    // ============================================================
    // GET TRANSACTIONS BETWEEN DATES
    // ============================================================

    public List<Transaction> getListOfTransactionsBasedOfFilter(
            LocalDate sourceDate,
            LocalDate targetDate) {

        if (sourceDate == null || targetDate == null) {
            throw new NullPointerException(
                    "Dates must not be null"
            );
        }

        return repo.getFilteredTransactionsFilteredByDate(
                sourceDate,
                targetDate
        );
    }

    // ============================================================
    // GET TRANSACTIONS BY CATEGORY + TYPE
    // ============================================================

    public List<Transaction> getTransactionsByCategoryAndType(
            Category category,
            TransactionType type) {

        if (category == null || type == null) {
            return Collections.emptyList();
        }

        /*
         * IMPORTANT:
         * The repository method used by the tests is:
         *
         * getTransactionsByCategoryAndTypeNative(String, String)
         *
         * Therefore convert the enums to their database string values.
         */
        return repo.getTransactionsByCategoryAndTypeNative(
                category.name(),
                type.name()
        );
    }

    // ============================================================
    // CALCULATE BALANCE
    // ============================================================

    public BigDecimal getBalanceByDate(
            LocalDate date0,
            LocalDate date1) {

        if (date0 == null || date1 == null) {
            throw new NullPointerException(
                    "Dates must not be null"
            );
        }

        List<Transaction> transactions =
                repo.getFilteredTransactionsByDate(
                        date0,
                        date1
                );

        return calculateBalance(transactions);
    }

    // ============================================================
    // DAILY SUMMARY
    // ============================================================

    public MonthlySummary getDailySummary(LocalDate date) {

        if (date == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        List<Transaction> transactions =
                repo.getListOfTransactionsBasedOffOfDate(date);

        return createSummary(transactions);
    }

    // ============================================================
    // WEEKLY SUMMARY
    // ============================================================

    public MonthlySummary getWeeklySummary(LocalDate endDate) {

        if (endDate == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        LocalDate startDate = endDate.minusDays(6);

        List<Transaction> transactions =
                repo.getFilteredTransactionsByDate(
                        startDate,
                        endDate
                );

        return createSummary(transactions);
    }

    // ============================================================
    // MONTHLY SUMMARY
    // ============================================================

    public MonthlySummary getMonthlySummary(LocalDate endDate) {

        if (endDate == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        LocalDate startDate = endDate.minusDays(30);

        List<Transaction> transactions =
                repo.findTransactionsByDateRange(
                        startDate,
                        endDate
                );

        return createSummary(transactions);
    }

    // ============================================================
    // YEARLY SUMMARY
    // ============================================================

    public MonthlySummary getYearlySummary(LocalDate endDate) {

        if (endDate == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        LocalDate startDate = endDate.minusDays(364);

        List<Transaction> transactions =
                repo.getFilteredTransactionsByDate(
                        startDate,
                        endDate
                );

        return createSummary(transactions);
    }

    // ============================================================
    // DAILY CATEGORY SUMMARY
    // ============================================================

    public List<CategorySummary> getDailySummaryGroupedByCategory(
            LocalDate date) {

        if (date == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        List<Transaction> transactions =
                repo.getListOfTransactionsBasedOffOfDate(date);

        return groupTransactionsByCategory(transactions);
    }

    // ============================================================
    // WEEKLY CATEGORY SUMMARY
    // ============================================================

    public List<CategorySummary> getWeeklySummaryGroupedByCategory(
            LocalDate endDate) {

        if (endDate == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        LocalDate startDate = endDate.minusDays(6);

        List<Transaction> transactions =
                repo.getFilteredTransactionsByDate(
                        startDate,
                        endDate
                );

        return groupTransactionsByCategory(transactions);
    }

    // ============================================================
    // MONTHLY CATEGORY SUMMARY
    // ============================================================

    public List<CategorySummary> getMonthlySummaryGroupedByCategory(
            LocalDate endDate) {

        if (endDate == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        LocalDate startDate = endDate.minusDays(30);

        /*
         * First use the repository's monthly aggregation query.
         * This is important because ExpenseServiceTest mocks this
         * exact repository method.
         */
        List<Object[]> results =
                repo.getMonthlyCategorySummary(
                        startDate,
                        endDate
                );

        if (results != null && !results.isEmpty()) {

            return convertMonthlyCategoryResults(results);
        }

        /*
         * Fallback:
         * If the aggregate query returns no rows, load the actual
         * transactions and group them in Java.
         *
         * This also makes the dashboard more robust if the database
         * query returns an empty result.
         */
        List<Transaction> transactions =
                repo.findTransactionsByDateRange(
                        startDate,
                        endDate
                );

        return groupTransactionsByCategory(transactions);
    }

    // ============================================================
    // YEARLY CATEGORY SUMMARY
    // ============================================================

    public List<CategorySummary> getYearlySummaryGroupedByCategory(
            LocalDate endDate) {

        if (endDate == null) {
            throw new NullPointerException(
                    "Date must not be null"
            );
        }

        LocalDate startDate = endDate.minusDays(364);

        List<Transaction> transactions =
                repo.getFilteredTransactionsByDate(
                        startDate,
                        endDate
                );

        return groupTransactionsByCategory(transactions);
    }

    // ============================================================
    // CONVERT MONTHLY CATEGORY QUERY RESULT
    // ============================================================

    private List<CategorySummary> convertMonthlyCategoryResults(
            List<Object[]> results) {

        if (results == null || results.isEmpty()) {
            return Collections.emptyList();
        }

        return results.stream()
                .filter(row ->
                        row != null &&
                        row.length >= 3 &&
                        row[0] != null
                )
                .map(row -> {

                    String category = row[0].toString();

                    BigDecimal totalIncome =
                            convertToBigDecimal(row[1]);

                    BigDecimal totalExpense =
                            convertToBigDecimal(row[2]);

                    return new CategorySummary(
                            category,
                            totalIncome,
                            totalExpense
                    );
                })
                .collect(Collectors.toList());
    }

    // ============================================================
    // CONVERT DATABASE VALUE TO BIGDECIMAL
    // ============================================================

    private BigDecimal convertToBigDecimal(Object value) {

        if (value == null) {
            return BigDecimal.ZERO;
        }

        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }

        if (value instanceof Number) {
            return BigDecimal.valueOf(
                    ((Number) value).doubleValue()
            );
        }

        return new BigDecimal(value.toString());
    }

    // ============================================================
    // CREATE SUMMARY
    // ============================================================

    private MonthlySummary createSummary(
            List<Transaction> transactions) {

        if (transactions == null ||
                transactions.isEmpty()) {

            return new MonthlySummary(
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO
            );
        }

        BigDecimal totalIncome =
                transactions.stream()
                        .filter(t ->
                                t != null &&
                                t.getType() ==
                                        TransactionType.INCOME
                        )
                        .map(Transaction::getAmount)
                        .filter(amount -> amount != null)
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        BigDecimal totalExpense =
                transactions.stream()
                        .filter(t ->
                                t != null &&
                                t.getType() ==
                                        TransactionType.EXPENSE
                        )
                        .map(Transaction::getAmount)
                        .filter(amount -> amount != null)
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        BigDecimal balance =
                totalIncome.subtract(totalExpense);

        return new MonthlySummary(
                totalIncome,
                totalExpense,
                balance
        );
    }

    // ============================================================
    // CALCULATE BALANCE
    // ============================================================

    private BigDecimal calculateBalance(
            List<Transaction> transactions) {

        if (transactions == null ||
                transactions.isEmpty()) {

            return BigDecimal.ZERO;
        }

        BigDecimal income =
                transactions.stream()
                        .filter(t ->
                                t != null &&
                                t.getType() ==
                                        TransactionType.INCOME
                        )
                        .map(Transaction::getAmount)
                        .filter(amount -> amount != null)
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        BigDecimal expense =
                transactions.stream()
                        .filter(t ->
                                t != null &&
                                t.getType() ==
                                        TransactionType.EXPENSE
                        )
                        .map(Transaction::getAmount)
                        .filter(amount -> amount != null)
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        return income.subtract(expense);
    }

    // ============================================================
    // GROUP TRANSACTIONS BY CATEGORY
    // ============================================================

    private List<CategorySummary> groupTransactionsByCategory(
            List<Transaction> transactions) {

        if (transactions == null ||
                transactions.isEmpty()) {

            return Collections.emptyList();
        }

        Map<String, BigDecimal> incomeMap =
                new LinkedHashMap<>();

        Map<String, BigDecimal> expenseMap =
                new LinkedHashMap<>();

        for (Transaction transaction : transactions) {

            if (transaction == null ||
                    transaction.getCategory() == null ||
                    transaction.getAmount() == null ||
                    transaction.getType() == null) {

                continue;
            }

            String category =
                    transaction.getCategory().name();

            BigDecimal amount =
                    transaction.getAmount();

            if (transaction.getType() ==
                    TransactionType.INCOME) {

                incomeMap.put(
                        category,
                        incomeMap.getOrDefault(
                                category,
                                BigDecimal.ZERO
                        ).add(amount)
                );

            } else if (transaction.getType() ==
                    TransactionType.EXPENSE) {

                expenseMap.put(
                        category,
                        expenseMap.getOrDefault(
                                category,
                                BigDecimal.ZERO
                        ).add(amount)
                );
            }
        }

        Map<String, CategorySummary> resultMap =
                new LinkedHashMap<>();

        /*
         * Add income categories first.
         */
        for (String category : incomeMap.keySet()) {

            resultMap.put(
                    category,
                    new CategorySummary(
                            category,
                            incomeMap.getOrDefault(
                                    category,
                                    BigDecimal.ZERO
                            ),
                            expenseMap.getOrDefault(
                                    category,
                                    BigDecimal.ZERO
                            )
                    )
            );
        }

        /*
         * Add expense-only categories.
         */
        for (String category : expenseMap.keySet()) {

            if (!resultMap.containsKey(category)) {

                resultMap.put(
                        category,
                        new CategorySummary(
                                category,
                                BigDecimal.ZERO,
                                expenseMap.get(category)
                        )
                );
            }
        }

        return resultMap.values()
                .stream()
                .collect(Collectors.toList());
    }
}


