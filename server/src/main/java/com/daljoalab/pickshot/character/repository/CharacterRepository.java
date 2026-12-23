package com.daljoalab.pickshot.character.repository;

import java.util.List;
import java.util.Optional;

public interface CharacterRepository {

    Optional<CharacterDocument> findById(String id);

    List<CharacterDocument> findAllByOwner(String uid);

    void create(CharacterDocument character);

    /** 호감도·사진 수는 건드리지 않고 나머지만 바꾼다. */
    void updateDetails(CharacterDocument character);

    void delete(String id);

    void deleteAllByOwner(String uid);
}
