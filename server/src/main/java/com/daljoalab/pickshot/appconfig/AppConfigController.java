package com.daljoalab.pickshot.appconfig;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AppConfigController {

    private final AppConfigService service;

    public AppConfigController(AppConfigService service) {
        this.service = service;
    }

    /** 공개 경로. 앱 시작 때 호출해 강제 업데이트·공지를 판단한다. */
    @GetMapping("/app/config")
    public AppConfigService.AppConfigResponse get(@RequestParam(required = false) String platform,
                                                  @RequestParam(required = false) String version) {
        return service.get(platform, version);
    }
}
