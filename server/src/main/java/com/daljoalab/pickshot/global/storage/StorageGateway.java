package com.daljoalab.pickshot.global.storage;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/** 사용자 버킷(비공개) 작업. 앱은 여기서 만든 서명 URL로만 파일을 올리고 받는다. */
public interface StorageGateway {

    /** 업로드(PUT)용 서명 URL. headers 는 앱이 PUT 할 때 그대로 붙여야 한다. */
    SignedUpload signUpload(String path, String contentType, long maxBytes);

    /** 조회용 서명 URL. null 경로는 결과에서 뺀다. */
    Map<String, String> signReads(Collection<String> paths);

    Optional<StoredFile> find(String path);

    void copy(String from, String to);

    void delete(Collection<String> paths);

    void deletePrefix(String prefix);

    record SignedUpload(String url, Map<String, String> headers) {
    }

    record StoredFile(String contentType, long size) {
    }
}
