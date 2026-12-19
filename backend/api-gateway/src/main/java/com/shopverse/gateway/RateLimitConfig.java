package com.shopverse.gateway;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimitConfig {

    // "Whose bucket is this request taken from?" For now: the caller's IP address.
    // In the JWT lessons this becomes the user id.
    // ch2: one bucket per user when we know the user, otherwise one per IP address
    @Bean
    KeyResolver clientIpKeyResolver() {
        return exchange -> {
            String user = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if(user!=null && !user.isBlank()){
                return Mono.just("user:"+user);
            }
            var address = exchange.getRequest().getRemoteAddress();
            return Mono.just("ip:"+(address == null ? "unknown" : address.getAddress().getHostAddress()));
        };
    }
}
