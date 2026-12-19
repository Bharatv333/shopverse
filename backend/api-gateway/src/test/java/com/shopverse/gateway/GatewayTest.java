package com.shopverse.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Import(GatewayTest.RedisContainerConfig.class)
class GatewayTest {

    // A real Redis in Docker. @ServiceConnection points spring.data.redis.* at it.
    @TestConfiguration(proxyBeanMethods = false)
    static class RedisContainerConfig {
        @Bean
        @ServiceConnection(name = "redis")
        GenericContainer<?> redis() {
            return new GenericContainer<>("redis:7.4").withExposedPorts(6379);
        }
    }

    @Autowired
    WebTestClient client;

    @Test
    void corsAllowsTheStorefront() {
        client.options().uri("/api/products")
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:4200");
    }

    @Test
    void corsBlocksOtherSites() {
        client.options().uri("/api/products")
                .header("Origin", "http://evil.example")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void everyRoutedResponseGetsARequestId() {
        // Eureka is off in tests, so the route finds no inventory instance: 503. The id is still there.
        client.get().uri("/api/stock/1")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectHeader().exists("X-Request-Id");
    }

    @Test
    void keepsTheCallersRequestId() {
        client.get().uri("/api/stock/1")
                .header("X-Request-Id", "abc123")
                .exchange()
                .expectHeader().valueEquals("X-Request-Id", "abc123");
    }

    @Test
    void aBurstGets429() {
        // Eureka is off in tests, so a request that PASSES the limiter fails later with 503.
        // The limiter runs first, so once the bucket (10 tokens) is empty we see 429.
        List<HttpStatus> statuses = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            statuses.add((HttpStatus) client.get().uri("/api/products")
                    .exchange()
                    .returnResult(String.class)
                    .getStatus());
        }
        assertThat(statuses).contains(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(statuses.stream().filter(s -> s == HttpStatus.TOO_MANY_REQUESTS).count())
                .isGreaterThanOrEqualTo(5);
    }
}