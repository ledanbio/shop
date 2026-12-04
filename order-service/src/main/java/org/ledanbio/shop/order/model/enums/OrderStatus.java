package org.ledanbio.shop.order.model.enums;

public enum OrderStatus {
    NEW,           // Создан, ждет оплаты/подтверждения
    PAID,          // Оплачен
    PROCESSING,    // Собирается на складе
    SHIPPED,       // Отправлен
    DELIVERED,     // Доставлен
    CANCELLED;     // Отменен

    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case NEW -> next == PAID || next == CANCELLED;
            case PAID -> next == PROCESSING || next == CANCELLED;
            case PROCESSING -> next == SHIPPED || next == CANCELLED;
            case SHIPPED -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}