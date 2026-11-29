package com.healthnow.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import java.io.FileInputStream;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FirebaseConfig {

    @Bean
    public FirebaseApp firebaseApp() throws IOException {

        if (!FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.getInstance();
        }

        String rutaJson = "src/main/resources/firebase/healthnow-c767f-firebase-adminsdk-fbsvc-6ab3d134ab.json";

        FileInputStream serviceAccount = new FileInputStream(rutaJson);

        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(
                        GoogleCredentials.fromStream(serviceAccount)
                )
                .setStorageBucket("NOMBRE_DE_TU_BUCKET")
                .build();

        return FirebaseApp.initializeApp(options);
    }
}