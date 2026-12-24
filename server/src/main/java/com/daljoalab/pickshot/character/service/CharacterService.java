package com.daljoalab.pickshot.character.service;

import com.daljoalab.pickshot.character.dto.CharacterResponse;
import com.daljoalab.pickshot.character.dto.CreateCharacterRequest;
import com.daljoalab.pickshot.character.dto.UpdateCharacterRequest;
import com.daljoalab.pickshot.character.repository.CharacterDocument;
import com.daljoalab.pickshot.character.repository.CharacterRepository;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.Ids;
import com.daljoalab.pickshot.global.storage.StorageGateway;
import com.daljoalab.pickshot.house.service.HouseLookup;
import com.daljoalab.pickshot.photo.service.PhotoService;
import com.daljoalab.pickshot.upload.service.ImagePaths;
import com.daljoalab.pickshot.upload.service.UploadService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 친구(캐릭터)와 호감도 순위 */
@Service
public class CharacterService {

    static final int MAX_CHARACTERS = 300;

    /** 호감도 높은 순, 같으면 먼저 만난 친구부터 */
    private static final Comparator<CharacterDocument> BY_AFFINITY =
            Comparator.comparingLong(CharacterDocument::affinity).reversed()
                    .thenComparing(CharacterDocument::createdAt);

    private final CharacterRepository characters;
    private final CharacterLookup lookup;
    private final HouseLookup houses;
    private final PhotoService photos;
    private final UploadService uploads;
    private final StorageGateway storage;
    private final Clock clock;

    public CharacterService(CharacterRepository characters, CharacterLookup lookup, HouseLookup houses,
                            PhotoService photos, UploadService uploads, StorageGateway storage, Clock clock) {
        this.characters = characters;
        this.lookup = lookup;
        this.houses = houses;
        this.photos = photos;
        this.uploads = uploads;
        this.storage = storage;
        this.clock = clock;
    }

    /**
     * 내 친구를 호감도 순위대로. 개수 한도가 있어 한 번에 모두 준다.
     *
     * @param houseId 있으면 그 집 친구만 (순위는 전체 기준 그대로)
     */
    public List<CharacterResponse> list(String uid, String houseId) {
        List<CharacterDocument> all = characters.findAllByOwner(uid);
        List<CharacterDocument> shown = all.stream()
                .filter(c -> houseId == null || houseId.equals(c.houseId()))
                .sorted(BY_AFFINITY)
                .toList();
        Map<String, String> urls = storage.signReads(shown.stream().map(CharacterDocument::coverThumbPath).toList());
        return shown.stream().map(c -> toResponse(c, urls.get(c.coverThumbPath()), rankOf(c, all))).toList();
    }

    public CharacterResponse get(String uid, String characterId) {
        return toResponse(uid, lookup.requireOwned(uid, characterId));
    }

    public CharacterResponse create(String uid, CreateCharacterRequest req) {
        houses.requireOwned(uid, req.houseId());
        if (characters.findAllByOwner(uid).size() >= MAX_CHARACTERS) {
            throw ApiException.badRequest("character_limit", "친구는 " + MAX_CHARACTERS + "명까지 사귈 수 있어요.");
        }
        Instant now = clock.instant();
        String id = Ids.newId();
        ImagePaths cover = confirmCover(uid, id, req.coverUploadId());
        CharacterDocument character = new CharacterDocument(id, uid, req.houseId(), req.name().trim(), trim(req.memo()),
                cover == null ? null : cover.image(), cover == null ? null : cover.thumb(),
                Boolean.TRUE.equals(req.favorite()), 0, 0, now, now);
        characters.create(character);
        discard(uid, req.coverUploadId());
        return toResponse(uid, character);
    }

    public CharacterResponse update(String uid, String characterId, UpdateCharacterRequest req) {
        CharacterDocument before = lookup.requireOwned(uid, characterId);
        if (req.houseId() != null) {
            houses.requireOwned(uid, req.houseId());
        }
        ImagePaths cover = confirmCover(uid, characterId, req.coverUploadId());
        CharacterDocument after = new CharacterDocument(characterId, uid,
                req.houseId() == null ? before.houseId() : req.houseId(),
                req.name() == null ? before.name() : req.name().trim(),
                req.memo() == null ? before.memo() : trim(req.memo()),
                cover == null ? before.coverImagePath() : cover.image(),
                cover == null ? before.coverThumbPath() : cover.thumb(),
                req.favorite() == null ? before.favorite() : req.favorite(),
                before.affinity(), before.photoCount(), before.createdAt(), clock.instant());
        characters.updateDetails(after);
        if (cover != null) {
            discard(uid, req.coverUploadId());
            if (!cover.image().equals(before.coverImagePath())) {
                uploads.deleteQuietly(Arrays.asList(before.coverImagePath(), before.coverThumbPath()));
            }
        }
        return toResponse(uid, after);
    }

    public void delete(String uid, String characterId) {
        delete(lookup.requireOwned(uid, characterId));
    }

    public void deleteAllInHouse(String uid, String houseId) {
        characters.findAllByOwner(uid).stream().filter(c -> houseId.equals(c.houseId())).forEach(this::delete);
    }

    /** 탈퇴용. 파일은 부르는 쪽이 사용자 폴더째 지운다. */
    public void deleteAllByOwner(String uid) {
        photos.deleteAllByOwner(uid);
        characters.deleteAllByOwner(uid);
    }

    public Map<String, Integer> countByHouse(String uid) {
        Map<String, Integer> counts = new HashMap<>();
        characters.findAllByOwner(uid).forEach(c -> counts.merge(c.houseId(), 1, Integer::sum));
        return counts;
    }

    /** 앨범을 먼저 지우고 캐릭터 문서를 마지막에 지워, 중간에 실패해도 다시 지울 수 있다. */
    private void delete(CharacterDocument c) {
        photos.deleteAllOfCharacter(c.ownerUid(), c.id());
        characters.delete(c.id());
        uploads.deleteQuietly(Arrays.asList(c.coverImagePath(), c.coverThumbPath()));
    }

    private ImagePaths confirmCover(String uid, String characterId, String uploadId) {
        if (uploadId == null) {
            return null;
        }
        return uploads.confirm(uid, uploadId, "users/" + uid + "/characters/" + characterId + "/cover-" + uploadId);
    }

    private void discard(String uid, String uploadId) {
        if (uploadId != null) {
            uploads.discard(uid, uploadId);
        }
    }

    private CharacterResponse toResponse(String uid, CharacterDocument c) {
        String url = storage.signReads(Arrays.asList(c.coverImagePath())).get(c.coverImagePath());
        return toResponse(c, url, rankOf(c, characters.findAllByOwner(uid)));
    }

    private static int rankOf(CharacterDocument c, List<CharacterDocument> all) {
        return 1 + (int) all.stream().filter(o -> o.affinity() > c.affinity()).count();
    }

    private static CharacterResponse toResponse(CharacterDocument c, String coverUrl, int rank) {
        return new CharacterResponse(c.id(), c.houseId(), c.name(), c.memo(), coverUrl, c.favorite(),
                c.affinity(), c.photoCount(), rank, c.createdAt());
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
