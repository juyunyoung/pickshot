package com.daljoalab.pickshot.global.firebase;

import java.util.Map;

/** Firebase Authentication 관리 작업 (커스텀 토큰 발급, 계정 삭제). */
public interface AuthGateway {

    String createCustomToken(String uid, Map<String, Object> claims);

    void deleteUser(String uid);
}
