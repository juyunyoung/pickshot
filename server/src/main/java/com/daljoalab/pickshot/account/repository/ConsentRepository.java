package com.daljoalab.pickshot.account.repository;

import java.util.List;

/** consents/{uid}: 최신 상태 + items 하위 컬렉션에 이력. */
public interface ConsentRepository {

    record Consent(String type, String version, boolean granted) {
    }

    void append(String uid, List<Consent> consents);

    void deleteAll(String uid);
}
