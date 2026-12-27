package com.gijun.commerce.user.application.dto.command

import com.gijun.commerce.user.domain.user.vo.Email
import com.gijun.commerce.user.domain.user.vo.RawPassword

data class SignUpCommand(
    val email: Email,
    val password: RawPassword,
)

data class LoginCommand(
    val email: Email,
    val password: RawPassword,
)
