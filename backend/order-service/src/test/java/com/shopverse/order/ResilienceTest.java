package com.shopverse.order;

import com.shopverse.order.client.InventoryClient;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Eureka is off in tests, so product-service and inventory-service can never be found.
// That's exactly "the other service is down", without starting or killing anything.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ResilienceTest {

    @Autowired MockMvc mvc;
    @Autowired CircuitBreakerRegistry breakers;
    @Autowired InventoryClient inventoryClient;

    @BeforeEach
    void closeAllBreakers() {
        breakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    @Test
    void productDownGivesAClean503() throws Exception {
        mvc.perform(get("/api/orders/quote").param("productId", "1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Service unavailable"))
                .andExpect(jsonPath("$.detail").value("Prices are unavailable right now. Please try again in a moment."));
    }

    @Test
    void productBreakerOpensAfterFiveFailures() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(get("/api/orders/quote").param("productId", "1"));
        }
        assertThat(breakers.circuitBreaker("product").getState()).isEqualTo(CircuitBreaker.State.OPEN);

        // Now the breaker answers by itself: no call to product-service at all
        mvc.perform(get("/api/orders/quote").param("productId", "1"))
                .andExpect(status().isServiceUnavailable());
        assertThat(breakers.circuitBreaker("product").getMetrics().getNumberOfNotPermittedCalls()).isEqualTo(1);
    }

    @Test
    void inventoryDownGivesUnknownStockNotAnError() {
        var stock = inventoryClient.stockFor(1L);
        assertThat(stock.known()).isFalse();
    }

    @Test
    void badQuantityIsA400() throws Exception {
        mvc.perform(get("/api/orders/quote").param("productId", "1").param("quantity", "0"))
                .andExpect(status().isBadRequest());
    }
}