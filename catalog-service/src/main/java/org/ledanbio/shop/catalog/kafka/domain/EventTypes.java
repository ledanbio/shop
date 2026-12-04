package org.ledanbio.shop.catalog.kafka.domain;

/**
 * Event type constants for the checkout saga (plan step 7).
 */
public final class EventTypes {

    private EventTypes() {
    }

    // order.events (producer: order-service)
    public static final String ORDER_CREATED = "OrderCreated";
    public static final String ORDER_STOCK_RESERVE_REQUESTED = "OrderStockReserveRequested";
    public static final String ORDER_CONFIRMED = "OrderConfirmed";
    public static final String ORDER_CANCELLED = "OrderCancelled";
    public static final String ORDER_COMPENSATION_REQUESTED = "OrderCompensationRequested";

    // catalog.stock.events (producer: catalog-service)
    public static final String STOCK_RESERVED = "StockReserved";
    public static final String STOCK_RESERVE_FAILED = "StockReserveFailed";
    public static final String STOCK_RELEASED = "StockReleased";

    // review.events (producer: review-service, plan step 8)
    public static final String REVIEW_APPROVED = "ReviewApproved";
    public static final String REVIEW_REJECTED = "ReviewRejected";
    public static final String REVIEW_DELETED = "ReviewDeleted";
}