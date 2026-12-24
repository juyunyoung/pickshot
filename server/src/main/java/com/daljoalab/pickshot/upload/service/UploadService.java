package com.daljoalab.pickshot.upload.service;

import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.Ids;
import com.daljoalab.pickshot.global.storage.StorageGateway;
import com.daljoalab.pickshot.global.storage.StorageGateway.SignedUpload;
import com.daljoalab.pickshot.global.storage.StorageGateway.StoredFile;
import com.daljoalab.pickshot.upload.dto.UploadRequest;
import com.daljoalab.pickshot.upload.dto.UploadResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 파일은 임시 경로 tmp/{uid}/{uploadId} 에 먼저 올라오고, 저장 API가 부를 때 정식 경로로 옮긴다.
 * 경로에 uid가 들어가므로 다른 사람이 올린 파일은 확정할 수 없다. 남은 임시 파일은 버킷 수명 주기 규칙이 하루 뒤 지운다.
 */
@Service
public class UploadService {

    private static final Logger log = LoggerFactory.getLogger(UploadService.class);

    static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024;
    static final long MAX_THUMB_BYTES = 2L * 1024 * 1024;
    private static final Map<String, String> EXTENSIONS =
            Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");

    private final StorageGateway storage;

    public UploadService(StorageGateway storage) {
        this.storage = storage;
    }

    public UploadResponse create(String uid, UploadRequest req) {
        String uploadId = Ids.newId();
        SignedUpload image = storage.signUpload(tmpImage(uid, uploadId), req.contentType(), MAX_IMAGE_BYTES);
        SignedUpload thumb = storage.signUpload(tmpThumb(uid, uploadId), req.contentType(), MAX_THUMB_BYTES);
        return new UploadResponse(uploadId,
                new UploadResponse.Target(image.url(), image.headers()),
                new UploadResponse.Target(thumb.url(), thumb.headers()));
    }

    /**
     * 임시 파일을 정식 경로로 복사한다. 문서 저장까지 끝나면 {@link #discard} 로 임시 파일을 지운다.
     *
     * @param basePath 확장자를 뺀 정식 경로
     */
    public ImagePaths confirm(String uid, String uploadId, String basePath) {
        requireValidId(uploadId);
        String extension = check(tmpImage(uid, uploadId), MAX_IMAGE_BYTES);
        String thumbExtension = check(tmpThumb(uid, uploadId), MAX_THUMB_BYTES);
        ImagePaths paths = new ImagePaths(basePath + "." + extension, basePath + "_thumb." + thumbExtension);
        storage.copy(tmpImage(uid, uploadId), paths.image());
        storage.copy(tmpThumb(uid, uploadId), paths.thumb());
        return paths;
    }

    public void discard(String uid, String uploadId) {
        deleteQuietly(List.of(tmpImage(uid, uploadId), tmpThumb(uid, uploadId)));
    }

    /** 이미 끝난 저장·삭제를 파일 정리 실패 때문에 오류로 만들지 않는다. */
    public void deleteQuietly(List<String> paths) {
        try {
            storage.delete(paths);
        } catch (ApiException e) {
            log.warn("파일 정리에 실패했어요 ({}개)", paths.size());
        }
    }

    public static void requireValidId(String uploadId) {
        if (!Ids.isValid(uploadId)) {
            throw invalid();
        }
    }

    private String check(String path, long maxBytes) {
        StoredFile file = storage.find(path).orElseThrow(UploadService::invalid);
        String extension = file.contentType() == null ? null : EXTENSIONS.get(file.contentType());
        if (extension == null || file.size() <= 0 || file.size() > maxBytes) {
            throw invalid();
        }
        return extension;
    }

    private static ApiException invalid() {
        return ApiException.badRequest("invalid_upload", "사진이 제대로 올라오지 않았어요. 다시 골라 주세요.");
    }

    private static String tmpImage(String uid, String uploadId) {
        return "tmp/" + uid + "/" + uploadId;
    }

    private static String tmpThumb(String uid, String uploadId) {
        return tmpImage(uid, uploadId) + "_thumb";
    }
}
