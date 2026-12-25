package com.pona.product.domain.model

import com.pona.product.domain.exception.requireInput
import com.pona.product.domain.exception.requireLength

class ProductOptionGroupInput(
    val id: Long?,
    name: String,
    val values: List<Value>,
) {
    val name: String = name.trim()

    init {
        requireLength(this.name, 50, "옵션 종류 이름")
        requireInput(values.isNotEmpty(), "옵션 종류마다 옵션값이 1개 이상 있어야 합니다")
    }

    class Value(
        val id: Long?,
        name: String,
        val imageUrl: String?,
        val colorCode: String?,
    ) {
        val name: String = name.trim()

        init {
            requireLength(this.name, 255, "옵션값 이름")
            requireInput(
                imageUrl == null || imageUrl.length <= IMAGE_URL_MAX_LENGTH && IMAGE_URL.matches(imageUrl),
                "이미지 주소는 https://로 시작하는 ${IMAGE_URL_MAX_LENGTH}자 이하 주소여야 합니다",
            )
            requireInput(colorCode == null || COLOR_CODE.matches(colorCode), "색상 코드는 #RRGGBB 형식이어야 합니다")
        }
    }

    companion object {
        private const val IMAGE_URL_MAX_LENGTH = 2048
        private val IMAGE_URL = Regex("https://[^\\s/]\\S*")
        private val COLOR_CODE = Regex("#[0-9A-Fa-f]{6}")
    }
}
