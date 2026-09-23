package com.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.io.File;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${app.firebase.enabled:false}")
    private boolean firebaseEnabled;

    @Value("${app.firebase.credentials-path:firebase-service-account.json}")
    private String credentialsPath;

    @Value("${app.firebase.storage-bucket:reverse-overleaf-mock.appspot.com}")
    private String storageBucket;

    @PostConstruct
    public void initialize() {
        if (!firebaseEnabled) {
            log.info("Firebase integration is in STANDBY/MOCK mode. Using in-memory cloud abstraction.");
            return;
        }

        File credentialsFile = new File(credentialsPath);
        if (credentialsFile.exists()) {
            log.info("Found Firebase service account credentials at: {}. Initializing FirebaseApp...", credentialsPath);
            // In Part 2: FirebaseApp.initializeApp(options)
        } else {
            log.warn("Firebase credentials not found at: {}. Falling back to storage abstraction.", credentialsPath);
        }
    }

    public boolean isFirebaseEnabled() {
        return firebaseEnabled;
    }

    public String getStorageBucket() {
        return storageBucket;
    }
}
