package com.levelup.security;

import java.time.Duration;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisServiceAssertionReplayStore implements ServiceAssertionReplayStore {
    private static final String KEY_PREFIX = "service-assertion:pending:";
    private static final DefaultRedisScript<Long> CONSUME_SCRIPT = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              return redis.call('DEL', KEYS[1])
            end
            return 0
            """, Long.class);
    private final StringRedisTemplate redis;

    public RedisServiceAssertionReplayStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean register(String tokenId, String issuer, String audience, Duration ttl) {
        try {
            return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(
                    key(tokenId), value(issuer, audience), ttl));
        } catch (DataAccessException exception) {
            throw new ReplayProtectionUnavailableException(exception);
        }
    }

    @Override
    public boolean consume(String tokenId, String issuer, String audience) {
        try {
            Long consumed = redis.execute(
                    CONSUME_SCRIPT, List.of(key(tokenId)), value(issuer, audience));
            return Long.valueOf(1).equals(consumed);
        } catch (DataAccessException exception) {
            throw new ReplayProtectionUnavailableException(exception);
        }
    }

    private static String key(String tokenId) {
        return KEY_PREFIX + tokenId;
    }

    private static String value(String issuer, String audience) {
        return issuer + "|" + audience;
    }
}
