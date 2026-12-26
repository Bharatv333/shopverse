package com.shopverse.order.order;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String orderNumber;
    private Long userId;

    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.PENDING;

    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal shippingFee = BigDecimal.ZERO;
    private BigDecimal tax = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private String currency = "INR";

    private String shipName;
    private String shipPhone;
    private String shipLine1;
    private String shipLine2;
    private String shipCity;
    private String shipState;
    private String shipPostalCode;
    private String shipCountry;

    private String idempotencyKey;

    @Version
    private long version;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {}

    public Order(String orderNumber, Long userId, String idempotencyKey, ShippingAddress ship) {
        this.orderNumber = orderNumber;
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.shipName = ship.name();
        this.shipPhone = ship.phone();
        this.shipLine1 = ship.line1();
        this.shipLine2 = ship.line2();
        this.shipCity = ship.city();
        this.shipState = ship.state();
        this.shipPostalCode = ship.postalCode();
        this.shipCountry = ship.country();
    }

    public void addItem(Long productId, String name, String sku, BigDecimal unitPrice, int quantity, String currency) {
        OrderItem item = new OrderItem(this, productId, name, sku, unitPrice, quantity);
        items.add(item);
        this.currency = currency;
        subtotal = subtotal.add(item.getLineTotal());
        total = subtotal.add(shippingFee).add(tax);
    }

    public Long getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public Long getUserId() { return userId; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public String getCurrency() { return currency; }
    public List<OrderItem> getItems() { return items; }
    public Instant getCreatedAt() { return createdAt; }

    // only OrderService changes the status, so it can also write the history row
    void setStatus(OrderStatus status) { this.status = status; }
}
