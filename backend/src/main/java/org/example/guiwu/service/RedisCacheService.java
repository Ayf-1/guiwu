package org.example.guiwu.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis 访问统一入口。本项目不强制依赖 Redis：
 * 所有方法失败时自动降级，缓存读返回 null，防重复提交放行，业务继续走数据库。
 *
 * <p>失败后会进入 30 秒冷却期，避免每次请求都等待连接超时。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class RedisCacheService {

    private static final long UNAVAILABLE_COOLDOWN_MILLIS = 30_000L;

    private final StringRedisTemplate redisTemplate;
    private volatile long unavailableUntil = 0L;

    public String get(String key) {
        if (skipRedis()) {
            return null;
        }
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            markUnavailable(e);
            return null;
        }
    }

    public void set(String key, String value, Duration ttl) {
        if (skipRedis()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            markUnavailable(e);
        }
    }

    public void delete(String key) {
        if (skipRedis()) {
            return;
        }
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            markUnavailable(e);
        }
    }

    /**
     * SETNX 语义。Redis 不可用时返回 true，保证正常业务不被阻塞。
     */
    public boolean setIfAbsent(String key, String value, Duration ttl) {
        if (skipRedis()) {
            return true;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value, ttl));
        } catch (Exception e) {
            markUnavailable(e);
            return true;
        }
    }

    private boolean skipRedis() {
        return System.currentTimeMillis() < unavailableUntil;
    }

    private void markUnavailable(Exception e) {
        unavailableUntil = System.currentTimeMillis() + UNAVAILABLE_COOLDOWN_MILLIS;
        log.debug("Redis 不可用，降级 30 秒：{}", e.getMessage());
    }
}
