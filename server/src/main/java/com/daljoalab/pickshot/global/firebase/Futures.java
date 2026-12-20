package com.daljoalab.pickshot.global.firebase;

import com.daljoalab.pickshot.global.exception.ApiException;
import com.google.api.core.ApiFuture;

import java.util.concurrent.ExecutionException;

/** Firestore 비동기 결과를 기다리고, 실패는 503으로 바꾼다. */
public final class Futures {

    private Futures() {
    }

    public static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.unavailable("잠시 문제가 생겼어요. 잠시 후 다시 시도해 주세요.");
        } catch (ExecutionException e) {
            throw ApiException.unavailable("잠시 문제가 생겼어요. 잠시 후 다시 시도해 주세요.");
        }
    }
}
