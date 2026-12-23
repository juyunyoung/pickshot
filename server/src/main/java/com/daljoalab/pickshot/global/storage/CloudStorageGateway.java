package com.daljoalab.pickshot.global.storage;

import com.daljoalab.pickshot.global.config.PickshotProperties;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.google.auth.ServiceAccountSigner;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.HttpMethod;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.Storage.SignUrlOption;
import com.google.cloud.storage.StorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
@Profile("!local")
public class CloudStorageGateway implements StorageGateway {

    private static final Logger log = LoggerFactory.getLogger(CloudStorageGateway.class);

    static final Duration UPLOAD_TTL = Duration.ofMinutes(15);
    /** 조회 URL은 30분짜리를 15분 동안 다시 쓴다 → 앱이 받은 URL은 늘 15분 이상 남아 있다. */
    static final Duration READ_TTL = Duration.ofMinutes(30);
    static final Duration READ_REUSE = Duration.ofMinutes(15);
    private static final int MAX_CACHED = 10_000;

    private final Storage storage;
    private final ServiceAccountSigner signer;
    private final String bucket;
    private final Clock clock;
    private final Map<String, CachedUrl> readUrls = new ConcurrentHashMap<>();

    private record CachedUrl(String url, Instant reuseUntil) {
    }

    public CloudStorageGateway(Storage storage, ObjectProvider<ServiceAccountSigner> signer,
                               PickshotProperties props, Clock clock) {
        this.storage = storage;
        this.signer = signer.getIfAvailable();
        this.bucket = props.userBucket();
        this.clock = clock;
    }

    @Override
    public SignedUpload signUpload(String path, String contentType, long maxBytes) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", contentType);
        headers.put("x-goog-content-length-range", "0," + maxBytes);
        BlobInfo info = BlobInfo.newBuilder(bucket, path).setContentType(contentType).build();
        URL url = sign(info, UPLOAD_TTL,
                SignUrlOption.httpMethod(HttpMethod.PUT),
                SignUrlOption.withExtHeaders(headers));
        return new SignedUpload(url.toString(), headers);
    }

    /** Cloud Run에서는 서명 한 번이 IAM 호출 한 번이라, 새로 필요한 것만 동시에 서명한다. */
    @Override
    public Map<String, String> signReads(Collection<String> paths) {
        Instant now = clock.instant();
        Map<String, String> result = new HashMap<>();
        List<String> missing = new ArrayList<>();
        paths.stream().filter(Objects::nonNull).distinct().forEach(p -> {
            CachedUrl cached = readUrls.get(p);
            if (cached != null && now.isBefore(cached.reuseUntil())) {
                result.put(p, cached.url());
            } else {
                missing.add(p);
            }
        });
        if (missing.isEmpty()) {
            return result;
        }
        if (readUrls.size() + missing.size() > MAX_CACHED) {
            readUrls.clear();
        }
        Map<String, Future<String>> signing = new LinkedHashMap<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (String p : missing) {
                signing.put(p, executor.submit(() ->
                        sign(BlobInfo.newBuilder(bucket, p).build(), READ_TTL).toString()));
            }
        }
        signing.forEach((p, future) -> {
            String url = join(future);
            readUrls.put(p, new CachedUrl(url, now.plus(READ_REUSE)));
            result.put(p, url);
        });
        return result;
    }

    @Override
    public Optional<StoredFile> find(String path) {
        return call(() -> {
            Blob blob = storage.get(BlobId.of(bucket, path));
            return blob == null ? Optional.empty()
                    : Optional.of(new StoredFile(blob.getContentType(), blob.getSize()));
        });
    }

    @Override
    public void copy(String from, String to) {
        call(() -> storage.copy(Storage.CopyRequest.of(bucket, from, BlobId.of(bucket, to))).getResult());
    }

    @Override
    public void delete(Collection<String> paths) {
        List<BlobId> ids = paths.stream().filter(Objects::nonNull).map(p -> BlobId.of(bucket, p)).toList();
        if (ids.isEmpty()) {
            return;
        }
        paths.stream().filter(Objects::nonNull).forEach(readUrls::remove);
        call(() -> storage.delete(ids));
    }

    @Override
    public void deletePrefix(String prefix) {
        try {
            for (Blob blob : storage.list(bucket, Storage.BlobListOption.prefix(prefix)).iterateAll()) {
                readUrls.remove(blob.getName());
                blob.delete();
            }
        } catch (StorageException e) {
            if (e.getCode() == 404) {
                return; // 버킷이 아직 없으면 지울 파일도 없다
            }
            throw unavailable(e);
        }
    }

    private URL sign(BlobInfo info, Duration ttl, SignUrlOption... extra) {
        List<SignUrlOption> options = new ArrayList<>(List.of(extra));
        options.add(SignUrlOption.withV4Signature());
        if (signer != null) {
            options.add(SignUrlOption.signWith(signer));
        }
        try {
            return storage.signUrl(info, ttl.toSeconds(), TimeUnit.SECONDS, options.toArray(SignUrlOption[]::new));
        } catch (RuntimeException e) {
            log.error("서명 URL을 만들지 못했어요. 내 컴퓨터에서 실행 중이면 STORAGE_SIGNER 설정을 확인하세요 "
                    + "(document/ENV-SETUP.md 4-1).", e);
            throw unavailable();
        }
    }

    private static String join(Future<String> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (ExecutionException e) {
            throw e.getCause() instanceof ApiException api ? api : unavailable();
        }
    }

    private static <T> T call(Supplier<T> work) {
        try {
            return work.get();
        } catch (StorageException e) {
            throw unavailable(e);
        }
    }

    private static ApiException unavailable(StorageException e) {
        log.error("Cloud Storage 오류: {}", e.getCode(), e);
        return unavailable();
    }

    private static ApiException unavailable() {
        return ApiException.unavailable("사진 저장소에 잠시 연결할 수 없어요. 잠시 후 다시 시도해 주세요.");
    }
}
