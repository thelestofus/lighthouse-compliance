package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ViewCache {

    private static final String KEY_PREFIX = "lighthouse:compliance:v1";
    private static final Duration TIME_TO_LIVE = Duration.ofMinutes(10);

    private final StringRedisTemplate redis;
    private final JsonDocuments json;
    private final Clock clock;

    public <T> T through(String view, UUID runId, String scope, Class<T> type, Supplier<T> loader) {
        String key = KEY_PREFIX + ":" + view + ":" + runId + ":" + scope;
        Optional<T> cached = lookup(view, key, type);
        if (cached.isPresent()) {
            return cached.get();
        }
        T computed = loader.get();
        store(view, key, computed);
        return computed;
    }

    private <T> Optional<T> lookup(String view, String key, Class<T> type) {
        Instant started = clock.instant();
        try {
            Optional<T> cached = Optional.ofNullable(redis.opsForValue().get(key)).map(value -> json.read(value, type));
            logLookup(view, cached.isPresent() ? "hit" : "miss", started);
            return cached;
        } catch (RuntimeException exception) {
            logFailure(view, exception, started);
            return Optional.empty();
        }
    }

    private void store(String view, String key, Object value) {
        Instant started = clock.instant();
        try {
            redis.opsForValue().set(key, json.write(value), TIME_TO_LIVE);
        } catch (RuntimeException exception) {
            logFailure(view, exception, started);
        }
    }

    private void logLookup(String view, String outcome, Instant started) {
        log.atInfo()
                .addKeyValue("operation", "cache." + view)
                .addKeyValue("outcome", outcome)
                .addKeyValue("durationMs", Duration.between(started, clock.instant()).toMillis())
                .log("cache.lookup");
    }

    private void logFailure(String view, RuntimeException exception, Instant started) {
        log.atWarn()
                .addKeyValue("operation", "cache." + view)
                .addKeyValue("dependency", "redis")
                .addKeyValue("outcome", "error")
                .addKeyValue("errorClass", exception.getClass().getSimpleName())
                .addKeyValue("durationMs", Duration.between(started, clock.instant()).toMillis())
                .log("cache.lookup");
    }
}
