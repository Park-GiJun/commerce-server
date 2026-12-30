package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.rule.PasswordProblem

object AuthText {
    const val LOGIN = "로그인"
    const val LEAD = "장바구니와 주문 내역은 로그인한 뒤에 볼 수 있습니다."
    const val EMAIL = "이메일"
    const val EMAIL_INVALID = "이메일 형식으로 입력해 주세요"
    const val PASSWORD = "비밀번호"
    const val PASSWORD_SHOW = "비밀번호 보기"
    const val PASSWORD_HIDE = "비밀번호 숨기기"
    const val PASSWORD_WARNING = "다른 곳에서 쓰는 비밀번호를 넣지 마세요."
    const val PASSWORD_NEW_HINT = "${CommerceRules.PASSWORD_MIN_LENGTH}자 이상이면 됩니다. $PASSWORD_WARNING"

    const val SIGNUP = "회원 가입"
    const val SIGNUP_LEAD = "이메일과 비밀번호만 받습니다. 가입한 뒤 로그인합니다."
    const val SIGNED_UP = "가입했습니다. 비밀번호를 넣어 로그인해 주세요"
    const val SIGNUP_ASK = "아직 회원이 아닌가요?"
    const val LOGIN_ASK = "이미 가입했나요?"
    const val SIGNUP_NOTE =
        "연습용 가게라 이메일 인증이 없습니다. 이메일만 이 브라우저에 남고, 비밀번호는 글자 수만 본 뒤 버립니다."

    fun loginNote(adminEmail: String): String =
        "연습용 로그인입니다. 이메일과 비밀번호의 형식만 보고, 가입한 것과 맞는지는 확인하지 않습니다. 비밀번호는 저장하지 않습니다. " +
            "관리자 화면은 ${adminEmail}으로 로그인하면 보입니다."

    fun signedInAs(admin: Boolean): String = if (admin) "관리자로 로그인했습니다" else "로그인했습니다"

    fun passwordProblem(problem: PasswordProblem): String =
        when (problem) {
            PasswordProblem.TOO_SHORT -> "비밀번호는 ${CommerceRules.PASSWORD_MIN_LENGTH}자 이상으로 입력해 주세요"
            PasswordProblem.TOO_LONG ->
                "비밀번호가 너무 깁니다. 영문 · 숫자로 ${CommerceRules.PASSWORD_MAX_BYTES}자, " +
                    "한글로 ${CommerceRules.PASSWORD_MAX_BYTES / HANGUL_BYTES}자까지 됩니다"
        }

    private const val HANGUL_BYTES = 3
}
