package com.daljoalab.pickshot.global.security;

/** ID 토큰 검증. 테스트에서는 가짜 구현으로 바꾼다. */
public interface TokenVerifier {

    FirebasePrincipal verify(String idToken) throws InvalidTokenException;

    class InvalidTokenException extends Exception {
        private final boolean serviceUnavailable;

        public InvalidTokenException(String message, boolean serviceUnavailable, Throwable cause) {
            super(message, cause);
            this.serviceUnavailable = serviceUnavailable;
        }

        public boolean isServiceUnavailable() {
            return serviceUnavailable;
        }
    }
}
