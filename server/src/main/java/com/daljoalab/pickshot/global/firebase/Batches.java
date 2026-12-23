package com.daljoalab.pickshot.global.firebase;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QuerySnapshot;
import com.google.cloud.firestore.WriteBatch;

/** 여러 문서 한꺼번에 지우기 (Firestore 일괄 쓰기 한도에 맞춰 나눠서). */
public final class Batches {

    private static final int SIZE = 400;

    private Batches() {
    }

    public static void deleteAll(Firestore firestore, Query query) {
        while (true) {
            QuerySnapshot page = Futures.await(query.limit(SIZE).get());
            if (page.isEmpty()) {
                return;
            }
            WriteBatch batch = firestore.batch();
            for (DocumentSnapshot doc : page.getDocuments()) {
                batch.delete(doc.getReference());
            }
            Futures.await(batch.commit());
        }
    }
}
