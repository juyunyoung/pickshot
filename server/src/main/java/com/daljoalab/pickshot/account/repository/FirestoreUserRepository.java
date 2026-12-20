package com.daljoalab.pickshot.account.repository;

import com.daljoalab.pickshot.global.firebase.Futures;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.SetOptions;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class FirestoreUserRepository implements UserRepository {

    private static final String COLLECTION = "users";

    private final Firestore firestore;

    public FirestoreUserRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public Optional<UserDocument> findById(String uid) {
        DocumentSnapshot snap = Futures.await(firestore.collection(COLLECTION).document(uid).get());
        if (!snap.exists()) {
            return Optional.empty();
        }
        return Optional.of(toUser(snap));
    }

    @Override
    public void save(UserDocument u) {
        Map<String, Object> data = new HashMap<>();
        data.put("email", u.email());
        data.put("email_verified", u.emailVerified());
        data.put("is_private_relay_email", u.privateRelayEmail());
        data.put("display_name", u.displayName());
        data.put("given_name", u.givenName());
        data.put("family_name", u.familyName());
        data.put("nickname", u.nickname());
        data.put("profile_image_path", u.profileImagePath());
        data.put("locale", u.locale());
        data.put("providers", u.providers());
        data.put("caption_theme", u.captionTheme());
        data.put("role", u.role());
        data.put("status", u.status());
        data.put("created_at", toTimestamp(u.createdAt()));
        data.put("updated_at", toTimestamp(u.updatedAt()));
        Futures.await(firestore.collection(COLLECTION).document(u.uid()).set(data, SetOptions.merge()));
    }

    @Override
    public void updateStatus(String uid, String status) {
        Futures.await(firestore.collection(COLLECTION).document(uid)
                .update("status", status, "updated_at", Timestamp.now()));
    }

    @Override
    public void delete(String uid) {
        Futures.await(firestore.collection(COLLECTION).document(uid).delete());
    }

    @SuppressWarnings("unchecked")
    private static UserDocument toUser(DocumentSnapshot s) {
        return new UserDocument(
                s.getId(),
                s.getString("email"),
                Boolean.TRUE.equals(s.getBoolean("email_verified")),
                Boolean.TRUE.equals(s.getBoolean("is_private_relay_email")),
                s.getString("display_name"),
                s.getString("given_name"),
                s.getString("family_name"),
                s.getString("nickname"),
                s.getString("profile_image_path"),
                s.getString("locale"),
                s.get("providers") instanceof List<?> l ? (List<String>) l : List.of(),
                s.getString("caption_theme"),
                s.getString("role"),
                s.getString("status"),
                toInstant(s.getTimestamp("created_at")),
                toInstant(s.getTimestamp("updated_at")));
    }

    private static Timestamp toTimestamp(Instant i) {
        return i == null ? null : Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
    }

    private static Instant toInstant(Timestamp t) {
        return t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }
}
