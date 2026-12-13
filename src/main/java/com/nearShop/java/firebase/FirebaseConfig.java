
package com.nearShop.java.firebase;

import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;

@Configuration
public class FirebaseConfig {

    @Value("${firebase.credentials}")
    private String credentials;

    @Bean
    public FirebaseApp firebaseApp() throws IOException {

        if (!FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.getInstance();
        }

        if (credentials == null || credentials.isBlank()) {
            throw new IllegalStateException(
                "Firebase credentials are missing"
            );
        }

        byte[] decodedCredentials;

        try {
            decodedCredentials = Base64.getDecoder()
                    .decode(credentials.trim());

        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                "Firebase credentials are not valid Base64", e
            );
        }

        try (ByteArrayInputStream inputStream =
                new ByteArrayInputStream(decodedCredentials)) {

            ServiceAccountCredentials googleCredentials =
                ServiceAccountCredentials.fromStream(inputStream);

            FirebaseOptions options =
                FirebaseOptions.builder()
                    .setCredentials(googleCredentials)
                    .build();

            FirebaseApp firebaseApp =
                FirebaseApp.initializeApp(options);

            System.out.println(
                "Firebase initialized successfully"
            );

            return firebaseApp;
        }
    }

    @Bean
    public FirebaseMessaging firebaseMessaging(
            FirebaseApp firebaseApp
    ) {
        return FirebaseMessaging.getInstance(firebaseApp);
    }
}
