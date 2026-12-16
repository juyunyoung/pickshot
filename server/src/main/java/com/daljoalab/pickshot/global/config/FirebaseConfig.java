package com.daljoalab.pickshot.global.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

/**
 * Firebase Admin SDK 초기화.
 * - Cloud Run: 서비스 계정 기본 자격 증명(ADC) 사용, 키 파일 없음
 * - local: FIREBASE_AUTH_EMULATOR_HOST / FIRESTORE_EMULATOR_HOST 환경변수가 있으면 SDK가 에뮬레이터로 붙는다
 */
@Configuration
public class FirebaseConfig {

    @Bean
    FirebaseApp firebaseApp(PickshotProperties props) throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.getInstance();
        }
        GoogleCredentials credentials = props.isLocal()
                ? GoogleCredentials.newBuilder().build()
                : GoogleCredentials.getApplicationDefault();
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .setProjectId(props.firebaseProjectId())
                .setStorageBucket(props.userBucket())
                .build();
        return FirebaseApp.initializeApp(options);
    }

    @Bean
    FirebaseAuth firebaseAuth(FirebaseApp app) {
        return FirebaseAuth.getInstance(app);
    }

    @Bean
    Firestore firestore(FirebaseApp app) {
        return FirestoreClient.getFirestore(app);
    }
}
