package com.example.demo.gmail;


import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;



public class KarnatakaBankParser {


    public static class ParsedTransaction {


        private BigDecimal amount;
        private String type;
        private String category;
        private String upiReference;
        private String merchant;



        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }



        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }



        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }



        public String getUpiReference() {
            return upiReference;
        }

        public void setUpiReference(String upiReference) {
            this.upiReference = upiReference;
        }



        public String getMerchant() {
            return merchant;
        }

        public void setMerchant(String merchant) {
            this.merchant = merchant;
        }

    }







    public static ParsedTransaction parse(
            String emailText) {



        ParsedTransaction transaction =
                new ParsedTransaction();



        if(emailText == null) {

            transaction.setMerchant("UNKNOWN");
            return transaction;

        }



        String text =
                emailText
                .replace("\n", " ")
                .replace("\r", " ")
                .replaceAll("\\s+", " ")
                .trim();








        // ==============================
        // TYPE
        // ==============================


        if(text.toUpperCase()
                .contains("DEBITED")) {


            transaction.setType(
                    "EXPENSE"
            );


        }
        else if(text.toUpperCase()
                .contains("CREDITED")) {


            transaction.setType(
                    "INCOME"
            );


        }
        else {


            transaction.setType(
                    "UNKNOWN"
            );

        }









        // ==============================
        // AMOUNT
        // ==============================


        Pattern amountPattern =
                Pattern.compile(
                "Rs\\.?\\s*([0-9,]+\\.\\d{2})"
                );


        Matcher amountMatcher =
                amountPattern.matcher(text);



        if(amountMatcher.find()) {


            transaction.setAmount(

                    new BigDecimal(

                    amountMatcher
                    .group(1)
                    .replace(",", "")

                    )

            );


        }









        // ==============================
        // UPI REFERENCE
        // ==============================


        Pattern upiPattern =
                Pattern.compile(
                "UPI:([0-9]+)"
                );


        Matcher upiMatcher =
                upiPattern.matcher(text);



        if(upiMatcher.find()) {


            transaction.setUpiReference(
                    upiMatcher.group(1)
            );


        }









        // ==============================
        // MERCHANT FINAL VERSION
        // ==============================
        //
        // Example:
        //
        // UPI:443212271084:user@okicici(MD SARFRAJ ANSARI):-clear Balance
        //
        // Output:
        //
        // MD SARFRAJ ANSARI
        //
        // ==============================


        String merchant =
                "UNKNOWN";



        Pattern merchantPattern =
                Pattern.compile(
                "UPI:[0-9]+:.*?\\((.*?)\\)"
                );



        Matcher merchantMatcher =
                merchantPattern.matcher(text);



        if(merchantMatcher.find()) {


            merchant =
                    merchantMatcher
                    .group(1)
                    .trim();


        }



        // Remove unwanted text if Gmail body damages brackets

        if(merchant.contains("-clear")) {


            merchant =
                    merchant
                    .split("-clear")[0]
                    .trim();

        }



        if(merchant.contains("Balance")) {


            merchant =
                    merchant
                    .split("Balance")[0]
                    .trim();

        }



        transaction.setMerchant(
                merchant
        );









        // ==============================
        // CATEGORY
        // ==============================


        if("EXPENSE".equals(
                transaction.getType())) {


            transaction.setCategory(
                    "UPI_TRANSACTIONS_DEBIT"
            );


        }
        else if("INCOME".equals(
                transaction.getType())) {


            transaction.setCategory(
                    "UPI_TRANSACTIONS_CREDIT"
            );


        }
        else {


            transaction.setCategory(
                    "UNKNOWN"
            );

        }






        return transaction;


    }


}