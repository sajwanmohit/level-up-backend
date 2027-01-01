package com.levelup.security;

import java.time.Duration;

public interface ServiceAssertionReplayStore {
    boolean register(String tokenId, String issuer, String audience, Duration ttl);

    boolean consume(String tokenId, String issuer, String audience);
}
