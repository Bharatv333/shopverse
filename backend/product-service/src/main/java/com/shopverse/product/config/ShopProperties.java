package com.shopverse.product.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// A plain class with setters, NOT a record. On POST /actuator/refresh, Spring Cloud calls the
// setters again with the new values ("rebinding"). A record is immutable: it would keep the old values.
@ConfigurationProperties(prefix = "shop")
public class ShopProperties {

    private String currency;
    private String activePricingRule;

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getActivePricingRule() { return activePricingRule; }
    public void setActivePricingRule(String activePricingRule) { this.activePricingRule = activePricingRule; }
}