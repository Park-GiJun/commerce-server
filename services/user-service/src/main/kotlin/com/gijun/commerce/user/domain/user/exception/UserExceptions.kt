package com.gijun.commerce.user.domain.user.exception

import com.gijun.commerce.kernel.exception.ConflictException
import com.gijun.commerce.kernel.exception.NotFoundException
import com.gijun.commerce.kernel.exception.UnauthorizedException
import com.gijun.commerce.user.shared.domain.exception.UserErrorCode

class EmailDuplicatedException(
    email: String,
    cause: Throwable? = null,
) : ConflictException(
        errorCode = UserErrorCode.EMAIL_DUPLICATED,
        message = "이미 가입한 이메일이다: email=$email",
        cause = cause,
    )

class LoginFailedException :
    UnauthorizedException(
        errorCode = UserErrorCode.LOGIN_FAILED,
        message = "이메일 또는 비밀번호가 맞지 않다",
    )

class UserNotFoundException(
    userId: String,
) : NotFoundException(
        errorCode = UserErrorCode.USER_NOT_FOUND,
        message = "회원을 찾을 수 없다: userId=$userId",
    )
