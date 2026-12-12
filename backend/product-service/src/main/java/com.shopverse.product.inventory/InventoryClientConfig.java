package com.shopverse.product.inventory;

import com.shopverse.common.web.RequestIdFilter;
import org.slf4j.MDC;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class InventoryClientConfig {

    // @LoadBalanced: a RestClient built from this builder understands "http://inventory-service".
    // Before each call it asks Eureka for that name's instances, picks one (round robin),
    // and swaps the name for that instance's real host and port.
    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder()
                .requestInterceptor((request, body, execution) -> {
                    String requestId = MDC.get("requestId");        // put there by RequestIdFilter for THIS request
                    if (requestId != null) {
                        request.getHeaders().set(RequestIdFilter.HEADER, requestId);   // pass it to the next service
                    }
                    return execution.execute(request, body);
                });
    }

    // A normal builder for everyone else. Without @Primary, the Eureka client itself would pick up
    // the load-balanced builder, try to look up "localhost" as a service name, and fail to register.
    @Bean
    @Primary
    RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    RestClient inventoryRestClient(@LoadBalanced RestClient.Builder builder) {
        return builder.baseUrl("http://inventory-service").build();   // a NAME, not localhost:8083
    }
}