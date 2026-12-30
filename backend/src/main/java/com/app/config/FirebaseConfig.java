package com.app.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.FirestoreClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${app.firebase.enabled:false}")
    private boolean firebaseEnabled;

    @Value("${app.firebase.project-id:reverse-overleaf-2026a}")
    private String projectId;

    @Value("${app.firebase.credentials-path:firebase-service-account.json}")
    private String credentialsPath;

    @Value("${app.firebase.storage-bucket:reverse-overleaf-2026a.firebasestorage.app}")
    private String storageBucket;

    @PostConstruct
    public void initialize() {
        if (!firebaseEnabled) {
            log.info("Firebase integration is DISABLED (app.firebase.enabled=false). Using in-memory development providers.");
            return;
        }

        if (!FirebaseApp.getApps().isEmpty()) {
            log.info("FirebaseApp already initialized.");
            return;
        }

        GoogleCredentials credentials = resolveCredentials();
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .setProjectId(projectId)
                .setStorageBucket(storageBucket)
                .build();

        FirebaseApp.initializeApp(options);
        log.info("FirebaseApp initialized successfully for project [{}] using Cloud Firestore storage.", projectId);
    }

    private GoogleCredentials resolveCredentials() {
        File credentialsFile = findCredentialsFile(credentialsPath);
        if (credentialsFile != null && credentialsFile.isFile()) {
            log.info("Loading Firebase service account credentials from: {}", credentialsFile.getAbsolutePath());
            try (InputStream in = new FileInputStream(credentialsFile)) {
                return GoogleCredentials.fromStream(in);
            } catch (IOException e) {
                throw new IllegalStateException(
                        "Failed to read Firebase service account credentials from: " + credentialsFile.getAbsolutePath(), e
                );
            }
        }

        String adcPath = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
        if (adcPath != null && !adcPath.isBlank()) {
            File adcFile = new File(adcPath);
            if (adcFile.isFile()) {
                log.info("Loading Firebase credentials from GOOGLE_APPLICATION_CREDENTIALS: {}", adcFile.getAbsolutePath());
                try (InputStream in = new FileInputStream(adcFile)) {
                    return GoogleCredentials.fromStream(in);
                } catch (IOException e) {
                    throw new IllegalStateException(
                            "Failed to read GOOGLE_APPLICATION_CREDENTIALS file: " + adcFile.getAbsolutePath(), e
                    );
                }
            }
        }

        throw new IllegalStateException(
                "FIREBASE_ENABLED=true, but no Firebase service account credentials were found at '"
                        + credentialsPath + "' or via GOOGLE_APPLICATION_CREDENTIALS. Refusing to start insecurely."
        );
    }

    private File findCredentialsFile(String configuredPath) {
        if (configuredPath == null || configuredPath.isBlank()) {
            return null;
        }
        File direct = new File(configuredPath);
        if (direct.isFile()) {
            return direct;
        }
        // Handle running from backend/ when .env specifies ./backend/firebase-service-account.json
        if (configuredPath.startsWith("./backend/") || configuredPath.startsWith("backend/")) {
            String stripped = configuredPath.replaceFirst("^\\./backend/|^backend/", "");
            File fallback = new File(stripped);
            if (fallback.isFile()) {
                return fallback;
            }
        }
        return null;
    }

    @Bean
    @ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true")
    public Firestore firestore() {
        return FirestoreClient.getFirestore();
    }

    @Bean
    @ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true")
    public FirebaseAuth firebaseAuth() {
        return FirebaseAuth.getInstance();
    }

    public boolean isFirebaseEnabled() {
        return firebaseEnabled;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getStorageBucket() {
        return storageBucket;
    }
}
