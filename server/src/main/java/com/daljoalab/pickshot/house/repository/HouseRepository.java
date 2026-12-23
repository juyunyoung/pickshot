package com.daljoalab.pickshot.house.repository;

import java.util.List;
import java.util.Optional;

public interface HouseRepository {

    Optional<HouseDocument> findById(String id);

    List<HouseDocument> findAllByOwner(String uid);

    void save(HouseDocument house);

    void delete(String id);

    void deleteAllByOwner(String uid);
}
