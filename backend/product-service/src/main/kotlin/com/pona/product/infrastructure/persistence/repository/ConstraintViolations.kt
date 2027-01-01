package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException

private val ERROR_CODES = mapOf(
    "uk_categories_parent_id_name" to ErrorCode.DUPLICATE_CATEGORY_NAME,
    "uk_categories_root_name" to ErrorCode.DUPLICATE_CATEGORY_NAME,
    "fk_categories_parent" to ErrorCode.CATEGORY_NOT_FOUND,
    "fk_products_category" to ErrorCode.CATEGORY_NOT_FOUND,
    "fk_products_brand" to ErrorCode.BRAND_NOT_FOUND,
    "uk_product_skus_sku_code" to ErrorCode.DUPLICATE_SKU_CODE,
    "uk_product_skus_product_id_option_key" to ErrorCode.DUPLICATE_SKU_OPTIONS,
    "uk_product_option_groups_product_id_name" to ErrorCode.OPTION_NAME_CONFLICT,
    "uk_product_option_values_option_group_id_name" to ErrorCode.OPTION_NAME_CONFLICT,
)

internal fun <T> translateConstraintViolation(block: () -> T): T = try {
    block()
} catch (e: ConstraintViolationException) {
    throw toBaseException(e) ?: e
} catch (e: DataIntegrityViolationException) {
    throw (e.cause as? ConstraintViolationException)?.let { toBaseException(it) } ?: e
}

private fun toBaseException(e: ConstraintViolationException): BaseException? =
    ERROR_CODES[e.constraintName?.substringAfterLast('.')]?.let { BaseException(it) }
