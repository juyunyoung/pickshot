package com.daljoalab.pickshot.appconfig;

import java.util.Map;
import java.util.Optional;

/** app_config/{key} 문서 (관리자가 수정). */
public interface AppConfigRepository {

    Optional<Map<String, Object>> find(String key);
}
