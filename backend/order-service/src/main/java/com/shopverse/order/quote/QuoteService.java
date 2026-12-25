package com.shopverse.order.quote;

import com.shopverse.order.client.InventoryClient;
import com.shopverse.order.client.ProductClient;
import com.shopverse.order.quote.Quote.StockStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

// "How much would this cost, and can I get it?" A first taste of placing an order:
// order-service asks product-service for the price and inventory-service for the stock.
@Service
public class QuoteService {

    private final ProductClient productClient;
    private final InventoryClient inventoryClient;

    public QuoteService(ProductClient productClient, InventoryClient inventoryClient){
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
    }

    public Quote quote(Long productId, int quantity){
        var product = productClient.find(productId);            // must work, or we answer 503
        var stock = inventoryClient.stockFor(productId);    // may be UNKNOWN if inventory is down

        BigDecimal total = product.price().multiply(BigDecimal.valueOf(quantity));

        StockStatus status;
        String message;
        if(!stock.known()){
            status = StockStatus.UNKNOWN;
            message = "We couldn't check stock right now. We'll confirm it when you place the order.";
        } else if (stock.available() >= quantity) {
            status = StockStatus.IN_STOCK;
            message = null;
        } else {
            status = StockStatus.OUT_OF_STOCK;
            message = "Only " + stock.available() + " left.";
        }
        return new Quote(productId, product.name(), product.price(), quantity, total, product.currency(), status, message);
    }
}
