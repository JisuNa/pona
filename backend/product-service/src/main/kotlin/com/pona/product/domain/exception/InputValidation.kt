package com.pona.product.domain.exception

private const val IMAGE_URL_MAX_LENGTH = 2048
private val IMAGE_URL = Regex("https://[^\\s/]\\S*")

fun requireInput(valid: Boolean, message: String) {
    if (!valid) throw BaseException(ErrorCode.INVALID_INPUT, message)
}

fun requireLength(value: String, max: Int, label: String) {
    requireInput(
        value.isNotBlank() && value.codePointCount(0, value.length) <= max,
        "$label 값은 공백이 아닌 1~${max}자여야 합니다",
    )
}

fun requireImageUrl(value: String?) {
    requireInput(
        value == null || value.length <= IMAGE_URL_MAX_LENGTH && IMAGE_URL.matches(value),
        "이미지 주소는 https://로 시작하는 ${IMAGE_URL_MAX_LENGTH}자 이하 주소여야 합니다",
    )
}
