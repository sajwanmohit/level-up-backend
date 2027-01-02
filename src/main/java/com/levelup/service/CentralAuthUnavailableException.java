package com.levelup.service;

public class CentralAuthUnavailableException extends RuntimeException {
    public CentralAuthUnavailableException() {
        super("Central Auth could not complete LevelUp account registration");
    }
}
