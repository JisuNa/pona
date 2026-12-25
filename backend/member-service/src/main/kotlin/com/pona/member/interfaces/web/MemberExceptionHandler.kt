package com.pona.member.interfaces.web

import com.pona.member.domain.exception.BaseException
import com.pona.member.domain.exception.ErrorCode
import com.pona.member.interfaces.web.response.ErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingRequestHeaderException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class MemberExceptionHandler {
    @ExceptionHandler
    fun handle(e: BaseException): ResponseEntity<ErrorResponse> {
        val status = when (e.errorCode) {
            ErrorCode.INVALID_INPUT, ErrorCode.PASSWORD_MISMATCH -> HttpStatus.BAD_REQUEST
            ErrorCode.DUPLICATE_EMAIL -> HttpStatus.CONFLICT
            ErrorCode.INVALID_CREDENTIALS, ErrorCode.INVALID_REFRESH_TOKEN, ErrorCode.UNAUTHORIZED -> HttpStatus.UNAUTHORIZED
            ErrorCode.MEMBER_NOT_FOUND -> HttpStatus.NOT_FOUND
        }
        return ResponseEntity.status(status).body(ErrorResponse(e.errorCode.name, e.message, status.value()))
    }

    @ExceptionHandler
    fun handle(e: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val message = e.bindingResult.fieldErrors.joinToString(", ") { it.defaultMessage.orEmpty() }
        val status = HttpStatus.BAD_REQUEST
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class, HttpMediaTypeNotSupportedException::class)
    fun handleUnreadableBody(): ResponseEntity<ErrorResponse> {
        val status = HttpStatus.BAD_REQUEST
        val message = "요청 본문을 읽을 수 없습니다. 필수 값과 JSON 형식을 확인해 주세요"
        return ResponseEntity.status(status).body(ErrorResponse(ErrorCode.INVALID_INPUT.name, message, status.value()))
    }

    @ExceptionHandler(MissingRequestHeaderException::class, MethodArgumentTypeMismatchException::class)
    fun handleInvalidMemberId(): ResponseEntity<ErrorResponse> = handle(BaseException(ErrorCode.UNAUTHORIZED))
}
