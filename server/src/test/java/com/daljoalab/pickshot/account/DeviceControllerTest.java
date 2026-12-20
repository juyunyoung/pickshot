package com.daljoalab.pickshot.account;

import com.daljoalab.pickshot.account.controller.DeviceController;
import com.daljoalab.pickshot.account.service.DeviceService;
import com.daljoalab.pickshot.appconfig.AppConfigController;
import com.daljoalab.pickshot.appconfig.AppConfigService;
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

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {DeviceController.class, AppConfigController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@EnableConfigurationProperties(PickshotProperties.class)
class DeviceControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TokenVerifier tokenVerifier;
    @MockitoBean
    DeviceService deviceService;
    @MockitoBean
    AppConfigService appConfigService;

    @BeforeEach
    void setUp() throws Exception {
        TestTokens.stub(tokenVerifier);
    }

    @Test
    void 기기_등록() throws Exception {
        mvc.perform(post("/devices").header("Authorization", "Bearer " + TestTokens.VALID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"platform\":\"ios\",\"fcmToken\":\"tok\",\"appVersion\":\"1.0.0\"}"))
                .andExpect(status().isNoContent());
        verify(deviceService).register(eq("uid-1"), any());
    }

    @Test
    void 알_수_없는_플랫폼은_400() throws Exception {
        mvc.perform(post("/devices").header("Authorization", "Bearer " + TestTokens.VALID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"platform\":\"web\",\"fcmToken\":\"tok\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 앱_설정은_로그인_없이_조회() throws Exception {
        when(appConfigService.get("ios", "1.0.0"))
                .thenReturn(new AppConfigService.AppConfigResponse("1.1.0", true, null, Map.of()));
        mvc.perform(get("/app/config").param("platform", "ios").param("version", "1.0.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upgradeRequired").value(true));
    }
}
