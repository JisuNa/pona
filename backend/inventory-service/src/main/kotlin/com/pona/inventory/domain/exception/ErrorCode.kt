package com.pona.inventory.domain.exception

enum class ErrorCode(
    val message: String,
) {
    INVALID_INPUT("입력값이 올바르지 않습니다"),
    INITIAL_QUANTITY_CONFLICT("이미 등록된 SKU의 최초 수량과 다릅니다"),
    INVENTORY_NOT_READY("재고가 등록되지 않은 SKU가 있습니다. 잠시 후 다시 시도해 주세요"),
    INVENTORY_BUSY("재고 요청이 많아 처리하지 못했습니다. 잠시 후 다시 시도해 주세요"),
}
