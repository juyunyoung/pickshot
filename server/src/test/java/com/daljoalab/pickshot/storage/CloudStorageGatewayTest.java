package com.daljoalab.pickshot.storage;

import com.daljoalab.pickshot.global.config.PickshotProperties;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.storage.CloudStorageGateway;
import com.daljoalab.pickshot.global.storage.StorageGateway.SignedUpload;
import com.google.auth.ServiceAccountSigner;
import com.google.cloud.NoCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 서명은 네트워크 없이 만들어지므로 실제 Storage 클라이언트로 확인한다. */
class CloudStorageGatewayTest {

    final AtomicInteger signed = new AtomicInteger();
    final MutableClock clock = new MutableClock();

    final ServiceAccountSigner signer = new ServiceAccountSigner() {
        @Override
        public String getAccount() {
            return "signer@demo.iam.gserviceaccount.com";
        }

        @Override
        public byte[] sign(byte[] toSign) {
            signed.incrementAndGet();
            return new byte[]{1, 2, 3};
        }
    };

    CloudStorageGateway gateway(ServiceAccountSigner s) {
        Storage storage = StorageOptions.newBuilder().setProjectId("demo")
                .setCredentials(NoCredentials.getInstance()).build().getService();
        StaticListableBeanFactory beans = new StaticListableBeanFactory(
                s == null ? Map.of() : Map.of("storageSigner", s));
        return new CloudStorageGateway(storage, beans.getBeanProvider(ServiceAccountSigner.class),
                new PickshotProperties("dev", "demo", "bucket", null, null, null, List.of()), clock);
    }

    @Test
    void 업로드_URL은_형식과_용량_제한까지_서명한다() {
        SignedUpload up = gateway(signer).signUpload("tmp/kakao:1/abc", "image/png", 100);
        assertThat(up.url()).startsWith("https://storage.googleapis.com/bucket/tmp/")
                .contains("X-Goog-SignedHeaders=content-type%3Bhost%3Bx-goog-content-length-range")
                .contains("X-Goog-Expires=900");
        assertThat(up.headers()).containsEntry("Content-Type", "image/png")
                .containsEntry("x-goog-content-length-range", "0,100");
    }

    @Test
    void 조회_URL은_15분_동안_다시_쓰고_그_뒤에는_새로_만든다() {
        CloudStorageGateway gateway = gateway(signer);
        Map<String, String> first = gateway.signReads(Arrays.asList("a.jpg", null, "b.jpg", "a.jpg"));
        assertThat(first).containsOnlyKeys("a.jpg", "b.jpg");
        assertThat(gateway.signReads(List.of("a.jpg", "b.jpg"))).isEqualTo(first);
        assertThat(signed).hasValue(2);

        clock.now = clock.now.plus(Duration.ofMinutes(16));
        gateway.signReads(List.of("a.jpg"));
        assertThat(signed).hasValue(3);
    }

    @Test
    void 서명할_수_없는_계정이면_503() {
        assertThatThrownBy(() -> gateway(null).signReads(List.of("a.jpg")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status().value()).isEqualTo(503));
    }

    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-23T00:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
