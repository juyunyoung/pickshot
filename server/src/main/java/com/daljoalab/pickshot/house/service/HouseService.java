package com.daljoalab.pickshot.house.service;

import com.daljoalab.pickshot.character.service.CharacterService;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.Ids;
import com.daljoalab.pickshot.global.storage.StorageGateway;
import com.daljoalab.pickshot.house.dto.CreateHouseRequest;
import com.daljoalab.pickshot.house.dto.HouseResponse;
import com.daljoalab.pickshot.house.dto.UpdateHouseRequest;
import com.daljoalab.pickshot.house.repository.HouseDocument;
import com.daljoalab.pickshot.house.repository.HouseRepository;
import com.daljoalab.pickshot.upload.service.ImagePaths;
import com.daljoalab.pickshot.upload.service.UploadService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 친구 집(최애 작품) */
@Service
public class HouseService {

    static final int MAX_HOUSES = 100;

    private final HouseRepository houses;
    private final HouseLookup lookup;
    private final CharacterService characters;
    private final UploadService uploads;
    private final StorageGateway storage;
    private final Clock clock;

    public HouseService(HouseRepository houses, HouseLookup lookup, CharacterService characters,
                        UploadService uploads, StorageGateway storage, Clock clock) {
        this.houses = houses;
        this.lookup = lookup;
        this.characters = characters;
        this.uploads = uploads;
        this.storage = storage;
        this.clock = clock;
    }

    /** 최근에 만든 집부터. 개수 한도가 있어 한 번에 모두 준다. */
    public List<HouseResponse> list(String uid) {
        List<HouseDocument> all = houses.findAllByOwner(uid);
        Map<String, Integer> counts = characters.countByHouse(uid);
        Map<String, String> urls = storage.signReads(all.stream().map(HouseDocument::coverImagePath).toList());
        return all.stream()
                .sorted(Comparator.comparing(HouseDocument::createdAt).reversed())
                .map(h -> toResponse(h, urls, counts.getOrDefault(h.id(), 0)))
                .toList();
    }

    public HouseResponse get(String uid, String houseId) {
        return toResponse(uid, lookup.requireOwned(uid, houseId));
    }

    public HouseResponse create(String uid, CreateHouseRequest req) {
        if (houses.findAllByOwner(uid).size() >= MAX_HOUSES) {
            throw ApiException.badRequest("house_limit", "작품은 " + MAX_HOUSES + "개까지 모을 수 있어요.");
        }
        Instant now = clock.instant();
        String id = Ids.newId();
        ImagePaths cover = confirmCover(uid, id, req.coverUploadId());
        HouseDocument house = new HouseDocument(id, uid, req.title().trim(), trim(req.memo()),
                cover == null ? null : cover.image(), cover == null ? null : cover.thumb(), now, now);
        houses.save(house);
        discard(uid, req.coverUploadId());
        return toResponse(uid, house);
    }

    public HouseResponse update(String uid, String houseId, UpdateHouseRequest req) {
        HouseDocument before = lookup.requireOwned(uid, houseId);
        ImagePaths cover = confirmCover(uid, houseId, req.coverUploadId());
        HouseDocument after = new HouseDocument(houseId, uid,
                req.title() == null ? before.title() : req.title().trim(),
                req.memo() == null ? before.memo() : trim(req.memo()),
                cover == null ? before.coverImagePath() : cover.image(),
                cover == null ? before.coverThumbPath() : cover.thumb(),
                before.createdAt(), clock.instant());
        houses.save(after);
        if (cover != null) {
            discard(uid, req.coverUploadId());
            if (!cover.image().equals(before.coverImagePath())) {
                uploads.deleteQuietly(Arrays.asList(before.coverImagePath(), before.coverThumbPath()));
            }
        }
        return toResponse(uid, after);
    }

    /** 집을 지우면 그 안의 친구와 앨범도 함께 지운다. 집 문서는 마지막에 지워 중간에 실패해도 다시 지울 수 있다. */
    public void delete(String uid, String houseId) {
        HouseDocument house = lookup.requireOwned(uid, houseId);
        characters.deleteAllInHouse(uid, houseId);
        houses.delete(houseId);
        uploads.deleteQuietly(Arrays.asList(house.coverImagePath(), house.coverThumbPath()));
    }

    /** 탈퇴: 집·친구·앨범 문서와 파일을 모두 지운다. */
    public void deleteAllByOwner(String uid) {
        characters.deleteAllByOwner(uid);
        houses.deleteAllByOwner(uid);
        storage.deletePrefix("users/" + uid + "/");
        storage.deletePrefix("tmp/" + uid + "/");
    }

    private ImagePaths confirmCover(String uid, String houseId, String uploadId) {
        if (uploadId == null) {
            return null;
        }
        return uploads.confirm(uid, uploadId, "users/" + uid + "/houses/" + houseId + "/cover-" + uploadId);
    }

    private void discard(String uid, String uploadId) {
        if (uploadId != null) {
            uploads.discard(uid, uploadId);
        }
    }

    private HouseResponse toResponse(String uid, HouseDocument h) {
        Map<String, String> urls = storage.signReads(Arrays.asList(h.coverImagePath()));
        return toResponse(h, urls, characters.countByHouse(uid).getOrDefault(h.id(), 0));
    }

    private static HouseResponse toResponse(HouseDocument h, Map<String, String> urls, int count) {
        return new HouseResponse(h.id(), h.title(), h.memo(), urls.get(h.coverImagePath()), count, h.createdAt());
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
