
package com.example.demo.gmail;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.constants.Category;
import com.example.demo.constants.TransactionType;
import com.example.demo.model.Transaction;
import com.example.demo.service.ExpenseService;

import com.google.api.services.gmail.model.Message;

@RestController
public class GmailTestController {

    private final ExpenseService expenseService;
    private final GmailService gmailService;

    public GmailTestController(
            ExpenseService expenseService,
            GmailService gmailService) {

        this.expenseService = expenseService;
        this.gmailService = gmailService;
    }

    // ============================================================
    // STEP 18 - AUTOMATIC GMAIL IMPORT
    // ============================================================

    /*
     * This endpoint can still be opened manually:
     *
     * http://localhost:8080/gmail/test-account1
     *
     * It also runs automatically every 5 minutes.
     */

    @GetMapping("/gmail/test-account1")
    @Scheduled(fixedRate = 300000)
    public String testGmailAccount1() {

        try {

            List<Message> messages =
                    gmailService.getBankMessages(1);

            if (messages == null || messages.isEmpty()) {

                return """
                        <html>
                        <body>

                        <h1>Rupee Route</h1>

                        <h2>No Bank Messages Found</h2>

                        <p>
                        No bank transaction emails were found.
                        </p>

                        <a href="/gmail.html">
                        Back to Gmail Accounts
                        </a>

                        </body>
                        </html>
                        """;
            }

            int imported = 0;
            int skipped = 0;
            int failed = 0;

            StringBuilder html =
                    new StringBuilder();

            html.append("""
                    <html>
                    <body>

                    <h1>Rupee Route</h1>

                    <h2>Automatic Gmail Import</h2>
                    """);

            for (Message message : messages) {

                if (message == null ||
                        message.getId() == null) {

                    failed++;
                    continue;
                }

                String messageId =
                        message.getId();

                try {

                    // ====================================================
                    // GET COMPLETE GMAIL MESSAGE
                    // ====================================================

                    Message fullMessage =
                            gmailService.getMessageDetails(
                                    1,
                                    messageId
                            );

                    // ====================================================
                    // GET EMAIL BODY
                    // ====================================================

                    String emailBody =
                            gmailService.getMessageBody(
                                    fullMessage
                            );

                    // ====================================================
                    // PARSE KARNATAKA BANK EMAIL
                    // ====================================================

                    KarnatakaBankParser.ParsedTransaction parsed =
                            KarnatakaBankParser.parse(
                                    emailBody
                            );

                    // ====================================================
                    // VALIDATE AMOUNT
                    // ====================================================

                    if (parsed.getAmount() == null) {

                        failed++;

                        html.append(
                                "<p><b>Failed:</b> Amount not found</p>"
                        );

                        continue;
                    }

                    // ====================================================
                    // VALIDATE TYPE
                    // ====================================================

                    if (!"INCOME".equals(parsed.getType())
                            &&
                        !"EXPENSE".equals(parsed.getType())) {

                        failed++;

                        html.append(
                                "<p><b>Failed:</b> Transaction type not found</p>"
                        );

                        continue;
                    }

                    // ====================================================
                    // VALIDATE CATEGORY
                    // ====================================================

                    if (parsed.getCategory() == null ||
                            "UNKNOWN".equals(parsed.getCategory())) {

                        failed++;

                        html.append(
                                "<p><b>Failed:</b> Category not found</p>"
                        );

                        continue;
                    }

                    // ====================================================
                    // CREATE TRANSACTION
                    // ====================================================

                    Transaction transaction =
                            new Transaction();

                    // ====================================================
                    // DESCRIPTION
                    // ====================================================

                    String merchant =
                            parsed.getMerchant();

                    if (merchant == null ||
                            merchant.trim().isEmpty() ||
                            "UNKNOWN".equalsIgnoreCase(
                                    merchant.trim())) {

                        transaction.setDescription(
                                "Gmail Bank Transaction"
                        );

                    } else {

                        transaction.setDescription(
                                merchant.trim()
                        );
                    }

                    // ====================================================
                    // AMOUNT
                    // ====================================================

                    transaction.setAmount(
                            parsed.getAmount()
                    );

                    // ====================================================
                    // TYPE
                    // ====================================================

                    transaction.setType(
                            TransactionType.valueOf(
                                    parsed.getType()
                            )
                    );

                    // ====================================================
                    // CATEGORY
                    // ====================================================

                    transaction.setCategory(
                            Category.valueOf(
                                    parsed.getCategory()
                            )
                    );

                    // ====================================================
                    // BANK
                    // ====================================================

                    transaction.setBank(
                            "Karnataka Bank"
                    );

                    // ====================================================
                    // TRANSACTION DATE
                    // ====================================================

                    transaction.setDate(
                            getMessageDate(fullMessage)
                    );

                    // ====================================================
                    // SAVE AUTOMATICALLY
                    // ====================================================

                    Transaction saved =
                            expenseService.saveImportedTransaction(
                                    transaction,
                                    messageId
                            );

                    // ====================================================
                    // DUPLICATE CHECK
                    // ====================================================

                    if (saved == null) {

                        skipped++;

                        html.append("<p>");

                        html.append(
                                "<b>Already imported:</b> "
                        );

                        html.append(
                                escapeHtml(
                                        transaction.getDescription()
                                )
                        );

                        html.append("</p>");

                    }

                    // ====================================================
                    // NEW TRANSACTION SAVED
                    // ====================================================

                    else {

                        imported++;

                        html.append("<p>");

                        html.append(
                                "<b>Automatically saved:</b> ₹"
                        );

                        html.append(
                                saved.getAmount()
                        );

                        html.append(
                                " — "
                        );

                        html.append(
                                escapeHtml(
                                        saved.getDescription()
                                )
                        );

                        html.append("</p>");
                    }

                } catch (Exception e) {

                    failed++;

                    html.append("<p>");

                    html.append(
                            "<b>Failed:</b> "
                    );

                    html.append(
                            escapeHtml(
                                    e.getMessage()
                            )
                    );

                    html.append("</p>");
                }
            }

            // ============================================================
            // IMPORT SUMMARY
            // ============================================================

            html.append("""
                    <hr>

                    <h3>Import Summary</h3>
                    """);

            html.append(
                    "<p><b>Imported:</b> "
            ).append(imported).append("</p>");

            html.append(
                    "<p><b>Already Imported:</b> "
            ).append(skipped).append("</p>");

            html.append(
                    "<p><b>Failed:</b> "
            ).append(failed).append("</p>");

            html.append("""
                    <br>

                    <a href="/dashboard.html">
                    Open Dashboard
                    </a>

                    <br><br>

                    <a href="/transactions.html">
                    View Transactions
                    </a>

                    <br><br>

                    <a href="/gmail.html">
                    Back to Gmail Accounts
                    </a>

                    </body>
                    </html>
                    """);

            return html.toString();

        } catch (Exception e) {

            e.printStackTrace();

            return """
                    <html>
                    <body>

                    <h1>Gmail Error</h1>

                    <p>%s</p>

                    <a href="/gmail.html">
                    Back to Gmail Accounts
                    </a>

                    </body>
                    </html>
                    """
                    .formatted(
                            escapeHtml(e.getMessage())
                    );
        }
    }

    // ============================================================
    // GET GMAIL MESSAGE DATE
    // ============================================================

    private LocalDate getMessageDate(
            Message message) {

        if (message != null &&
                message.getInternalDate() != null) {

            return Instant
                    .ofEpochMilli(
                            message.getInternalDate()
                    )
                    .atZone(
                            ZoneId.systemDefault()
                    )
                    .toLocalDate();
        }

        return LocalDate.now();
    }

    // ============================================================
    // HTML ESCAPING
    // ============================================================

    private String escapeHtml(String value) {

        if (value == null) {
            return "Unknown error";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}

