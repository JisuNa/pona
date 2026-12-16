package com.pona.product.infrastructure.persistence.converter

import com.pona.product.domain.model.CodeEnum
import jakarta.persistence.AttributeConverter

abstract class AbstractCodeEnumConverter<E>(
    private val type: Class<E>,
) : AttributeConverter<E, String> where E : Enum<E>, E : CodeEnum {
    override fun convertToDatabaseColumn(attribute: E): String = attribute.code

    override fun convertToEntityAttribute(dbData: String): E =
        type.enumConstants.firstOrNull { it.code == dbData }
            ?: throw IllegalArgumentException("${type.simpleName} 에 없는 코드입니다: $dbData")
}
