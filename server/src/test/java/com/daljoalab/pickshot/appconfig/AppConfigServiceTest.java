package com.daljoalab.pickshot.appconfig;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppConfigServiceTest {

    AppConfigRepository repo = mock(AppConfigRepository.class);
    AppConfigService service = new AppConfigService(repo);

    @Test
    void 최소버전보다_낮으면_업데이트_필요() {
        when(repo.find("app")).thenReturn(Optional.of(Map.of(
                "min_version", Map.of("ios", "1.2.0"),
                "features", Map.of("photocard", true))));

        var res = service.get("ios", "1.1.9");

        assertThat(res.upgradeRequired()).isTrue();
        assertThat(res.minVersion()).isEqualTo("1.2.0");
        assertThat(res.features()).containsEntry("photocard", true);
        assertThat(service.get("ios", "1.10.0").upgradeRequired()).isFalse();
        assertThat(service.get("android", "0.0.1").upgradeRequired()).isFalse();
    }

    @Test
    void 설정이_없으면_제한_없음() {
        when(repo.find("app")).thenReturn(Optional.empty());
        var res = service.get("ios", "1.0.0");
        assertThat(res.upgradeRequired()).isFalse();
        assertThat(res.notice()).isNull();
    }

    @Test
    void 버전_비교() {
        assertThat(AppConfigService.compare("1.0", "1.0.0")).isZero();
        assertThat(AppConfigService.compare("1.0.10", "1.0.9")).isPositive();
        assertThat(AppConfigService.compare("1.0.0-beta", "1.0.1")).isNegative();
    }
}
