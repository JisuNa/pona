package com.pona.order.domain.vo

import com.pona.order.domain.exception.requireInput
import com.pona.order.domain.exception.requireLength

data class ShippingAddress(
    val recipientName: String,
    val recipientPhone: String,
    val postalCode: String,
    val address: String,
    val addressDetail: String?,
) {
    init {
        requireLength(recipientName, 50, "받는 사람 이름")
        requireLength(recipientPhone, 30, "받는 사람 연락처")
        requireLength(postalCode, 20, "우편번호")
        requireLength(address, 255, "기본 주소")
        addressDetail?.let { requireLength(it, 255, "상세 주소") }
        requireInput(
            listOfNotNull(recipientName, recipientPhone, postalCode, address, addressDetail)
                .all { Charsets.UTF_8.newEncoder().canEncode(it) },
            "배송지에 사용할 수 없는 문자가 있습니다",
        )
    }
}
