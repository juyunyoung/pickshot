package com.daljoalab.pickshot.global.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ImpersonatedCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.util.List;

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

    @Bean
    @Profile("!local")
    Storage storage(PickshotProperties props) throws IOException {
        return StorageOptions.newBuilder()
                .setProjectId(props.firebaseProjectId())
                .setCredentials(GoogleCredentials.getApplicationDefault())
                .build()
                .getService();
    }

    /**
     * 내 컴퓨터의 gcloud 로그인은 서명 URL을 만들 수 없어서, STORAGE_SIGNER 서비스 계정의 이름을 빌려 서명한다.
     * Cloud Run은 자기 서비스 계정으로 서명하므로 비워 둔다.
     */
    @Bean
    @ConditionalOnExpression("!'${pickshot.storage-signer:}'.isBlank()")
    ImpersonatedCredentials storageSigner(PickshotProperties props) throws IOException {
        return ImpersonatedCredentials.create(GoogleCredentials.getApplicationDefault(), props.storageSigner(),
                null, List.of("https://www.googleapis.com/auth/cloud-platform"), 3600);
    }
}
