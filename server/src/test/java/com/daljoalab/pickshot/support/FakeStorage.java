package com.daljoalab.pickshot.support;

import com.daljoalab.pickshot.global.storage.StorageGateway;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** 메모리에 파일 목록만 들고 있는 가짜 저장소 */
public class FakeStorage implements StorageGateway {

    public final Map<String, StoredFile> files = new HashMap<>();

    /** 앱이 서명 URL로 사진과 섬네일을 올린 상태를 만든다. */
    public String uploaded(String uid, String uploadId) {
        files.put("tmp/" + uid + "/" + uploadId, new StoredFile("image/jpeg", 1000));
        files.put("tmp/" + uid + "/" + uploadId + "_thumb", new StoredFile("image/jpeg", 100));
        return uploadId;
    }

    @Override
    public SignedUpload signUpload(String path, String contentType, long maxBytes) {
        return new SignedUpload("https://put/" + path, Map.of("Content-Type", contentType));
    }

    @Override
    public Map<String, String> signReads(Collection<String> paths) {
        Map<String, String> urls = new HashMap<>();
        paths.stream().filter(Objects::nonNull).forEach(p -> urls.put(p, "https://get/" + p));
        return urls;
    }

    @Override
    public Optional<StoredFile> find(String path) {
        return Optional.ofNullable(files.get(path));
    }

    @Override
    public void copy(String from, String to) {
        files.put(to, Objects.requireNonNull(files.get(from)));
    }

    @Override
    public void delete(Collection<String> paths) {
        paths.stream().filter(Objects::nonNull).forEach(files::remove);
    }

    @Override
    public void deletePrefix(String prefix) {
        files.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
