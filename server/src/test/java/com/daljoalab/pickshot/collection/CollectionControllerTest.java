package com.daljoalab.pickshot.collection;

import com.daljoalab.pickshot.character.controller.CharacterController;
import com.daljoalab.pickshot.character.service.CharacterService;
import com.daljoalab.pickshot.global.config.PickshotProperties;
import com.daljoalab.pickshot.global.config.SecurityConfig;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.exception.GlobalExceptionHandler;
import com.daljoalab.pickshot.global.security.TokenVerifier;
import com.daljoalab.pickshot.house.controller.HouseController;
import com.daljoalab.pickshot.house.dto.HouseResponse;
import com.daljoalab.pickshot.house.service.HouseService;
import com.daljoalab.pickshot.photo.controller.PhotoController;
import com.daljoalab.pickshot.photo.dto.PhotoPageResponse;
import com.daljoalab.pickshot.photo.service.PhotoService;
import com.daljoalab.pickshot.support.TestTokens;
import com.daljoalab.pickshot.upload.controller.UploadController;
import com.daljoalab.pickshot.upload.service.UploadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {HouseController.class, CharacterController.class, PhotoController.class, UploadController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@EnableConfigurationProperties(PickshotProperties.class)
class CollectionControllerTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    TokenVerifier tokenVerifier;
    @MockitoBean
    HouseService houses;
    @MockitoBean
    CharacterService characters;
    @MockitoBean
    PhotoService photos;
    @MockitoBean
    UploadService uploads;

    @BeforeEach
    void setUp() throws Exception {
        TestTokens.stub(tokenVerifier);
    }

    static MockHttpServletRequestBuilder signedIn(MockHttpServletRequestBuilder b) {
        return b.header("Authorization", "Bearer " + TestTokens.VALID).contentType(MediaType.APPLICATION_JSON);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/houses", "/characters", "/photos/recent", "/characters/c1/photos"})
    void 로그인하지_않으면_401(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        verifyNoInteractions(houses, characters, photos);
    }

    @Test
    void 집_만들기는_201() throws Exception {
        when(houses.create(eq("uid-1"), any())).thenReturn(
                new HouseResponse("h1", "작품", null, null, 0, Instant.EPOCH));
        mvc.perform(signedIn(post("/houses")).content("{\"title\":\"작품\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("h1"))
                .andExpect(jsonPath("$.createdAt").value("1970-01-01T00:00:00Z"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "/houses|{\"title\":\"  \"}|작품 제목을 적어 주세요.",
            "/characters|{\"houseId\":\"h1\"}|캐릭터 이름을 적어 주세요.",
            "/uploads|{\"contentType\":\"image/gif\",\"size\":10}|JPG·PNG·WEBP 사진만 올릴 수 있어요.",
            "/uploads|{\"contentType\":\"image/png\",\"size\":20971521}|사진은 20MB까지 올릴 수 있어요.",
            "/characters/c1/photos|{\"width\":1,\"height\":1}|사진을 골라 주세요.",
    })
    void 잘못된_입력은_400과_한국어_안내(String path, String body, String message) throws Exception {
        mvc.perform(signedIn(post(path)).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value(message));
        verifyNoInteractions(houses, characters, photos, uploads);
    }

    @Test
    void 빈_제목으로_고칠_수_없다() throws Exception {
        mvc.perform(signedIn(patch("/houses/h1")).content("{\"title\":\" \"}")).andExpect(status().isBadRequest());
        verifyNoInteractions(houses);
    }

    @Test
    void 앨범_조회는_기본_30장() throws Exception {
        when(photos.list("uid-1", "c1", null, 30)).thenReturn(new PhotoPageResponse(List.of(), null));
        mvc.perform(signedIn(get("/characters/c1/photos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void 없는_집은_404() throws Exception {
        when(houses.get("uid-1", "nope")).thenThrow(ApiException.notFound("작품을 찾을 수 없어요."));
        mvc.perform(signedIn(get("/houses/nope")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.message").value("작품을 찾을 수 없어요."));
    }

    @Test
    void 삭제는_204() throws Exception {
        mvc.perform(signedIn(delete("/characters/c1"))).andExpect(status().isNoContent());
    }
}
