package com.daljoalab.pickshot.appconfig;

import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * app_config/app 문서:
 * { min_version: { ios: "1.0.0", android: "1.0.0" }, notice: "..." , features: { key: bool } }
 * 문서가 없으면 제한 없음으로 본다.
 */
@Service
public class AppConfigService {

    public record AppConfigResponse(String minVersion, boolean upgradeRequired, String notice,
                                    Map<String, Boolean> features) {
    }

    private final AppConfigRepository repository;

    public AppConfigService(AppConfigRepository repository) {
        this.repository = repository;
    }

    public AppConfigResponse get(String platform, String appVersion) {
        Map<String, Object> doc = repository.find("app").orElse(Map.of());
        String minVersion = null;
        if (doc.get("min_version") instanceof Map<?, ?> mv && platform != null && mv.get(platform) instanceof String v) {
            minVersion = v;
        }
        boolean upgrade = minVersion != null && appVersion != null && compare(appVersion, minVersion) < 0;
        String notice = doc.get("notice") instanceof String n && !n.isBlank() ? n : null;
        Map<String, Boolean> features = new java.util.HashMap<>();
        if (doc.get("features") instanceof Map<?, ?> f) {
            f.forEach((k, v) -> {
                if (k instanceof String key && v instanceof Boolean b) {
                    features.put(key, b);
                }
            });
        }
        return new AppConfigResponse(minVersion, upgrade, notice, features);
    }

    /** "1.2.10" 형식 비교. 숫자가 아닌 조각은 0으로 본다. */
    static int compare(String a, String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
            int x = i < pa.length ? parse(pa[i]) : 0;
            int y = i < pb.length ? parse(pb[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9].*$", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
