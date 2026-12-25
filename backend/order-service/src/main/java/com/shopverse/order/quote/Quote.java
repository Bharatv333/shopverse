package com.shopverse.order.quote;

import java.math.BigDecimal;

public record Quote(Long productId, String name, BigDecimal unitPrice, int quantity, BigDecimal total,
                     String currency, StockStatus stock, String message){
    public enum StockStatus { IN_STOCK, OUT_OF_STOCK, UNKNOWN }
}
