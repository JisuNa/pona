package com.pona.member.interfaces.web

import com.pona.member.application.exception.InvalidCredentialsException
import com.pona.member.domain.exception.DuplicateEmailException
import com.pona.member.domain.exception.InvalidInputException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class MemberExceptionHandler {
    @ExceptionHandler
    fun invalidInput(e: InvalidInputException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.message)

    @ExceptionHandler
    fun invalidCredentials(e: InvalidCredentialsException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.message)

    @ExceptionHandler
    fun duplicateEmail(e: DuplicateEmailException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.message)
}
