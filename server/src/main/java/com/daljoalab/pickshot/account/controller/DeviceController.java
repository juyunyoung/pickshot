package com.daljoalab.pickshot.account.controller;

import com.daljoalab.pickshot.account.dto.DeviceRequest;
import com.daljoalab.pickshot.account.service.DeviceService;
import com.daljoalab.pickshot.global.security.CurrentUser;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @PostMapping("/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@CurrentUser FirebasePrincipal user, @Valid @RequestBody DeviceRequest req) {
        deviceService.register(user.uid(), req);
    }
}
