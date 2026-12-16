package com.daljoalab.pickshot.account.repository;

import com.daljoalab.pickshot.global.firebase.Futures;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.WriteBatch;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

@Repository
public class FirestoreDeviceRepository implements DeviceRepository {

    private final Firestore firestore;

    public FirestoreDeviceRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void upsert(Device d) {
        Map<String, Object> data = new HashMap<>();
        data.put("owner_uid", d.ownerUid());
        data.put("platform", d.platform());
        data.put("fcm_token", d.fcmToken());
        data.put("app_version", d.appVersion());
        data.put("last_seen_at", FieldValue.serverTimestamp());
        Futures.await(firestore.collection("devices").document(d.deviceId()).set(data));
    }

    @Override
    public void deleteAllByOwner(String uid) {
        var docs = Futures.await(firestore.collection("devices").whereEqualTo("owner_uid", uid).get()).getDocuments();
        if (docs.isEmpty()) {
            return;
        }
        WriteBatch batch = firestore.batch();
        for (QueryDocumentSnapshot doc : docs) {
            batch.delete(doc.getReference());
        }
        Futures.await(batch.commit());
    }
}
