package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.nav.LoginReturn
import com.gijun.commerce.client.core.nav.Route
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LoginReturnTest :
    FunSpec({
        test("로그인 주소는 돌아갈 곳을 next 에 싣는다") {
            LoginReturn.loginUrl("/cart") shouldBe "/login?next=%2Fcart"
            LoginReturn.loginUrl("/products?q=키보드&sort=PRICE_ASC") shouldBe
                "/login?next=%2Fproducts%3Fq%3D%ED%82%A4%EB%B3%B4%EB%93%9C%26sort%3DPRICE_ASC"
        }

        test("next 는 실은 주소 그대로 읽힌다") {
            val from = "/products?q=키보드&sort=PRICE_ASC"

            LoginReturn.next(LoginReturn.loginUrl(from).substringAfter(Route.LOGIN_URL)) shouldBe from
            LoginReturn.next("?next=%2Forders%2F0b6f1c1e-0000-4000-8000-000000000001") shouldBe "/orders/0b6f1c1e-0000-4000-8000-000000000001"
        }

        test("next 가 없으면 첫 화면으로 돌아간다") {
            LoginReturn.next("") shouldBe Route.MAIN_URL
            LoginReturn.next("?q=1") shouldBe Route.MAIN_URL
        }

        test("콘솔 안의 경로가 아닌 next 는 버린다") {
            LoginReturn.next("?next=https%3A%2F%2Fexample.com") shouldBe Route.MAIN_URL
            LoginReturn.next("?next=%2F%2Fexample.com") shouldBe Route.MAIN_URL
            LoginReturn.next("?next=%2F%5Cexample.com") shouldBe Route.MAIN_URL
            LoginReturn.next("?next=cart") shouldBe Route.MAIN_URL
            LoginReturn.next("?next=%2Fcart%0A") shouldBe Route.MAIN_URL
        }

        test("로그인 화면으로는 돌아가지 않는다") {
            LoginReturn.loginUrl("/login") shouldBe Route.LOGIN_URL
            LoginReturn.loginUrl("/login?next=%2Fcart") shouldBe Route.LOGIN_URL
            LoginReturn.next("?next=%2Flogin") shouldBe Route.MAIN_URL
            LoginReturn.loginUrl("/signup?next=%2Fcart") shouldBe Route.LOGIN_URL
            LoginReturn.next("?next=%2Fsignup") shouldBe Route.MAIN_URL
        }

        test("로그인과 가입을 오가도 돌아갈 곳이 남는다") {
            LoginReturn.signupUrlKeeping("?next=%2Fcart") shouldBe "/signup?next=%2Fcart"
            LoginReturn.loginUrlKeeping("?next=%2Fcart") shouldBe "/login?next=%2Fcart"
            LoginReturn.signupUrlKeeping("") shouldBe Route.SIGNUP_URL
            LoginReturn.loginUrlKeeping("?next=https%3A%2F%2Fexample.com") shouldBe Route.LOGIN_URL
        }
    })
