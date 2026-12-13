import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotest)
}

kotlin {
    jvm()
    js {
        browser {
            testTask { enabled = false }
        }
        nodejs()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotest.framework.engine)
            implementation(libs.kotest.assertions.core)
        }
        jvmTest.dependencies {
            implementation(libs.kotest.runner.junit5)
        }
    }
}

val seedFile = rootDir.resolve("../infra/seed/catalog.json")
val displaySeedFile = rootDir.resolve("../infra/seed/display.json")
val seedSource = layout.projectDirectory.file("src/commonMain/kotlin/com/gijun/commerce/client/demo/SeedCatalog.kt")

fun kotlinString(value: Any?): String =
    if (value == null) {
        "null"
    } else {
        "\"" + value.toString().replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\$") + "\""
    }

fun seedCategory(
    node: Map<*, *>,
    indent: String,
): String {
    val inner = "$indent    "
    val lines = mutableListOf("${indent}SeedCategory(", "${inner}name = ${kotlinString(node["name"])},")
    val children = node["children"] as List<*>?
    if (!children.isNullOrEmpty()) {
        lines += "${inner}children ="
        lines += "$inner    listOf("
        children.forEach { lines += seedCategory(it as Map<*, *>, "$inner        ") }
        lines += "$inner    ),"
    }
    val products = node["products"] as List<*>?
    if (!products.isNullOrEmpty()) {
        lines += "${inner}products ="
        lines += "$inner    listOf("
        products.forEach {
            val product = it as Map<*, *>
            val fields =
                listOf(
                    kotlinString(product["slug"]),
                    kotlinString(product["name"]),
                    kotlinString(product["description"]),
                    product["price"].toString(),
                    product["stock"].toString(),
                    product["published"].toString(),
                    kotlinString(product["imageUrl"]),
                )
            lines += "$inner        SeedProduct(${fields.joinToString(", ")}),"
        }
        lines += "$inner    ),"
    }
    lines += "$indent),"
    return lines.joinToString("\n")
}

tasks.register("generateSeed") {
    group = "commerce"
    description = "infra/seed/catalog.json 에서 SeedCatalog.kt 를 다시 만든다"
    inputs.file(seedFile)
    outputs.file(seedSource)
    val source = seedFile
    val target = seedSource.asFile
    doLast {
        val root = JsonSlurper().parse(source, "UTF-8") as Map<*, *>
        val categories = (root["categories"] as List<*>).joinToString("\n") { seedCategory(it as Map<*, *>, "            ") }
        target.writeText(
            listOf(
                "package com.gijun.commerce.client.demo",
                "",
                "internal object SeedCatalog {",
                "    val CATEGORIES: List<SeedCategory> =",
                "        listOf(",
                categories,
                "        )",
                "}",
                "",
            ).joinToString("\n"),
        )
    }
}

tasks.named<Test>("jvmTest") {
    inputs.file(seedFile)
    inputs.file(displaySeedFile)
    systemProperty("commerce.seed.file", seedFile.absolutePath)
    systemProperty("commerce.display.seed.file", displaySeedFile.absolutePath)
}
