package com.daljoalab.pickshot.upload.controller;

import com.daljoalab.pickshot.global.security.CurrentUser;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import com.daljoalab.pickshot.upload.dto.UploadRequest;
import com.daljoalab.pickshot.upload.dto.UploadResponse;
import com.daljoalab.pickshot.upload.service.UploadService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UploadController {

    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping("/uploads")
    public UploadResponse create(@CurrentUser FirebasePrincipal user, @Valid @RequestBody UploadRequest req) {
        return uploadService.create(user.uid(), req);
    }
}
