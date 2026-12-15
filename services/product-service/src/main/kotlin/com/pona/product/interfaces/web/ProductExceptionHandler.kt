package com.pona.product.interfaces.web

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.interfaces.web.response.common.ErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class ProductExceptionHandler {
    @ExceptionHandler
    fun handle(e: BaseException): ResponseEntity<ErrorResponse> {
        val status = when (e.errorCode) {
            ErrorCode.INVALID_INPUT -> HttpStatus.BAD_REQUEST
            ErrorCode.PRODUCT_NOT_FOUND -> HttpStatus.NOT_FOUND
        }
        return ResponseEntity.status(status).body(ErrorResponse(e.errorCode.name, e.message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: MethodArgumentTypeMismatchException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "${e.name} 값의 형식이 올바르지 않습니다"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }
}
