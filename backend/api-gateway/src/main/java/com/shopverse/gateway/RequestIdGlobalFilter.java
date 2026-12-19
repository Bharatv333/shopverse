package com.shopverse.gateway;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

// A GLOBAL filter runs for every route. This one:
//  1. makes sure every request has an X-Request-Id (creates one if the caller sent none)
//  2. passes it on to the service, and sends it back to the caller
//  3. logs one line per request: method, path, status, time
@Component
public class RequestIdGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RequestIdGlobalFilter.class);
    static final String HEADER = "X-Request-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(HEADER);
        String requestId = (incoming == null || incoming.isBlank())
                            ? UUID.randomUUID().toString().substring(0, 8) : incoming;
        // requests are read-only, so we build a copy with the header added
        ServerHttpRequest request = exchange.getRequest().mutate().header(HEADER, requestId).build();
        exchange.getResponse().getHeaders().set(HEADER, requestId);

        long start = System.currentTimeMillis();
        return chain.filter(exchange.mutate().request(request).build())
        // runs AFTER the service answered (like tap/finalize in RxJS)
                .doFinally(signal -> log.info("[{}] {} {} -> {} in {} ms",
                        requestId,
                        request.getMethod(),
                        request.getURI().getPath(),
                        exchange.getResponse().getStatusCode(),
                        System.currentTimeMillis() - start));

    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;      // run first, so even a 429 gets an id
    }
}
