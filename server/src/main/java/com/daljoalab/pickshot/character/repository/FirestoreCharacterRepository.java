package com.daljoalab.pickshot.character.repository;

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
public class FirestoreCharacterRepository implements CharacterRepository {

    private static final String COLLECTION = "characters";

    private final Firestore firestore;

    public FirestoreCharacterRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public Optional<CharacterDocument> findById(String id) {
        DocumentSnapshot snap = Futures.await(firestore.collection(COLLECTION).document(id).get());
        return snap.exists() ? Optional.of(toCharacter(snap)) : Optional.empty();
    }

    @Override
    public List<CharacterDocument> findAllByOwner(String uid) {
        return Futures.await(firestore.collection(COLLECTION).whereEqualTo("owner_uid", uid).get())
                .getDocuments().stream().map(FirestoreCharacterRepository::toCharacter).toList();
    }

    @Override
    public void create(CharacterDocument c) {
        Map<String, Object> data = details(c);
        data.put("owner_uid", c.ownerUid());
        data.put("affinity", c.affinity());
        data.put("photo_count", c.photoCount());
        data.put("created_at", toTimestamp(c.createdAt()));
        Futures.await(firestore.collection(COLLECTION).document(c.id()).create(data));
    }

    @Override
    public void updateDetails(CharacterDocument c) {
        Futures.await(firestore.collection(COLLECTION).document(c.id()).update(details(c)));
    }

    @Override
    public void delete(String id) {
        Futures.await(firestore.collection(COLLECTION).document(id).delete());
    }

    @Override
    public void deleteAllByOwner(String uid) {
        Batches.deleteAll(firestore, firestore.collection(COLLECTION).whereEqualTo("owner_uid", uid));
    }

    private static Map<String, Object> details(CharacterDocument c) {
        Map<String, Object> data = new HashMap<>();
        data.put("house_id", c.houseId());
        data.put("name", c.name());
        data.put("memo", c.memo());
        data.put("cover_image_path", c.coverImagePath());
        data.put("cover_thumb_path", c.coverThumbPath());
        data.put("is_favorite", c.favorite());
        data.put("updated_at", toTimestamp(c.updatedAt()));
        return data;
    }

    private static CharacterDocument toCharacter(DocumentSnapshot s) {
        return new CharacterDocument(
                s.getId(),
                s.getString("owner_uid"),
                s.getString("house_id"),
                s.getString("name"),
                s.getString("memo"),
                s.getString("cover_image_path"),
                s.getString("cover_thumb_path"),
                Boolean.TRUE.equals(s.getBoolean("is_favorite")),
                number(s, "affinity"),
                number(s, "photo_count"),
                toInstant(s.getTimestamp("created_at")),
                toInstant(s.getTimestamp("updated_at")));
    }

    private static long number(DocumentSnapshot s, String field) {
        Long value = s.getLong(field);
        return value == null ? 0 : value;
    }
}
