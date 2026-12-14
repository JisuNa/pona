package com.pona.member.interfaces.web

import com.pona.member.domain.exception.BaseException
import com.pona.member.domain.exception.ErrorCode
import com.pona.member.interfaces.web.response.ErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class MemberExceptionHandler {
    @ExceptionHandler
    fun handle(e: BaseException): ResponseEntity<ErrorResponse> {
        val status = when (e.errorCode) {
            ErrorCode.INVALID_INPUT -> HttpStatus.BAD_REQUEST
            ErrorCode.DUPLICATE_EMAIL -> HttpStatus.CONFLICT
            ErrorCode.INVALID_CREDENTIALS -> HttpStatus.UNAUTHORIZED
        }
        return ResponseEntity.status(status).body(ErrorResponse(e.errorCode.code, e.message, status.value()))
    }
}
