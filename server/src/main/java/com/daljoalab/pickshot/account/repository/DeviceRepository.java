package com.daljoalab.pickshot.account.repository;

/** devices/{deviceId}: FCM 토큰. 한 기기는 마지막 로그인 사용자 것. */
public interface DeviceRepository {

    record Device(String deviceId, String ownerUid, String platform, String fcmToken, String appVersion) {
    }

    void upsert(Device device);

    void deleteAllByOwner(String uid);
}
