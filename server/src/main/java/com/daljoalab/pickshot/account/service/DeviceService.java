package com.daljoalab.pickshot.account.service;

import com.daljoalab.pickshot.account.dto.DeviceRequest;
import com.daljoalab.pickshot.account.repository.DeviceRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class DeviceService {

    private final DeviceRepository devices;

    public DeviceService(DeviceRepository devices) {
        this.devices = devices;
    }

    /** 문서 ID는 FCM 토큰 해시. 같은 기기에서 다른 계정으로 로그인하면 소유자가 바뀐다. */
    public void register(String uid, DeviceRequest req) {
        devices.upsert(new DeviceRepository.Device(
                deviceId(req.fcmToken()), uid, req.platform(), req.fcmToken(), req.appVersion()));
    }

    static String deviceId(String fcmToken) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(fcmToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
