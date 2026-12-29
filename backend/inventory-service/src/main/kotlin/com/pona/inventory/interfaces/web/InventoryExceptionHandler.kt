package com.pona.inventory.interfaces.web

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.interfaces.web.response.ErrorResponse
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class InventoryExceptionHandler {
    @ExceptionHandler
    fun handle(e: BaseException): ResponseEntity<ErrorResponse> {
        val status = when (e.errorCode) {
            ErrorCode.INVALID_INPUT -> HttpStatus.BAD_REQUEST
            ErrorCode.INITIAL_QUANTITY_CONFLICT -> HttpStatus.CONFLICT
            ErrorCode.INVENTORY_NOT_READY, ErrorCode.INVENTORY_BUSY -> HttpStatus.SERVICE_UNAVAILABLE
        }
        return ResponseEntity.status(status).body(ErrorResponse(e.errorCode.name, e.message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: PessimisticLockingFailureException): ResponseEntity<ErrorResponse> =
        handle(BaseException(ErrorCode.INVENTORY_BUSY))

    @ExceptionHandler
    fun handle(e: MethodArgumentTypeMismatchException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "${e.name} 값의 형식이 올바르지 않습니다"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "요청 본문을 읽을 수 없습니다. 필수 값과 JSON 형식을 확인해 주세요"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }
}
