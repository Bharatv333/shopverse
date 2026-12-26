package com.shopverse.order.client;

import com.shopverse.common.error.NotFoundException;
import com.shopverse.common.error.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

@Component
public class ProductClient {
    private static final Logger log = LoggerFactory.getLogger(ProductClient.class);

    // Only the fields order-service needs from product's answer.
    public record ProductInfo(Long id, String sku, String name, BigDecimal price, String currency){}

    private final RestClient productRestClient;

    public ProductClient(RestClient productRestClient){
        this.productRestClient = productRestClient;
    }

    // Read from the outside in: Retry wraps CircuitBreaker, which wraps the HTTP call.
    // The fallback sits on the OUTER one (Retry), so it runs only after all retries are used up.
    // The settings for "product" live in application.yml.
    @Retry(name = "product", fallbackMethod = "productUnavailable")
    @CircuitBreaker(name = "product")
    public ProductInfo find(Long id){
        log.info("Calling product-service for product {}", id);
        return productRestClient.get()
                .uri("/api/products/{id}", id)
                .retrieve()
                .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (request, response) -> {
                    throw new ProductNotFoundException(id);
                })
                .body(ProductInfo.class);
    }

    // The fallback: same parameters, plus the exception. Runs when every try failed OR the breaker is open.
    // Without a price we can't quote, so there is no "fake" answer: we fail FAST with a clear 503.
    private ProductInfo productUnavailable(Long id, Exception e){
        if(e instanceof NotFoundException notFound){
            throw notFound;         // a 404 is a real answer, not an outage: pass it on unchanged
        }
        log.warn("product-service unavailable for product {}: {}", id, e.toString());
        throw new ServiceUnavailableException("Prices are unavailable right now. Please try again in a moment.");
    }


}
