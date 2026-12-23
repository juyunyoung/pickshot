package com.daljoalab.pickshot.global.storage;

import com.daljoalab.pickshot.global.exception.ApiException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * local 프로필 전용 저장소. Storage 에뮬레이터가 서명 URL 업로드를 지원하지 않아 서버 메모리에 둔다.
 * 서버를 끄면 사진은 사라진다.
 */
@Profile("local")
@RestController
public class LocalStorageGateway implements StorageGateway {

    private final Map<String, LocalFile> files = new ConcurrentHashMap<>();

    private record LocalFile(String contentType, byte[] bytes) {
    }

    @PutMapping("/local-storage")
    void put(@RequestParam("path") String path, @RequestHeader("Content-Type") String contentType,
             @RequestBody byte[] bytes) {
        files.put(path, new LocalFile(contentType, bytes));
    }

    @GetMapping("/local-storage")
    ResponseEntity<byte[]> get(@RequestParam("path") String path) {
        LocalFile file = files.get(path);
        if (file == null) {
            throw ApiException.notFound("파일이 없어요.");
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).body(file.bytes());
    }

    @Override
    public SignedUpload signUpload(String path, String contentType, long maxBytes) {
        return new SignedUpload(url(path), Map.of("Content-Type", contentType));
    }

    @Override
    public Map<String, String> signReads(Collection<String> paths) {
        Map<String, String> urls = new HashMap<>();
        paths.stream().filter(Objects::nonNull).forEach(p -> urls.put(p, url(p)));
        return urls;
    }

    @Override
    public Optional<StoredFile> find(String path) {
        return Optional.ofNullable(files.get(path)).map(f -> new StoredFile(f.contentType(), f.bytes().length));
    }

    @Override
    public void copy(String from, String to) {
        files.put(to, files.get(from));
    }

    @Override
    public void delete(Collection<String> paths) {
        paths.stream().filter(Objects::nonNull).forEach(files::remove);
    }

    @Override
    public void deletePrefix(String prefix) {
        files.keySet().removeIf(k -> k.startsWith(prefix));
    }

    private static String url(String path) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path("/local-storage")
                .queryParam("path", "{path}").encode().buildAndExpand(path).toUriString();
    }
}
