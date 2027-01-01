package com.pona.payment.domain.model

enum class OrderStatus {
    STOCK_PENDING,
    STOCK_REJECTED,
    PENDING_PAYMENT,
    CONFIRMING,
    PAID,
    EXPIRED,
}
