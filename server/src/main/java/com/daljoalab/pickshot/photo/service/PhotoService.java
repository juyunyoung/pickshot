package com.daljoalab.pickshot.photo.service;

import com.daljoalab.pickshot.character.service.CharacterLookup;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.Ids;
import com.daljoalab.pickshot.global.storage.StorageGateway;
import com.daljoalab.pickshot.photo.dto.AddPhotoRequest;
import com.daljoalab.pickshot.photo.dto.PhotoPageResponse;
import com.daljoalab.pickshot.photo.dto.PhotoResponse;
import com.daljoalab.pickshot.photo.repository.PhotoCursor;
import com.daljoalab.pickshot.photo.repository.PhotoDocument;
import com.daljoalab.pickshot.photo.repository.PhotoRepository;
import com.daljoalab.pickshot.photo.repository.PhotoSource;
import com.daljoalab.pickshot.upload.service.ImagePaths;
import com.daljoalab.pickshot.upload.service.UploadService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 캐릭터 앨범 */
@Service
public class PhotoService {

    static final int MAX_PAGE = 60;

    private final PhotoRepository photos;
    private final CharacterLookup characters;
    private final UploadService uploads;
    private final StorageGateway storage;
    private final Clock clock;

    public PhotoService(PhotoRepository photos, CharacterLookup characters, UploadService uploads,
                        StorageGateway storage, Clock clock) {
        this.photos = photos;
        this.characters = characters;
        this.uploads = uploads;
        this.storage = storage;
        this.clock = clock;
    }

    public PhotoPageResponse list(String uid, String characterId, String cursor, int limit) {
        characters.requireOwned(uid, characterId);
        int size = Math.clamp(limit, 1, MAX_PAGE);
        List<PhotoDocument> found = photos.findByCharacter(uid, characterId, PhotoCursor.parse(cursor), size + 1);
        boolean more = found.size() > size;
        List<PhotoDocument> page = more ? found.subList(0, size) : found;
        return new PhotoPageResponse(toResponses(page), more ? PhotoCursor.of(page.getLast()).encode() : null);
    }

    public List<PhotoResponse> recent(String uid, int limit) {
        return toResponses(photos.findRecent(uid, Math.clamp(limit, 1, MAX_PAGE)));
    }

    public PhotoResponse get(String uid, String characterId, String photoId) {
        return toDetail(requireOwned(uid, characterId, photoId));
    }

    /** 사진 ID로 uploadId 를 그대로 써서, 앱이 같은 요청을 다시 보내도 사진·호감도가 두 번 쌓이지 않는다. */
    public PhotoResponse add(String uid, String characterId, AddPhotoRequest req) {
        characters.requireOwned(uid, characterId);
        UploadService.requireValidId(req.uploadId());
        PhotoDocument existing = photos.findById(req.uploadId()).orElse(null);
        if (existing != null) {
            return toDetail(requireOwned(uid, characterId, req.uploadId()));
        }
        ImagePaths paths = uploads.confirm(uid, req.uploadId(),
                "users/" + uid + "/characters/" + characterId + "/photos/" + req.uploadId());
        PhotoDocument photo = new PhotoDocument(req.uploadId(), uid, characterId, PhotoSource.UPLOAD,
                paths.image(), paths.thumb(), req.width(), req.height(),
                clock.instant().truncatedTo(ChronoUnit.MICROS)); // Firestore 정밀도
        if (!photos.addToAlbum(photo)) {
            uploads.deleteQuietly(paths.all());
            throw ApiException.notFound("캐릭터를 찾을 수 없어요.");
        }
        uploads.discard(uid, req.uploadId());
        return toDetail(photo);
    }

    public void delete(String uid, String characterId, String photoId) {
        PhotoDocument photo = requireOwned(uid, characterId, photoId);
        photos.removeFromAlbum(photo);
        uploads.deleteQuietly(new ImagePaths(photo.imagePath(), photo.thumbPath()).all());
    }

    /** 파일을 먼저 지운다. 문서가 남아 있으면 다시 시도할 수 있다. */
    public void deleteAllOfCharacter(String uid, String characterId) {
        storage.deletePrefix("users/" + uid + "/characters/" + characterId + "/photos/");
        photos.deleteAllOfCharacter(uid, characterId);
    }

    public void deleteAllByOwner(String uid) {
        photos.deleteAllByOwner(uid);
    }

    private PhotoDocument requireOwned(String uid, String characterId, String photoId) {
        return Optional.of(photoId)
                .filter(Ids::isValid)
                .flatMap(photos::findById)
                .filter(p -> uid.equals(p.ownerUid()) && characterId.equals(p.characterId()))
                .orElseThrow(() -> ApiException.notFound("사진을 찾을 수 없어요."));
    }

    private List<PhotoResponse> toResponses(List<PhotoDocument> list) {
        Map<String, String> urls = storage.signReads(list.stream().map(PhotoDocument::thumbPath).toList());
        return list.stream().map(p -> toResponse(p, urls)).toList();
    }

    private PhotoResponse toDetail(PhotoDocument p) {
        return toResponse(p, storage.signReads(List.of(p.thumbPath(), p.imagePath())));
    }

    private static PhotoResponse toResponse(PhotoDocument p, Map<String, String> urls) {
        return new PhotoResponse(p.id(), p.characterId(), p.source().key(), urls.get(p.thumbPath()),
                urls.get(p.imagePath()), p.width(), p.height(), p.createdAt());
    }
}
