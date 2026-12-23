package com.daljoalab.pickshot.collection;

import com.daljoalab.pickshot.character.dto.CharacterResponse;
import com.daljoalab.pickshot.character.dto.CreateCharacterRequest;
import com.daljoalab.pickshot.character.dto.UpdateCharacterRequest;
import com.daljoalab.pickshot.character.repository.FirestoreCharacterRepository;
import com.daljoalab.pickshot.character.service.CharacterLookup;
import com.daljoalab.pickshot.character.service.CharacterService;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.Ids;
import com.daljoalab.pickshot.house.dto.CreateHouseRequest;
import com.daljoalab.pickshot.house.dto.HouseResponse;
import com.daljoalab.pickshot.house.dto.UpdateHouseRequest;
import com.daljoalab.pickshot.house.repository.FirestoreHouseRepository;
import com.daljoalab.pickshot.house.service.HouseLookup;
import com.daljoalab.pickshot.house.service.HouseService;
import com.daljoalab.pickshot.photo.dto.AddPhotoRequest;
import com.daljoalab.pickshot.photo.dto.PhotoPageResponse;
import com.daljoalab.pickshot.photo.dto.PhotoResponse;
import com.daljoalab.pickshot.photo.repository.FirestorePhotoRepository;
import com.daljoalab.pickshot.photo.service.PhotoService;
import com.daljoalab.pickshot.support.FakeStorage;
import com.daljoalab.pickshot.upload.service.UploadService;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 집 → 친구 → 앨범 → 호감도 흐름을 실제 Firestore 에뮬레이터로 확인한다 (트랜잭션·쿼리 포함).
 * 에뮬레이터 주소가 없으면 건너뛴다. 실행 방법은 server/README.md
 */
@EnabledIfEnvironmentVariable(named = "FIRESTORE_EMULATOR_HOST", matches = ".+")
class CollectionFlowTest {

    static Firestore firestore;

    final FakeStorage storage = new FakeStorage();
    String uid;
    HouseService houses;
    CharacterService characters;
    PhotoService photos;

    @BeforeAll
    static void connect() {
        firestore = FirestoreOptions.newBuilder().setProjectId("demo-pickshot")
                .setEmulatorHost(System.getenv("FIRESTORE_EMULATOR_HOST")).build().getService();
    }

    @AfterAll
    static void close() throws Exception {
        firestore.close();
    }

    @BeforeEach
    void setUp() {
        uid = "user-" + Ids.newId();
        Clock clock = Clock.systemUTC();
        UploadService uploads = new UploadService(storage);
        var houseRepo = new FirestoreHouseRepository(firestore);
        var characterRepo = new FirestoreCharacterRepository(firestore);
        HouseLookup houseLookup = new HouseLookup(houseRepo);
        CharacterLookup characterLookup = new CharacterLookup(characterRepo);
        photos = new PhotoService(new FirestorePhotoRepository(firestore), characterLookup, uploads, storage, clock);
        characters = new CharacterService(characterRepo, characterLookup, houseLookup, photos, uploads, storage, clock);
        houses = new HouseService(houseRepo, houseLookup, characters, uploads, storage, clock);
    }

    HouseResponse house(String title) {
        return houses.create(uid, new CreateHouseRequest(title, null, null));
    }

    CharacterResponse friend(HouseResponse house, String name) {
        return characters.create(uid, new CreateCharacterRequest(house.id(), name, null, false, null));
    }

    PhotoResponse photo(CharacterResponse c) {
        return photos.add(uid, c.id(), new AddPhotoRequest(storage.uploaded(uid, Ids.newId()), 800, 600));
    }

    @Test
    void 집을_만들고_고치면_대표_이미지가_정식_경로로_옮겨지고_예전_것은_지워진다() {
        String first = storage.uploaded(uid, Ids.newId());
        HouseResponse made = houses.create(uid, new CreateHouseRequest(" 작품 ", " 메모 ", first));
        assertThat(made.title()).isEqualTo("작품");
        assertThat(made.coverUrl()).contains("users/" + uid + "/houses/" + made.id() + "/cover-" + first + ".jpg");
        assertThat(storage.files.keySet()).noneMatch(k -> k.startsWith("tmp/"));

        String second = storage.uploaded(uid, Ids.newId());
        HouseResponse changed = houses.update(uid, made.id(), new UpdateHouseRequest(null, "", second));
        assertThat(changed.title()).isEqualTo("작품");
        assertThat(changed.memo()).isNull();
        assertThat(storage.files.keySet()).allMatch(k -> k.contains(second)).hasSize(2);
        assertThat(houses.list(uid)).containsExactly(changed);
    }

    @Test
    void 사진을_넣으면_호감도와_순위가_오르고_같은_요청은_한_번만_센다() {
        HouseResponse h = house("작품");
        CharacterResponse a = friend(h, "가");
        CharacterResponse b = friend(h, "나");
        String upload = storage.uploaded(uid, Ids.newId());
        AddPhotoRequest req = new AddPhotoRequest(upload, 800, 600);

        PhotoResponse saved = photos.add(uid, b.id(), req);
        PhotoResponse again = photos.add(uid, b.id(), req);

        assertThat(again).isEqualTo(saved);
        assertThat(saved.source()).isEqualTo("upload");
        List<CharacterResponse> ranking = characters.list(uid, null);
        assertThat(ranking).extracting(CharacterResponse::name).containsExactly("나", "가");
        assertThat(ranking).extracting(CharacterResponse::rank).containsExactly(1, 2);
        assertThat(ranking.getFirst().affinity()).isEqualTo(1);
        assertThat(ranking.getFirst().photoCount()).isEqualTo(1);
        assertThat(a.rank()).isEqualTo(1);
        assertThat(houses.get(uid, h.id()).characterCount()).isEqualTo(2);
    }

    @Test
    void 사진을_지우면_사진_수만_줄고_호감도는_남는다() {
        CharacterResponse c = friend(house("작품"), "가");
        PhotoResponse p = photo(c);
        photos.delete(uid, c.id(), p.id());

        CharacterResponse after = characters.get(uid, c.id());
        assertThat(after.photoCount()).isZero();
        assertThat(after.affinity()).isEqualTo(1);
        assertThat(storage.files).isEmpty();
    }

    @Test
    void 이름을_고쳐도_호감도는_그대로다() {
        CharacterResponse c = friend(house("작품"), "가");
        photo(c);
        CharacterResponse after = characters.update(uid, c.id(),
                new UpdateCharacterRequest(null, "새 이름", null, true, null));
        assertThat(after.name()).isEqualTo("새 이름");
        assertThat(after.favorite()).isTrue();
        assertThat(characters.get(uid, c.id())).isEqualTo(after);
        assertThat(after.affinity()).isEqualTo(1);
    }

    @Test
    void 앨범은_최근_순으로_나눠_주고_겹치거나_빠지지_않는다() {
        CharacterResponse c = friend(house("작품"), "가");
        List<String> added = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            added.addFirst(photo(c).id());
        }
        List<String> seen = new ArrayList<>();
        String cursor = null;
        do {
            PhotoPageResponse page = photos.list(uid, c.id(), cursor, 2);
            page.items().forEach(p -> seen.add(p.id()));
            cursor = page.nextCursor();
        } while (cursor != null);
        assertThat(seen).isEqualTo(added);
        assertThat(photos.recent(uid, 3)).extracting(PhotoResponse::id).isEqualTo(added.subList(0, 3));
    }

    @Test
    void 남의_것은_보거나_고칠_수_없다() {
        HouseResponse h = house("작품");
        CharacterResponse c = friend(h, "가");
        PhotoResponse p = photo(c);
        String other = "other-" + Ids.newId();

        assertNotFound(() -> houses.get(other, h.id()));
        assertNotFound(() -> houses.delete(other, h.id()));
        assertNotFound(() -> characters.get(other, c.id()));
        assertNotFound(() -> characters.create(other, new CreateCharacterRequest(h.id(), "x", null, false, null)));
        assertNotFound(() -> photos.list(other, c.id(), null, 10));
        assertNotFound(() -> photos.delete(other, c.id(), p.id()));
        assertThat(houses.list(other)).isEmpty();

        // 다른 사람이 올린 임시 파일은 확정할 수 없다
        String theirs = storage.uploaded(other, Ids.newId());
        assertThatThrownBy(() -> photos.add(uid, c.id(), new AddPhotoRequest(theirs, 1, 1)))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("invalid_upload"));
    }

    @Test
    void 집을_지우면_친구와_앨범도_지워지고_다른_집은_남는다() {
        HouseResponse gone = house("지울 집");
        HouseResponse kept = house("남을 집");
        photo(friend(gone, "가"));
        CharacterResponse stay = friend(kept, "나");
        PhotoResponse stayPhoto = photo(stay);

        houses.delete(uid, gone.id());

        assertThat(houses.list(uid)).extracting(HouseResponse::id).containsExactly(kept.id());
        assertThat(characters.list(uid, null)).extracting(CharacterResponse::id).containsExactly(stay.id());
        assertThat(photos.recent(uid, 10)).extracting(PhotoResponse::id).containsExactly(stayPhoto.id());
        assertThat(storage.files.keySet()).allMatch(k -> k.contains(stay.id()));
    }

    @Test
    void 탈퇴하면_문서와_파일이_모두_없어진다() throws Exception {
        photo(friend(house("작품"), "가"));
        storage.uploaded(uid, Ids.newId());
        houses.deleteAllByOwner(uid);

        for (String collection : List.of("houses", "characters", "photos", "affinity_events")) {
            assertThat(firestore.collection(collection).whereEqualTo("owner_uid", uid).get().get().isEmpty()).isTrue();
        }
        assertThat(storage.files).isEmpty();
    }

    static void assertNotFound(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.status().value()).isEqualTo(404));
    }
}
