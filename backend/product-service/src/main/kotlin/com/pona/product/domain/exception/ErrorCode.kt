package com.pona.product.domain.exception

enum class ErrorCode(
    val message: String,
) {
    INVALID_INPUT("입력값이 올바르지 않습니다"),
    CATEGORY_NOT_FOUND("카테고리를 찾을 수 없습니다"),
    BRAND_NOT_FOUND("브랜드를 찾을 수 없습니다"),
    PRODUCT_NOT_FOUND("상품을 찾을 수 없습니다"),
    SKU_NOT_FOUND("SKU를 찾을 수 없습니다"),
    INVALID_CATEGORY_PARENT("상위 카테고리로 지정할 수 없습니다"),
    DUPLICATE_CATEGORY_NAME("같은 상위 카테고리에 같은 이름이 있습니다"),
    CATEGORY_IN_USE("하위 카테고리나 상품이 있는 카테고리는 삭제할 수 없습니다"),
    CATEGORY_NOT_LEAF("하위 카테고리가 있는 카테고리에는 상품을 배정할 수 없습니다"),
    DUPLICATE_SKU_CODE("이미 사용 중인 SKU 코드입니다"),
    DUPLICATE_SKU_OPTIONS("같은 옵션 조합의 SKU가 이미 있습니다"),
    OPTION_NAME_CONFLICT("다른 요청이 같은 옵션 이름을 저장했습니다. 다시 조회한 뒤 수정해 주세요"),
    INSUFFICIENT_STOCK("재고가 부족합니다"),
    STOCK_LIMIT_EXCEEDED("재고는 ${Int.MAX_VALUE}개를 넘을 수 없습니다"),
    INVENTORY_UNAVAILABLE("재고를 등록하지 못했습니다. 잠시 후 다시 시도해 주세요"),
}
