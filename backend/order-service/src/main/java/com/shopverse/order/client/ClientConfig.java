package com.shopverse.order.client;

import com.shopverse.common.web.RequestIdFilter;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class ClientConfig {
    // Rule 1 of calling another service: ALWAYS set timeouts.
    // connect timeout: how long to wait to open the connection
    // read timeout:    how long to wait for the answer once connected
    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder(
            @Value("${shop.clients.connect-timeout:1s}") Duration connectTimeout,
            @Value("${shop.clients.read-timeout:2s}") Duration readTimeout){
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);

        return RestClient.builder()
                .requestFactory(requestFactory)
                .requestInterceptor((request, body, execution) -> {
                    String requestId = MDC.get("requestId");
                    if(requestId != null){
                        request.getHeaders().set(RequestIdFilter.HEADER, requestId);
                    }
                    return execution.execute(request, body);
                });
    }
    // Same trick as Lesson 12: a plain builder for everyone else (the Eureka client uses this one).
    @Bean
    @Primary
    RestClient.Builder restClientBuilder(){
        return RestClient.builder();
    }

    @Bean
    RestClient productRestClient(@LoadBalanced RestClient.Builder builder){
        return builder.baseUrl("http://product-service").build();
    }

    @Bean
    RestClient inventoryRestClient(@LoadBalanced RestClient.Builder builder){
        return builder.baseUrl("http://inventory-service").build();
    }
}
