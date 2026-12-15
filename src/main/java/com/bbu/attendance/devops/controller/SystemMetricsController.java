package com.bbu.attendance.devops.controller;

import com.bbu.attendance.attendance.repository.AttendanceSessionRepository;
import com.bbu.attendance.dto.ApiResponse;
import com.bbu.attendance.repository.UserRepository;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/system")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class SystemMetricsController {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    @Autowired(required = false)
    private StringRedisTemplate redisTemplate;
    @Autowired(required = false)
    private UserRepository userRepository;
    @Autowired(required = false)
    private AttendanceSessionRepository sessionRepository;

    @GetMapping("/metrics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSystemMetrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();

        // 1. JVM & Java 21 Loom Virtual Thread Info
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory() / (1024 * 1024);
        long freeMemory = runtime.freeMemory() / (1024 * 1024);
        long usedMemory = totalMemory - freeMemory;
        long maxMemory = runtime.maxMemory() / (1024 * 1024);

        Map<String, Object> jvmMetrics = new LinkedHashMap<>();
        jvmMetrics.put("javaVersion", System.getProperty("java.version"));
        jvmMetrics.put("virtualThreadsSupported", Thread.ofVirtual() != null);
        jvmMetrics.put("availableProcessors", runtime.availableProcessors());
        jvmMetrics.put("heapUsedMb", usedMemory);
        jvmMetrics.put("heapTotalMb", totalMemory);
        jvmMetrics.put("heapMaxMb", maxMemory);
        metrics.put("jvm", jvmMetrics);

        // 2. HikariCP Connection Pool Telemetry
        Map<String, Object> dbPoolMetrics = new LinkedHashMap<>();
        if (dataSource instanceof HikariDataSource hikari) {
            dbPoolMetrics.put("poolName", hikari.getPoolName());
            dbPoolMetrics.put("maximumPoolSize", hikari.getMaximumPoolSize());
            dbPoolMetrics.put("minimumIdle", hikari.getMinimumIdle());
            if (hikari.getHikariPoolMXBean() != null) {
                dbPoolMetrics.put("activeConnections", hikari.getHikariPoolMXBean().getActiveConnections());
                dbPoolMetrics.put("idleConnections", hikari.getHikariPoolMXBean().getIdleConnections());
                dbPoolMetrics.put("totalConnections", hikari.getHikariPoolMXBean().getTotalConnections());
                dbPoolMetrics.put("threadsAwaitingConnection", hikari.getHikariPoolMXBean().getThreadsAwaitingConnection());
            }
        }
        metrics.put("connectionPool", dbPoolMetrics);

        // 3. PostgreSQL Latency Ping
        long startTime = System.currentTimeMillis();
        Integer queryResult = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        long dbLatencyMs = System.currentTimeMillis() - startTime;

        Map<String, Object> dbHealth = new LinkedHashMap<>();
        dbHealth.put("databaseStatus", queryResult != null && queryResult == 1 ? "ONLINE" : "UNHEALTHY");
        dbHealth.put("dbPingLatencyMs", dbLatencyMs);
        metrics.put("database", dbHealth);

        // 4. Redis Nonce Cache Latency Ping
        Map<String, Object> redisHealth = new LinkedHashMap<>();
        if (redisTemplate != null && redisTemplate.getConnectionFactory() != null) {
            long rStart = System.currentTimeMillis();
            try (RedisConnection conn = redisTemplate.getConnectionFactory().getConnection()) {
                String pong = conn.ping();
                redisHealth.put("redisStatus", "PONG".equalsIgnoreCase(pong) ? "ONLINE" : "UNHEALTHY");
                redisHealth.put("redisPingLatencyMs", System.currentTimeMillis() - rStart);
            } catch (Exception ex) {
                redisHealth.put("redisStatus", "OFFLINE");
                redisHealth.put("error", ex.getMessage());
            }
        } else {
            redisHealth.put("redisStatus", "UNCONFIGURED");
        }
        metrics.put("redis", redisHealth);

        // 5. Entity Summary Counts for Admin Dashboard Cards
        Map<String, Object> counts = new LinkedHashMap<>();
        if (userRepository != null) {
            counts.put("totalUsers", userRepository.count());
        }
        if (sessionRepository != null) {
            counts.put("totalSessions", sessionRepository.count());
        }
        metrics.put("counts", counts);

        log.info("📊 [SystemMetrics] JVM Used: {}MB | DB Latency: {}ms", usedMemory, dbLatencyMs);

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .success(true)
                .message("ទាញយកទិន្នន័យសុខភាពប្រព័ន្ធ និង Concurrency Telemetry បានជោគជ័យ!")
                .data(metrics)
                .build());
    }
}
