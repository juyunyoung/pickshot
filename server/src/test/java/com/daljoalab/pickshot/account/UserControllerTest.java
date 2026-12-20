package com.daljoalab.pickshot.account;

import com.daljoalab.pickshot.account.controller.UserController;
import com.daljoalab.pickshot.account.dto.MeResponse;
import com.daljoalab.pickshot.account.service.ConsentService;
import com.daljoalab.pickshot.account.service.UserService;
import com.daljoalab.pickshot.global.config.PickshotProperties;
import com.daljoalab.pickshot.global.config.SecurityConfig;
import com.daljoalab.pickshot.global.exception.GlobalExceptionHandler;
import com.daljoalab.pickshot.global.security.TokenVerifier;
import com.daljoalab.pickshot.support.TestTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@EnableConfigurationProperties(PickshotProperties.class)
class UserControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TokenVerifier tokenVerifier;
    @MockitoBean
    UserService userService;
    @MockitoBean
    ConsentService consentService;

    @BeforeEach
    void setUp() throws Exception {
        TestTokens.stub(tokenVerifier);
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("unauthorized"));
    }

    @Test
    void 잘못된_토큰이면_401() throws Exception {
        mvc.perform(get("/users/me").header("Authorization", "Bearer nope"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("invalid_token"));
    }

    @Test
    void 내_정보_조회() throws Exception {
        when(userService.getMe(TestTokens.USER)).thenReturn(new MeResponse(
                "uid-1", "a@example.com", true, "픽샷", "홍길동", "ko", "plain", List.of("google"), true));
        mvc.perform(get("/users/me").header("Authorization", "Bearer " + TestTokens.VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("픽샷"))
                .andExpect(jsonPath("$.profileCompleted").value(true));
    }

    @Test
    void 닉네임이_너무_길면_400() throws Exception {
        mvc.perform(put("/users/me").header("Authorization", "Bearer " + TestTokens.VALID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"" + "가".repeat(21) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_request"));
        verifyNoInteractions(userService);
    }

    @Test
    void 잘못된_테마면_400() throws Exception {
        mvc.perform(put("/users/me").header("Authorization", "Bearer " + TestTokens.VALID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"captionTheme\":\"neon\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 탈퇴는_204() throws Exception {
        mvc.perform(delete("/users/me").header("Authorization", "Bearer " + TestTokens.VALID))
                .andExpect(status().isNoContent());
        verify(userService).deleteMe(TestTokens.USER);
    }

    @Test
    void 동의_기록() throws Exception {
        mvc.perform(post("/users/me/consents").header("Authorization", "Bearer " + TestTokens.VALID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"type\":\"terms\",\"version\":\"2026-12\",\"granted\":true}]}"))
                .andExpect(status().isNoContent());
        verify(consentService).record(eq("uid-1"), any());
    }

    @Test
    void 알_수_없는_동의_항목은_400() throws Exception {
        mvc.perform(post("/users/me/consents").header("Authorization", "Bearer " + TestTokens.VALID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"type\":\"spam\",\"version\":\"1\",\"granted\":true}]}"))
                .andExpect(status().isBadRequest());
    }
}
