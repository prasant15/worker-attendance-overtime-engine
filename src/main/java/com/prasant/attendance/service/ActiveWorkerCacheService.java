package com.prasant.attendance.service;

import com.prasant.attendance.dto.ActiveWorkerResponse;
import com.prasant.attendance.entity.Site;
import com.prasant.attendance.entity.Worker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ActiveWorkerCacheService {
    private static final Logger log = LoggerFactory.getLogger(ActiveWorkerCacheService.class);
    private static final String ACTIVE_SET_KEY = "attendance:active:worker-keys";
    private static final String ACTIVE_KEY_PREFIX = "attendance:active:worker:";
    private static final Duration ACTIVE_TTL = Duration.ofHours(16);

    private final StringRedisTemplate redisTemplate;

    public ActiveWorkerCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void addActiveWorker(Worker worker, Site site, Instant clockInTimestamp) {
        String key = key(worker.getId());
        Map<String, String> value = Map.of(
                "workerId", String.valueOf(worker.getId()),
                "workerName", worker.getName(),
                "designation", worker.getDesignation().name(),
                "phone", worker.getPhone(),
                "siteId", String.valueOf(site.getId()),
                "siteName", site.getSiteName(),
                "siteLocation", site.getLocation(),
                "clockInTimestamp", clockInTimestamp.toString()
        );

        try {
            redisTemplate.opsForHash().putAll(key, value);
            redisTemplate.expire(key, ACTIVE_TTL);
            redisTemplate.opsForSet().add(ACTIVE_SET_KEY, key);
        } catch (RedisConnectionFailureException ex) {
            log.warn("Redis unavailable while adding active worker {}. DB write still succeeded.", worker.getId());
        } catch (RuntimeException ex) {
            log.warn("Redis add active worker failed for worker {}: {}", worker.getId(), ex.getMessage());
        }
    }

    public void removeActiveWorker(Long workerId) {
        String key = key(workerId);
        try {
            redisTemplate.delete(key);
            redisTemplate.opsForSet().remove(ACTIVE_SET_KEY, key);
        } catch (RuntimeException ex) {
            log.warn("Redis remove active worker failed for worker {}: {}", workerId, ex.getMessage());
        }
    }

    public void invalidateWorker(Long workerId) {
        removeActiveWorker(workerId);
    }

    public List<ActiveWorkerResponse> getActiveWorkersFromRedisOnly() {
        try {
            Set<String> keys = redisTemplate.opsForSet().members(ACTIVE_SET_KEY);
            if (keys == null || keys.isEmpty()) {
                return List.of();
            }

            List<ActiveWorkerResponse> result = new ArrayList<>();
            for (String key : keys) {
                Map<Object, Object> values = redisTemplate.opsForHash().entries(key);
                if (values.isEmpty()) {
                    redisTemplate.opsForSet().remove(ACTIVE_SET_KEY, key);
                    continue;
                }
                result.add(toActiveWorker(values));
            }
            return result;
        } catch (RuntimeException ex) {
            log.warn("Redis active workers read failed: {}. Endpoint will not read DB because active endpoint is Redis-only.", ex.getMessage());
            return List.of();
        }
    }

    private ActiveWorkerResponse toActiveWorker(Map<Object, Object> values) {
        return new ActiveWorkerResponse(
                Long.valueOf((String) values.get("workerId")),
                (String) values.get("workerName"),
                (String) values.get("designation"),
                (String) values.get("phone"),
                Long.valueOf((String) values.get("siteId")),
                (String) values.get("siteName"),
                (String) values.get("siteLocation"),
                Instant.parse((String) values.get("clockInTimestamp"))
        );
    }

    private String key(Long workerId) {
        return ACTIVE_KEY_PREFIX + workerId;
    }
}
