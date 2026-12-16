package com.daljoalab.pickshot.account.repository;

import com.daljoalab.pickshot.global.firebase.Futures;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.SetOptions;
import com.google.cloud.firestore.WriteBatch;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class FirestoreConsentRepository implements ConsentRepository {

    private final Firestore firestore;

    public FirestoreConsentRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void append(String uid, List<Consent> consents) {
        DocumentReference root = firestore.collection("consents").document(uid);
        WriteBatch batch = firestore.batch();
        Map<String, Object> latest = new HashMap<>();
        for (Consent c : consents) {
            batch.create(root.collection("items").document(), Map.of(
                    "type", c.type(),
                    "version", c.version(),
                    "granted", c.granted(),
                    "created_at", FieldValue.serverTimestamp()));
            latest.put(c.type(), Map.of("version", c.version(), "granted", c.granted(),
                    "updated_at", FieldValue.serverTimestamp()));
        }
        batch.set(root, Map.of("owner_uid", uid, "latest", latest), SetOptions.merge());
        Futures.await(batch.commit());
    }

    @Override
    public void deleteAll(String uid) {
        Futures.await(firestore.recursiveDelete(firestore.collection("consents").document(uid)));
    }
}
