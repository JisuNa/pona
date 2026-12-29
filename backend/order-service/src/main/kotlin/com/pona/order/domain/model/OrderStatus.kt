package com.pona.order.domain.model

enum class OrderStatus {
    STOCK_PENDING,
    STOCK_REJECTED,
    PENDING_PAYMENT,
    CONFIRMING,
    PAID,
    RESTORE_PENDING,
    EXPIRED,
}
