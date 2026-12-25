package com.shopverse.inventory.chaos;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// FOR LEARNING ONLY: lets us make inventory-service slow on purpose, without changing code.
// A class with setters (not a record), so /actuator/refresh can change it live (Lesson 12).
// No @Component: ChaosFilter registers it with @EnableConfigurationProperties (see there why).
@ConfigurationProperties(prefix = "chaos")
public class ChaosProperties {
    private Duration latency = Duration.ZERO;           // extra wait added to every /api request

    public Duration getLatency(){
        return latency;
    }

    public void setLatency(Duration latency) {
        this.latency = latency;
    }
}
