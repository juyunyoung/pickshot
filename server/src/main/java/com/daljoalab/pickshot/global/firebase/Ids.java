package com.daljoalab.pickshot.global.firebase;

import java.util.UUID;
import java.util.regex.Pattern;

/** 문서 ID는 서버가 만든 무작위 값만 쓴다. */
public final class Ids {

    private static final Pattern FORMAT = Pattern.compile("^[0-9a-f]{32}$");

    private Ids() {
    }

    public static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** 앱이 보낸 ID를 문서·파일 경로에 쓰기 전에 확인한다. */
    public static boolean isValid(String id) {
        return id != null && FORMAT.matcher(id).matches();
    }
}
