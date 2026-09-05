package com.example.demo.gmail;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.demo.model.GmailAccount;
import com.example.demo.repository.GmailAccountRepository;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;

import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;

import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;

@Service
public class GmailService {

    private final GmailAccountRepository accountRepository;

    public GmailService(GmailAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    private static final String APPLICATION_NAME =
            "Rupee Route";

    private static final GsonFactory JSON_FACTORY =
            GsonFactory.getDefaultInstance();

    private static final List<String> SCOPES =
            Collections.singletonList(
                    GmailScopes.GMAIL_READONLY
            );

    /*
     * Render:
     * GOOGLE_CREDENTIALS_FILE=/etc/secrets/client_secret.json
     *
     * Local:
     * credentials/client_secret_....json
     */
    private static final String CREDENTIALS_FILE_PATH =
            System.getenv().getOrDefault(
                    "GOOGLE_CREDENTIALS_FILE",
                    "credentials/client_secret_627482298401-i5fuhjt2grkq0c8njotorlrungv5ps4c.apps.googleusercontent.com.json"
            );

    /*
     * Base64 version of:
     *
     * credentials/tokens-account1/StoredCredential
     *
     * This is supplied to Render through:
     *
     * GOOGLE_STORED_CREDENTIAL_BASE64
     */
    private static final String STORED_CREDENTIAL_BASE64 =
            System.getenv("GOOGLE_STORED_CREDENTIAL_BASE64");

    /*
     * Temporary directory used by Render/local machine
     * to reconstruct StoredCredential.
     */
    private static final String TOKEN_DIRECTORY =
            System.getProperty("java.io.tmpdir")
            + File.separator
            + "rupee-route-tokens";

    public Gmail getGmailService()
            throws Exception {

        /*
         * =========================================================
         * 1. Check Google client-secret file
         * =========================================================
         */

        File credentialsFile =
                new File(CREDENTIALS_FILE_PATH);

        if (!credentialsFile.exists()) {

            throw new RuntimeException(
                    "Google credentials file not found: "
                    + CREDENTIALS_FILE_PATH
            );
        }

        /*
         * =========================================================
         * 2. Read Google client secret
         * =========================================================
         */

        GoogleClientSecrets clientSecrets;

        try (InputStream in =
                     new FileInputStream(credentialsFile)) {

            clientSecrets =
                    GoogleClientSecrets.load(
                            JSON_FACTORY,
                            new InputStreamReader(
                                    in,
                                    StandardCharsets.UTF_8
                            )
                    );
        }

        /*
         * =========================================================
         * 3. Create temporary token directory
         * =========================================================
         */

        File tokenDirectory =
                new File(TOKEN_DIRECTORY);

        if (!tokenDirectory.exists()) {

            Files.createDirectories(
                    tokenDirectory.toPath()
            );
        }

        /*
         * =========================================================
         * 4. Recreate StoredCredential from Base64
         * =========================================================
         */

        if (STORED_CREDENTIAL_BASE64 != null
                && !STORED_CREDENTIAL_BASE64.trim().isEmpty()) {

            File storedCredential =
                    new File(
                            tokenDirectory,
                            "StoredCredential"
                    );

            byte[] credentialBytes;

            try {

                credentialBytes =
                        Base64.getDecoder().decode(
                                STORED_CREDENTIAL_BASE64.trim()
                        );

            } catch (IllegalArgumentException e) {

                throw new RuntimeException(
                        "GOOGLE_STORED_CREDENTIAL_BASE64 is not valid Base64.",
                        e
                );
            }

            try (FileOutputStream output =
                         new FileOutputStream(
                                 storedCredential
                         )) {

                output.write(credentialBytes);
            }
        }

        /*
         * =========================================================
         * 5. Create secure Google HTTP transport
         * =========================================================
         */

        var httpTransport =
                GoogleNetHttpTransport
                        .newTrustedTransport();

        /*
         * =========================================================
         * 6. Create OAuth flow
         * =========================================================
         */

        GoogleAuthorizationCodeFlow flow =
                new GoogleAuthorizationCodeFlow.Builder(

                        httpTransport,

                        JSON_FACTORY,

                        clientSecrets,

                        SCOPES

                )
                .setDataStoreFactory(
                        new FileDataStoreFactory(
                                tokenDirectory
                        )
                )
                .setAccessType("offline")
                .build();

        /*
         * =========================================================
         * 7. First try the existing StoredCredential
         * =========================================================
         *
         * This is important for Render.
         *
         * If the StoredCredential is valid, Render will use it
         * directly and will NOT try to open a browser.
         */

        Credential credential =
                flow.loadCredential("user");

        /*
         * =========================================================
         * 8. If no StoredCredential exists
         * =========================================================
         *
         * This fallback is useful when running locally.
         *
         * On Render, you should already have a valid
         * StoredCredential supplied through the environment variable.
         */

        if (credential == null) {

            LocalServerReceiver receiver =
                    new LocalServerReceiver.Builder()
                            .setPort(8081)
                            .build();

            credential =
                    new AuthorizationCodeInstalledApp(
                            flow,
                            receiver
                    )
                    .authorize("user");
        }

        /*
         * =========================================================
         * 9. Build Gmail service
         * =========================================================
         */

        return new Gmail.Builder(

                httpTransport,

                JSON_FACTORY,

                credential

        )
        .setApplicationName(
                APPLICATION_NAME
        )
        .build();
    }

    /*
     * =============================================================
     * GET BANK EMAILS
     * =============================================================
     */

    public List<Message> getBankMessages(
            Integer accountNumber)
            throws Exception {

        GmailAccount account =
                accountRepository
                        .findByAccountNumber(
                                accountNumber
                        );

        if (account == null) {

            throw new RuntimeException(
                    "Gmail account not found"
            );
        }

        Gmail gmail =
                getGmailService();

        String query =
                "from:"
                + account.getBankEmail();

        ListMessagesResponse response =
                gmail.users()
                        .messages()
                        .list("me")
                        .setQ(query)
                        .setMaxResults(10L)
                        .execute();

        if (response.getMessages() == null) {

            return Collections.emptyList();
        }

        return response.getMessages();
    }

    /*
     * =============================================================
     * GET FULL EMAIL
     * =============================================================
     */

    public Message getMessageDetails(
            Integer accountNumber,
            String messageId)
            throws Exception {

        GmailAccount account =
                accountRepository
                        .findByAccountNumber(
                                accountNumber
                        );

        if (account == null) {

            throw new RuntimeException(
                    "Gmail account not found"
            );
        }

        Gmail gmail =
                getGmailService();

        return gmail.users()
                .messages()
                .get(
                        "me",
                        messageId
                )
                .setFormat("full")
                .execute();
    }

    /*
     * =============================================================
     * EXTRACT EMAIL BODY
     * =============================================================
     */

    public String getMessageBody(
            Message message) {

        StringBuilder body =
                new StringBuilder();

        if (message.getPayload() != null) {

            extractParts(
                    message.getPayload(),
                    body
            );
        }

        return body.toString();
    }

    private void extractParts(
            MessagePart part,
            StringBuilder body) {

        if (part == null) {
            return;
        }

        if (part.getBody() != null
                && part.getBody().getData() != null) {

            byte[] decoded =
                    Base64.getUrlDecoder()
                            .decode(
                                    part.getBody()
                                            .getData()
                            );

            body.append(
                    new String(
                            decoded,
                            StandardCharsets.UTF_8
                    )
            );
        }

        if (part.getParts() != null) {

            for (MessagePart child :
                    part.getParts()) {

                extractParts(
                        child,
                        body
                );
            }
        }
    }
}