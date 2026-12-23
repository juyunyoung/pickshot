package com.daljoalab.pickshot.account.service;

import com.daljoalab.pickshot.account.dto.MeResponse;
import com.daljoalab.pickshot.account.dto.UpsertMeRequest;
import com.daljoalab.pickshot.account.repository.ConsentRepository;
import com.daljoalab.pickshot.account.repository.DeviceRepository;
import com.daljoalab.pickshot.account.repository.UserDocument;
import com.daljoalab.pickshot.account.repository.UserRepository;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.AuthGateway;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import com.daljoalab.pickshot.house.service.HouseService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserService {

    static final String DEFAULT_THEME = "plain";
    private static final String APPLE_RELAY_DOMAIN = "@privaterelay.appleid.com";

    private final UserRepository users;
    private final ConsentRepository consents;
    private final DeviceRepository devices;
    private final HouseService houses;
    private final AuthGateway authGateway;
    private final Clock clock;

    public UserService(UserRepository users, ConsentRepository consents, DeviceRepository devices,
                       HouseService houses, AuthGateway authGateway, Clock clock) {
        this.users = users;
        this.consents = consents;
        this.devices = devices;
        this.houses = houses;
        this.authGateway = authGateway;
        this.clock = clock;
    }

    public MeResponse getMe(FirebasePrincipal principal) {
        UserDocument user = users.findById(principal.uid())
                .filter(u -> "active".equals(u.status()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "user_not_found", "회원 정보가 없어요."));
        return MeResponse.from(user);
    }

    /** 처음이면 만들고, 있으면 보낸 값만 덮어쓴다. 로그인 수단은 합집합으로 쌓는다. */
    public MeResponse upsertMe(FirebasePrincipal principal, UpsertMeRequest req) {
        Instant now = clock.instant();
        UserDocument existing = users.findById(principal.uid()).orElse(null);
        if (existing != null && !"active".equals(existing.status())) {
            throw new ApiException(HttpStatus.CONFLICT, "user_deleting", "탈퇴 처리 중인 계정이에요.");
        }

        String email = principal.email() != null ? principal.email() : existing == null ? null : existing.email();
        UserDocument saved = new UserDocument(
                principal.uid(),
                email,
                principal.emailVerified() || (existing != null && existing.emailVerified() && sameEmail(existing, email)),
                email != null && email.toLowerCase().endsWith(APPLE_RELAY_DOMAIN),
                pick(req.displayName(), principal.name(), existing == null ? null : existing.displayName()),
                pick(req.givenName(), null, existing == null ? null : existing.givenName()),
                pick(req.familyName(), null, existing == null ? null : existing.familyName()),
                pick(trim(req.nickname()), null, existing == null ? null : existing.nickname()),
                existing == null ? null : existing.profileImagePath(),
                pick(req.locale(), null, existing == null ? "ko" : existing.locale()),
                mergeProviders(existing == null ? List.of() : existing.providers(), providerOf(principal)),
                pick(req.captionTheme(), null, existing == null ? DEFAULT_THEME : existing.captionTheme()),
                existing == null ? "user" : existing.role(),
                "active",
                existing == null ? now : existing.createdAt(),
                now);
        users.save(saved);
        return MeResponse.from(saved);
    }

    /**
     * 탈퇴: 상태를 deleting 으로 먼저 바꾸고, 집·친구·앨범(파일 포함)·기기·동의·회원 문서·Firebase 계정 순서로 지운다.
     * 중간에 실패하면 다시 탈퇴를 눌러 이어서 지울 수 있고, 남은 것은 예약 정리 작업(cleanupDeletedUsers)이 지운다.
     */
    public void deleteMe(FirebasePrincipal principal) {
        String uid = principal.uid();
        if (users.findById(uid).isPresent()) {
            users.updateStatus(uid, "deleting");
        }
        houses.deleteAllByOwner(uid);
        devices.deleteAllByOwner(uid);
        consents.deleteAll(uid);
        users.delete(uid);
        authGateway.deleteUser(uid);
    }

    static String providerOf(FirebasePrincipal p) {
        String provider = p.provider();
        if (provider == null) {
            return null;
        }
        return switch (provider) {
            case "google.com" -> "google";
            case "apple.com" -> "apple";
            case "facebook.com" -> "facebook";
            case "password" -> "password";
            case "custom" -> p.uid().startsWith("kakao:") ? "kakao" : null;
            default -> null;
        };
    }

    private static List<String> mergeProviders(List<String> existing, String current) {
        Set<String> set = new LinkedHashSet<>(existing == null ? List.of() : existing);
        if (current != null) {
            set.add(current);
        }
        return new ArrayList<>(set);
    }

    private static boolean sameEmail(UserDocument existing, String email) {
        return existing.email() != null && existing.email().equalsIgnoreCase(email);
    }

    private static String pick(String requested, String fromToken, String fallback) {
        if (requested != null && !requested.isBlank()) {
            return requested;
        }
        if (fromToken != null && !fromToken.isBlank()) {
            return fromToken;
        }
        return fallback;
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
