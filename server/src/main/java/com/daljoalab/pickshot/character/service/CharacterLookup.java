package com.daljoalab.pickshot.character.service;

import com.daljoalab.pickshot.character.repository.CharacterDocument;
import com.daljoalab.pickshot.character.repository.CharacterRepository;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.Ids;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** 소유권 검사를 거친 캐릭터 조회. 남의 캐릭터는 있는지도 알려 주지 않고 404. */
@Component
public class CharacterLookup {

    private final CharacterRepository characters;

    public CharacterLookup(CharacterRepository characters) {
        this.characters = characters;
    }

    public CharacterDocument requireOwned(String uid, String characterId) {
        return Optional.of(characterId)
                .filter(Ids::isValid)
                .flatMap(characters::findById)
                .filter(c -> uid.equals(c.ownerUid()))
                .orElseThrow(() -> ApiException.notFound("캐릭터를 찾을 수 없어요."));
    }
}
