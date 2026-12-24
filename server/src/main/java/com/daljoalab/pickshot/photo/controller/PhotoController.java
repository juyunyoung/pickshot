package com.daljoalab.pickshot.photo.controller;

import com.daljoalab.pickshot.global.security.CurrentUser;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import com.daljoalab.pickshot.photo.dto.AddPhotoRequest;
import com.daljoalab.pickshot.photo.dto.PhotoPageResponse;
import com.daljoalab.pickshot.photo.dto.PhotoResponse;
import com.daljoalab.pickshot.photo.service.PhotoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    /** 홈 화면용: 모든 앨범에서 최근 사진 */
    @GetMapping("/photos/recent")
    public List<PhotoResponse> recent(@CurrentUser FirebasePrincipal user,
                                      @RequestParam(name = "limit", defaultValue = "6") int limit) {
        return photoService.recent(user.uid(), limit);
    }

    @GetMapping("/characters/{characterId}/photos")
    public PhotoPageResponse list(@CurrentUser FirebasePrincipal user,
                                  @PathVariable("characterId") String characterId,
                                  @RequestParam(name = "cursor", required = false) String cursor,
                                  @RequestParam(name = "limit", defaultValue = "30") int limit) {
        return photoService.list(user.uid(), characterId, cursor, limit);
    }

    @GetMapping("/characters/{characterId}/photos/{photoId}")
    public PhotoResponse get(@CurrentUser FirebasePrincipal user, @PathVariable("characterId") String characterId,
                             @PathVariable("photoId") String photoId) {
        return photoService.get(user.uid(), characterId, photoId);
    }

    @PostMapping("/characters/{characterId}/photos")
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoResponse add(@CurrentUser FirebasePrincipal user, @PathVariable("characterId") String characterId,
                             @Valid @RequestBody AddPhotoRequest req) {
        return photoService.add(user.uid(), characterId, req);
    }

    @DeleteMapping("/characters/{characterId}/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser FirebasePrincipal user, @PathVariable("characterId") String characterId,
                       @PathVariable("photoId") String photoId) {
        photoService.delete(user.uid(), characterId, photoId);
    }
}
