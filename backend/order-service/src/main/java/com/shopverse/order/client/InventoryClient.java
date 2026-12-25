package com.shopverse.order.client;

import com.shopverse.common.error.NotFoundException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class InventoryClient {
    private static final Logger log = LoggerFactory.getLogger(InventoryClient.class);

    // available == null means "we don't know right now"
    public record Stock(Long productId, Integer available){
        public static Stock unknown(Long productId){
            return new Stock(productId, null);
        }
        public boolean known(){
            return available != null;
        }
    }

    private final RestClient inventoryRestClient;

    public InventoryClient(RestClient inventoryRestClient){
        this.inventoryRestClient = inventoryRestClient;
    }

    @CircuitBreaker(name = "inventory", fallbackMethod = "stockUnknown")
    @Bulkhead(name = "inventory")
    public Stock stockFor(Long productId){
        return inventoryRestClient.get()
                .uri("/api/stock/{productId}", productId)
                .retrieve()
                .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (request, response) -> {
                    throw new ProductNotFoundException(productId);
                })
                .body(Stock.class);
    }

    // Stock is "nice to have" for a quote, so here the fallback gives a DEGRADED answer instead of an error.
    private Stock stockUnknown(Long productId, Exception e){
        if(e instanceof NotFoundException notFound){
            throw notFound;
        }
        log.warn("inventory-service unavailable for product {}: {}", productId, e.toString());
        return Stock.unknown(productId);
    }
}
