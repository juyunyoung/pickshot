package com.daljoalab.pickshot.photo.repository;

import com.daljoalab.pickshot.global.firebase.Batches;
import com.daljoalab.pickshot.global.firebase.Futures;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldPath;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.daljoalab.pickshot.global.firebase.Timestamps.toInstant;
import static com.daljoalab.pickshot.global.firebase.Timestamps.toTimestamp;

@Repository
public class FirestorePhotoRepository implements PhotoRepository {

    private static final String COLLECTION = "photos";
    private static final String CHARACTERS = "characters";
    private static final String AFFINITY_EVENTS = "affinity_events";

    private final Firestore firestore;

    public FirestorePhotoRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public Optional<PhotoDocument> findById(String id) {
        DocumentSnapshot snap = Futures.await(firestore.collection(COLLECTION).document(id).get());
        return snap.exists() ? Optional.of(toPhoto(snap)) : Optional.empty();
    }

    @Override
    public List<PhotoDocument> findByCharacter(String uid, String characterId, PhotoCursor after, int limit) {
        Query query = firestore.collection(COLLECTION)
                .whereEqualTo("owner_uid", uid)
                .whereEqualTo("character_id", characterId)
                .orderBy("created_at", Query.Direction.DESCENDING)
                .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING);
        if (after != null) {
            query = query.startAfter(toTimestamp(after.createdAt()), after.photoId());
        }
        return read(query.limit(limit));
    }

    @Override
    public List<PhotoDocument> findRecent(String uid, int limit) {
        return read(firestore.collection(COLLECTION)
                .whereEqualTo("owner_uid", uid)
                .orderBy("created_at", Query.Direction.DESCENDING)
                .limit(limit));
    }

    @Override
    public boolean addToAlbum(PhotoDocument p) {
        DocumentReference photoRef = firestore.collection(COLLECTION).document(p.id());
        DocumentReference characterRef = firestore.collection(CHARACTERS).document(p.characterId());
        DocumentReference eventRef = firestore.collection(AFFINITY_EVENTS).document(p.id() + "_" + p.source().key());
        return Futures.await(firestore.runTransaction(tx -> {
            DocumentSnapshot character = tx.get(characterRef).get();
            if (!character.exists() || !p.ownerUid().equals(character.getString("owner_uid"))) {
                return false;
            }
            if (tx.get(photoRef).get().exists()) {
                return true;
            }
            boolean scored = tx.get(eventRef).get().exists();

            Map<String, Object> photo = new HashMap<>();
            photo.put("owner_uid", p.ownerUid());
            photo.put("character_id", p.characterId());
            photo.put("source", p.source().key());
            photo.put("image_path", p.imagePath());
            photo.put("thumb_path", p.thumbPath());
            photo.put("width", p.width());
            photo.put("height", p.height());
            photo.put("created_at", toTimestamp(p.createdAt()));
            photo.put("updated_at", toTimestamp(p.createdAt()));
            tx.create(photoRef, photo);
            tx.update(characterRef, "photo_count", FieldValue.increment(1));
            if (!scored) {
                tx.create(eventRef, Map.of(
                        "owner_uid", p.ownerUid(),
                        "character_id", p.characterId(),
                        "type", p.source().key(),
                        "points", p.source().points(),
                        "created_at", toTimestamp(p.createdAt())));
                tx.update(characterRef, "affinity", FieldValue.increment(p.source().points()));
            }
            return true;
        }));
    }

    @Override
    public void removeFromAlbum(PhotoDocument p) {
        DocumentReference photoRef = firestore.collection(COLLECTION).document(p.id());
        DocumentReference characterRef = firestore.collection(CHARACTERS).document(p.characterId());
        Futures.await(firestore.runTransaction(tx -> {
            boolean photoExists = tx.get(photoRef).get().exists();
            boolean characterExists = tx.get(characterRef).get().exists();
            if (photoExists) {
                tx.delete(photoRef);
                if (characterExists) {
                    tx.update(characterRef, "photo_count", FieldValue.increment(-1));
                }
            }
            return null;
        }));
    }

    @Override
    public void deleteAllOfCharacter(String uid, String characterId) {
        for (String collection : List.of(COLLECTION, AFFINITY_EVENTS)) {
            Batches.deleteAll(firestore, firestore.collection(collection)
                    .whereEqualTo("owner_uid", uid).whereEqualTo("character_id", characterId));
        }
    }

    @Override
    public void deleteAllByOwner(String uid) {
        for (String collection : List.of(COLLECTION, AFFINITY_EVENTS)) {
            Batches.deleteAll(firestore, firestore.collection(collection).whereEqualTo("owner_uid", uid));
        }
    }

    private static List<PhotoDocument> read(Query query) {
        return Futures.await(query.get()).getDocuments().stream().map(FirestorePhotoRepository::toPhoto).toList();
    }

    private static PhotoDocument toPhoto(DocumentSnapshot s) {
        return new PhotoDocument(
                s.getId(),
                s.getString("owner_uid"),
                s.getString("character_id"),
                PhotoSource.of(s.getString("source")),
                s.getString("image_path"),
                s.getString("thumb_path"),
                number(s, "width"),
                number(s, "height"),
                toInstant(s.getTimestamp("created_at")));
    }

    private static int number(DocumentSnapshot s, String field) {
        Long value = s.getLong(field);
        return value == null ? 0 : value.intValue();
    }
}
