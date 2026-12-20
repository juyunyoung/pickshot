package com.daljoalab.pickshot.appconfig;

import com.daljoalab.pickshot.global.firebase.Futures;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;

@Repository
public class FirestoreAppConfigRepository implements AppConfigRepository {

    private final Firestore firestore;

    public FirestoreAppConfigRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public Optional<Map<String, Object>> find(String key) {
        DocumentSnapshot snap = Futures.await(firestore.collection("app_config").document(key).get());
        return snap.exists() ? Optional.ofNullable(snap.getData()) : Optional.empty();
    }
}
