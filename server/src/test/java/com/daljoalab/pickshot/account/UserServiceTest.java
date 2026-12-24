package com.daljoalab.pickshot.account;

import com.daljoalab.pickshot.account.dto.MeResponse;
import com.daljoalab.pickshot.account.dto.UpsertMeRequest;
import com.daljoalab.pickshot.account.repository.ConsentRepository;
import com.daljoalab.pickshot.account.repository.DeviceRepository;
import com.daljoalab.pickshot.account.repository.UserDocument;
import com.daljoalab.pickshot.account.repository.UserRepository;
import com.daljoalab.pickshot.account.service.UserService;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.AuthGateway;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import com.daljoalab.pickshot.house.service.HouseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    static final Instant NOW = Instant.parse("2026-12-16T00:00:00Z");

    UserRepository users = mock(UserRepository.class);
    ConsentRepository consents = mock(ConsentRepository.class);
    DeviceRepository devices = mock(DeviceRepository.class);
    HouseService houses = mock(HouseService.class);
    AuthGateway auth = mock(AuthGateway.class);
    UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, consents, devices, houses, auth, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    static FirebasePrincipal principal(String uid, String email, String provider) {
        return new FirebasePrincipal(uid, email, true, null, provider, Map.of());
    }

    static UpsertMeRequest req(String nickname) {
        return new UpsertMeRequest(nickname, null, null, null, null, null);
    }

    @Test
    void 처음_로그인하면_기본값으로_만든다() {
        when(users.findById("u1")).thenReturn(Optional.empty());

        MeResponse me = service.upsertMe(principal("u1", "x@privaterelay.appleid.com", "apple.com"), req(null));

        ArgumentCaptor<UserDocument> saved = ArgumentCaptor.forClass(UserDocument.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().providers()).containsExactly("apple");
        assertThat(saved.getValue().privateRelayEmail()).isTrue();
        assertThat(saved.getValue().captionTheme()).isEqualTo("plain");
        assertThat(saved.getValue().createdAt()).isEqualTo(NOW);
        assertThat(me.profileCompleted()).isFalse();
    }

    @Test
    void 다른_수단으로_로그인하면_수단이_합쳐지고_닉네임은_유지된다() {
        Instant created = Instant.parse("2026-12-01T00:00:00Z");
        when(users.findById("kakao:1")).thenReturn(Optional.of(new UserDocument(
                "kakao:1", "a@b.com", true, false, null, null, null, "픽샷", null, "ko",
                List.of("google"), "gag", "user", "active", created, created)));

        MeResponse me = service.upsertMe(principal("kakao:1", null, "custom"), req(null));

        assertThat(me.providers()).containsExactly("google", "kakao");
        assertThat(me.nickname()).isEqualTo("픽샷");
        assertThat(me.captionTheme()).isEqualTo("gag");
        assertThat(me.email()).isEqualTo("a@b.com");
        assertThat(me.profileCompleted()).isTrue();
    }

    @Test
    void 닉네임_앞뒤_공백은_지운다() {
        when(users.findById("u1")).thenReturn(Optional.empty());
        assertThat(service.upsertMe(principal("u1", null, "password"), req("  픽샷 ")).nickname()).isEqualTo("픽샷");
    }

    @Test
    void 회원_정보가_없으면_404() {
        when(users.findById("u1")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getMe(principal("u1", null, "password")))
                .isInstanceOf(ApiException.class)
                .hasMessage("회원 정보가 없어요.");
    }

    @Test
    void 탈퇴_중인_계정은_수정할_수_없다() {
        when(users.findById("u1")).thenReturn(Optional.of(new UserDocument(
                "u1", null, false, false, null, null, null, null, null, "ko",
                List.of(), "plain", "user", "deleting", NOW, NOW)));
        assertThatThrownBy(() -> service.upsertMe(principal("u1", null, "password"), req("a")))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void 탈퇴는_상태변경_후_집_기기_동의_회원_계정_순서로_지운다() {
        when(users.findById("u1")).thenReturn(Optional.of(new UserDocument(
                "u1", null, false, false, null, null, null, "a", null, "ko",
                List.of(), "plain", "user", "active", NOW, NOW)));

        service.deleteMe(principal("u1", null, "password"));

        InOrder order = inOrder(users, houses, devices, consents, auth);
        order.verify(users).updateStatus("u1", "deleting");
        order.verify(houses).deleteAllByOwner("u1");
        order.verify(devices).deleteAllByOwner("u1");
        order.verify(consents).deleteAll("u1");
        order.verify(users).delete("u1");
        order.verify(auth).deleteUser("u1");
    }
}
