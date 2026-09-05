package com.example.demo.gmail;


import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Base64;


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



    public GmailService(
            GmailAccountRepository accountRepository) {


        this.accountRepository =
                accountRepository;

    }







    private static final String APPLICATION_NAME =
            "Rupee Route";



    private static final GsonFactory JSON_FACTORY =
            GsonFactory.getDefaultInstance();





    private static final List<String> SCOPES =
            Collections.singletonList(
                    GmailScopes.GMAIL_READONLY
            );







    private static final String CREDENTIALS_FILE_PATH =
            "credentials/client_secret_627482298401-i5fuhjt2grkq0c8njotorlrungv5ps4c.apps.googleusercontent.com.json";







    private static final String TOKEN_DIRECTORY =
            "credentials/tokens-account1";










    public Gmail getGmailService()
            throws Exception {



        InputStream in =
                new FileInputStream(
                        new File(
                                CREDENTIALS_FILE_PATH
                        )
                );





        GoogleClientSecrets clientSecrets =
                GoogleClientSecrets.load(
                        JSON_FACTORY,
                        new InputStreamReader(in)
                );






        var httpTransport =
                GoogleNetHttpTransport
                .newTrustedTransport();







        GoogleAuthorizationCodeFlow flow =
                new GoogleAuthorizationCodeFlow.Builder(

                        httpTransport,

                        JSON_FACTORY,

                        clientSecrets,

                        SCOPES

                )

                .setDataStoreFactory(

                        new FileDataStoreFactory(

                                new File(
                                        TOKEN_DIRECTORY
                                )

                        )

                )

                .setAccessType(
                        "offline"
                )

                .build();







        LocalServerReceiver receiver =
                new LocalServerReceiver.Builder()
                .setPort(8081)
                .build();







        Credential credential =
                new AuthorizationCodeInstalledApp(
                        flow,
                        receiver
                )
                .authorize(
                        "user"
                );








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












    public List<Message> getBankMessages(
            Integer accountNumber)
            throws Exception {




        GmailAccount account =
                accountRepository
                .findByAccountNumber(
                        accountNumber
                );




        if(account == null) {


            throw new RuntimeException(
                    "Gmail account not found"
            );

        }






        Gmail gmail =
                getGmailService();






        String query =
                "from:"
                +
                account.getBankEmail();






        ListMessagesResponse response =
                gmail.users()
                .messages()
                .list("me")
                .setQ(query)
                .setMaxResults(10L)
                .execute();






        if(response.getMessages()==null) {


            return Collections.emptyList();

        }






        return response.getMessages();



    }









    public Message getMessageDetails(

            Integer accountNumber,

            String messageId

    )
            throws Exception {




        GmailAccount account =
                accountRepository
                .findByAccountNumber(
                        accountNumber
                );





        if(account == null) {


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
                .setFormat(
                        "full"
                )
                .execute();



    }









    // ============================================================
    // EXTRACT EMAIL BODY
    // ============================================================


    public String getMessageBody(
            Message message) {



        StringBuilder body =
                new StringBuilder();




        if(message.getPayload()!=null) {


            extractParts(
                    message.getPayload(),
                    body
            );

        }




        return body.toString();



    }









    private void extractParts(

            MessagePart part,

            StringBuilder body

    ) {



        if(part == null) {

            return;

        }






        if(part.getBody()!=null
                &&
           part.getBody().getData()!=null) {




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






        if(part.getParts()!=null) {



            for(MessagePart child :
                    part.getParts()) {



                extractParts(
                        child,
                        body
                );


            }


        }



    }



}