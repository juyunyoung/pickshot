package com.daljoalab.pickshot.account.controller;

import com.daljoalab.pickshot.account.dto.ConsentRequest;
import com.daljoalab.pickshot.account.dto.MeResponse;
import com.daljoalab.pickshot.account.dto.UpsertMeRequest;
import com.daljoalab.pickshot.account.service.ConsentService;
import com.daljoalab.pickshot.account.service.UserService;
import com.daljoalab.pickshot.global.security.CurrentUser;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users/me")
public class UserController {

    private final UserService userService;
    private final ConsentService consentService;

    public UserController(UserService userService, ConsentService consentService) {
        this.userService = userService;
        this.consentService = consentService;
    }

    @GetMapping
    public MeResponse getMe(@CurrentUser FirebasePrincipal user) {
        return userService.getMe(user);
    }

    @PutMapping
    public MeResponse upsertMe(@CurrentUser FirebasePrincipal user, @Valid @RequestBody UpsertMeRequest req) {
        return userService.upsertMe(user, req);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMe(@CurrentUser FirebasePrincipal user) {
        userService.deleteMe(user);
    }

    @PostMapping("/consents")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recordConsents(@CurrentUser FirebasePrincipal user, @Valid @RequestBody ConsentRequest req) {
        consentService.record(user.uid(), req);
    }
}
