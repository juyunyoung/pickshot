package com.daljoalab.pickshot.house.repository;

import com.daljoalab.pickshot.global.firebase.Batches;
import com.daljoalab.pickshot.global.firebase.Futures;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.daljoalab.pickshot.global.firebase.Timestamps.toInstant;
import static com.daljoalab.pickshot.global.firebase.Timestamps.toTimestamp;

@Repository
public class FirestoreHouseRepository implements HouseRepository {

    private static final String COLLECTION = "houses";

    private final Firestore firestore;

    public FirestoreHouseRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public Optional<HouseDocument> findById(String id) {
        DocumentSnapshot snap = Futures.await(firestore.collection(COLLECTION).document(id).get());
        return snap.exists() ? Optional.of(toHouse(snap)) : Optional.empty();
    }

    @Override
    public List<HouseDocument> findAllByOwner(String uid) {
        return Futures.await(firestore.collection(COLLECTION).whereEqualTo("owner_uid", uid).get())
                .getDocuments().stream().map(FirestoreHouseRepository::toHouse).toList();
    }

    @Override
    public void save(HouseDocument h) {
        Map<String, Object> data = new HashMap<>();
        data.put("owner_uid", h.ownerUid());
        data.put("title", h.title());
        data.put("memo", h.memo());
        data.put("cover_image_path", h.coverImagePath());
        data.put("cover_thumb_path", h.coverThumbPath());
        data.put("created_at", toTimestamp(h.createdAt()));
        data.put("updated_at", toTimestamp(h.updatedAt()));
        Futures.await(firestore.collection(COLLECTION).document(h.id()).set(data));
    }

    @Override
    public void delete(String id) {
        Futures.await(firestore.collection(COLLECTION).document(id).delete());
    }

    @Override
    public void deleteAllByOwner(String uid) {
        Batches.deleteAll(firestore, firestore.collection(COLLECTION).whereEqualTo("owner_uid", uid));
    }

    private static HouseDocument toHouse(DocumentSnapshot s) {
        return new HouseDocument(
                s.getId(),
                s.getString("owner_uid"),
                s.getString("title"),
                s.getString("memo"),
                s.getString("cover_image_path"),
                s.getString("cover_thumb_path"),
                toInstant(s.getTimestamp("created_at")),
                toInstant(s.getTimestamp("updated_at")));
    }
}
