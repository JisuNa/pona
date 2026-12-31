package com.pona.product.interfaces.web

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.interfaces.web.response.ErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class ProductExceptionHandler {
    @ExceptionHandler
    fun handle(e: BaseException): ResponseEntity<ErrorResponse> {
        val status = when (e.errorCode) {
            ErrorCode.INVALID_INPUT -> HttpStatus.BAD_REQUEST
            ErrorCode.CATEGORY_NOT_FOUND,
            ErrorCode.BRAND_NOT_FOUND,
            ErrorCode.PRODUCT_NOT_FOUND,
            ErrorCode.SKU_NOT_FOUND,
            -> HttpStatus.NOT_FOUND
            ErrorCode.INVALID_CATEGORY_PARENT,
            ErrorCode.DUPLICATE_CATEGORY_NAME,
            ErrorCode.CATEGORY_IN_USE,
            ErrorCode.CATEGORY_NOT_LEAF,
            ErrorCode.DUPLICATE_SKU_CODE,
            ErrorCode.DUPLICATE_SKU_OPTIONS,
            ErrorCode.OPTION_NAME_CONFLICT,
            ErrorCode.INSUFFICIENT_STOCK,
            ErrorCode.STOCK_LIMIT_EXCEEDED,
            -> HttpStatus.CONFLICT
            ErrorCode.INVENTORY_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE
        }
        return ResponseEntity.status(status).body(ErrorResponse(e.errorCode.name, e.message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: MethodArgumentTypeMismatchException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "${e.name} 값의 형식이 올바르지 않습니다"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: MissingServletRequestParameterException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "${e.parameterName} 값을 입력해야 합니다"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = e.bindingResult.fieldErrors.map { it.defaultMessage.orEmpty() }.distinct().joinToString(", ")
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "요청 본문을 읽을 수 없습니다. 필수 값과 JSON 형식을 확인해 주세요"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }
}
