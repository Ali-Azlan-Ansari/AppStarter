package com.example.AppStarter.config;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.resource.ClientResources;
import io.lettuce.core.resource.DefaultClientResources;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Duration;

/**
 * Primary Redis configuration providing a shared RedisClient with connection pooling
 * and optional SSL/TLS support for general purpose use (OTP storage, caching, etc.)
 */
@Configuration
public class RedisConfig {

    @Value("${spring.data.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    @Value("${spring.data.redis.password:}")
    private String redisPassword;

    @Value("${spring.data.redis.ssl.enabled:false}")
    private boolean sslEnabled;

    @Value("${spring.data.redis.timeout:2000}")
    private int timeoutMs;

    @Primary
    @Bean(destroyMethod = "shutdown")
    public RedisClient redisClient(ClientResources clientResources) {
        RedisURI.Builder uriBuilder = RedisURI.builder()
                .withHost(redisHost)
                .withPort(redisPort)
                .withTimeout(Duration.ofMillis(timeoutMs));

        if (!redisPassword.isBlank()) {
            uriBuilder.withPassword(redisPassword.toCharArray());
        }

        if (sslEnabled) {
            uriBuilder.withSsl(true);
        }

        return RedisClient.create(clientResources, uriBuilder.build());
    }

    @Bean
    public ClientResources clientResources() {
        return DefaultClientResources.builder()
                .ioThreadPoolSize(4)
                .computationThreadPoolSize(4)
                .build();
    }

    @Bean(destroyMethod = "close")
    public StatefulRedisConnection<String, String> redisStringConnection(RedisClient client) {
        RedisCodec<String, String> codec = RedisCodec.of(StringCodec.UTF8, StringCodec.UTF8);
        return client.connect(codec);
    }
}