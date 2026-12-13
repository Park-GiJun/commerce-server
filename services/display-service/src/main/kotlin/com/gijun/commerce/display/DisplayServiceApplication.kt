package com.gijun.commerce.display

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication
class DisplayServiceApplication

fun main(args: Array<String>) {
    runApplication<DisplayServiceApplication>(*args)
}
