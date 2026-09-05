package com.example.demo.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.model.Transaction;

public interface ExpenseRepository extends JpaRepository<Transaction, Long> {

    // ============================================================
    // GMAIL DUPLICATE CHECK
    // ============================================================

    boolean existsBySourceMessageId(String sourceMessageId);


    // ============================================================
    // GET TRANSACTIONS BY DATE
    // ============================================================

    @Query("""
        SELECT t
        FROM Transaction t
        WHERE t.date = :targetDate
        """)
    List<Transaction> getListOfTransactionsBasedOffOfDate(
            @Param("targetDate") LocalDate targetDate
    );


    // ============================================================
    // GET TRANSACTIONS BETWEEN DATES
    // ============================================================

    @Query("""
        SELECT t
        FROM Transaction t
        WHERE t.date BETWEEN :sourceDate AND :targetDate
        """)
    List<Transaction> getFilteredTransactionsFilteredByDate(
            @Param("sourceDate") LocalDate sourceDate,
            @Param("targetDate") LocalDate targetDate
    );


    // ============================================================
    // GET TRANSACTIONS BY CATEGORY AND TYPE
    // ============================================================

    @Query("""
        SELECT t
        FROM Transaction t
        WHERE t.category = :category
        AND t.type = :type
        """)
    List<Transaction> getTransactionsByCategoryAndType(
            @Param("category") String category,
            @Param("type") String type
    );


    // ============================================================
    // GET TRANSACTIONS BY CATEGORY AND TYPE - TEST METHOD
    // ============================================================

    @Query("""
        SELECT t
        FROM Transaction t
        WHERE t.category = :category
        AND t.type = :type
        """)
    List<Transaction> getTransactionsByCategoryAndTypeNative(
            @Param("category") String category,
            @Param("type") String type
    );


    // ============================================================
    // GET TRANSACTIONS FOR BALANCE
    // ============================================================

    @Query("""
        SELECT t
        FROM Transaction t
        WHERE t.date BETWEEN :startDate AND :endDate
        """)
    List<Transaction> getFilteredTransactionsByDate(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // ============================================================
    // GET TRANSACTIONS FOR MONTHLY SUMMARY
    // ============================================================

    @Query("""
        SELECT t
        FROM Transaction t
        WHERE t.date BETWEEN :startDate AND :endDate
        """)
    List<Transaction> findTransactionsByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // ============================================================
    // MONTHLY CATEGORY SUMMARY
    // ============================================================

    @Query("""
        SELECT
            t.category,
            SUM(
                CASE
                    WHEN t.type = com.example.demo.constants.TransactionType.INCOME
                    THEN t.amount
                    ELSE 0
                END
            ),
            SUM(
                CASE
                    WHEN t.type = com.example.demo.constants.TransactionType.EXPENSE
                    THEN t.amount
                    ELSE 0
                END
            )
        FROM Transaction t
        WHERE t.date BETWEEN :startDate AND :endDate
        GROUP BY t.category
        """)
    List<Object[]> getMonthlyCategorySummary(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
