package com.levelup.service;

import java.util.UUID;

public interface CentralAuthClient {
    UUID registerLevelUpIdentity(String normalizedEmail, String password);
}
