package com.pona.order.interfaces.web

import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.interfaces.web.response.ErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.bind.MissingRequestHeaderException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class OrderExceptionHandler {
    @ExceptionHandler
    fun handle(e: BaseException): ResponseEntity<ErrorResponse> {
        val status = when (e.errorCode) {
            ErrorCode.INVALID_INPUT -> HttpStatus.BAD_REQUEST
            ErrorCode.ORDER_NOT_FOUND -> HttpStatus.NOT_FOUND
            ErrorCode.IDEMPOTENCY_KEY_CONFLICT,
            ErrorCode.SKU_UNAVAILABLE,
            ErrorCode.PRICE_CHANGED,
            ErrorCode.PAYMENT_START_RETRY,
            ErrorCode.PAYMENT_START_REJECTED,
            ErrorCode.PAYMENT_RESULT_CONFLICT,
            -> HttpStatus.CONFLICT
            ErrorCode.PRODUCT_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE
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
    fun handle(e: MissingRequestHeaderException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "${e.headerName} 헤더를 입력해야 합니다"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: HttpMediaTypeNotSupportedException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "Content-Type은 application/json이어야 합니다"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "요청 본문을 읽을 수 없습니다. 필수 값과 JSON 형식을 확인해 주세요"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }
}
