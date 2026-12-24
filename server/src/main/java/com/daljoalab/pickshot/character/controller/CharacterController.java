package com.daljoalab.pickshot.character.controller;

import com.daljoalab.pickshot.character.dto.CharacterResponse;
import com.daljoalab.pickshot.character.dto.CreateCharacterRequest;
import com.daljoalab.pickshot.character.dto.UpdateCharacterRequest;
import com.daljoalab.pickshot.character.service.CharacterService;
import com.daljoalab.pickshot.global.security.CurrentUser;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/characters")
public class CharacterController {

    private final CharacterService characterService;

    public CharacterController(CharacterService characterService) {
        this.characterService = characterService;
    }

    /** 호감도 순위대로. houseId 를 주면 그 집 친구만 */
    @GetMapping
    public List<CharacterResponse> list(@CurrentUser FirebasePrincipal user,
                                        @RequestParam(name = "houseId", required = false) String houseId) {
        return characterService.list(user.uid(), houseId);
    }

    @GetMapping("/{characterId}")
    public CharacterResponse get(@CurrentUser FirebasePrincipal user, @PathVariable("characterId") String characterId) {
        return characterService.get(user.uid(), characterId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CharacterResponse create(@CurrentUser FirebasePrincipal user,
                                    @Valid @RequestBody CreateCharacterRequest req) {
        return characterService.create(user.uid(), req);
    }

    @PatchMapping("/{characterId}")
    public CharacterResponse update(@CurrentUser FirebasePrincipal user, @PathVariable("characterId") String characterId,
                                    @Valid @RequestBody UpdateCharacterRequest req) {
        return characterService.update(user.uid(), characterId, req);
    }

    @DeleteMapping("/{characterId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser FirebasePrincipal user, @PathVariable("characterId") String characterId) {
        characterService.delete(user.uid(), characterId);
    }
}
