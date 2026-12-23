package com.daljoalab.pickshot.photo.repository;

import java.util.List;
import java.util.Optional;

public interface PhotoRepository {

    Optional<PhotoDocument> findById(String id);

    /** 최근 사진부터. after 가 있으면 그 사진 다음부터 */
    List<PhotoDocument> findByCharacter(String uid, String characterId, PhotoCursor after, int limit);

    List<PhotoDocument> findRecent(String uid, int limit);

    /**
     * 사진 저장 + 사진 수·호감도 증가를 한 트랜잭션으로. 같은 사진이 이미 있으면 아무것도 하지 않는다.
     *
     * @return 캐릭터가 그 사이 지워졌으면 false
     */
    boolean addToAlbum(PhotoDocument photo);

    /** 사진 삭제 + 사진 수 감소. 이미 쌓인 호감도는 그대로 둔다. */
    void removeFromAlbum(PhotoDocument photo);

    void deleteAllOfCharacter(String uid, String characterId);

    void deleteAllByOwner(String uid);
}
