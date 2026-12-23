package com.daljoalab.pickshot.global.firebase;

import com.google.cloud.Timestamp;

import java.time.Instant;

/** Firestore Timestamp ↔ Instant */
public final class Timestamps {

    private Timestamps() {
    }

    public static Timestamp toTimestamp(Instant i) {
        return i == null ? null : Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
    }

    public static Instant toInstant(Timestamp t) {
        return t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }
}
