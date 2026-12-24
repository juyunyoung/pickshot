package com.daljoalab.pickshot.house.service;

import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.Ids;
import com.daljoalab.pickshot.house.repository.HouseDocument;
import com.daljoalab.pickshot.house.repository.HouseRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** 소유권 검사를 거친 집 조회. 남의 집은 있는지도 알려 주지 않고 404. */
@Component
public class HouseLookup {

    private final HouseRepository houses;

    public HouseLookup(HouseRepository houses) {
        this.houses = houses;
    }

    public HouseDocument requireOwned(String uid, String houseId) {
        return Optional.ofNullable(houseId)
                .filter(Ids::isValid)
                .flatMap(houses::findById)
                .filter(h -> uid.equals(h.ownerUid()))
                .orElseThrow(() -> ApiException.notFound("작품을 찾을 수 없어요."));
    }
}
