package com.levelup.security;

public class ReplayProtectionUnavailableException extends RuntimeException {
    public ReplayProtectionUnavailableException(Throwable cause) {
        super(cause);
    }
}
