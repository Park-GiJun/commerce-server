plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

kotlin {
    js {
        browser {
            commonWebpackConfig {
                outputFileName = "commerce-console.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        jsMain.dependencies {
            implementation(project(":core"))
            implementation(project(":demo"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.html.core)
            implementation(libs.compose.html.svg)
        }
    }
}

val checkStructure by tasks.registering {
    val root = "com.gijun.commerce.client"
    val sources = layout.projectDirectory.dir("src/jsMain/kotlin/" + root.replace('.', '/') + "/web").asFile
    val plainCore = listOf("state", "format", "text").map { "$root.core.$it." }
    inputs.dir(sources)
    doLast {
        fun allowed(
            from: String,
            to: String,
            name: String,
        ): Boolean =
            when {
                from.isEmpty() || to == from || to == "platform" -> true
                from == "platform" || from == "app" -> false
                from == "ui" -> to == "app" && name == "Router"
                to == "app" || to == "ui" -> true
                from == "shell" -> false
                to == "feature.common" -> true
                from == "feature.admin" -> to.startsWith("feature.admin.")
                from.startsWith("feature.admin.") -> to == "feature.admin" || to == "feature.admin.display"
                else -> false
            }
        val broken =
            sources.walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
                val from = file.parentFile.relativeTo(sources).invariantSeparatorsPath.replace('/', '.')
                file.readLines().filter { it.startsWith("import ") }.map { it.removePrefix("import ").substringBefore(" as ").trim() }.mapNotNull { path ->
                    val inWeb = path.removePrefix("$root.web.").takeIf { it != path }
                    val wrong =
                        when {
                            inWeb != null -> {
                                val parts = inWeb.split('.')
                                val to = parts.takeWhile { it.first().isLowerCase() && it != parts.last() }.joinToString(".")
                                !allowed(from, to, parts.last())
                            }
                            from == "ui" -> path.startsWith("$root.demo.") || (path.startsWith("$root.core.") && plainCore.none { path.startsWith(it) })
                            else -> false
                        }
                    if (wrong) "${file.relativeTo(sources).invariantSeparatorsPath}: $path" else null
                }
            }.toList()
        if (broken.isNotEmpty()) {
            throw GradleException("web 의 의존 방향이 어긋났습니다 (client/README.md 의 \"구조\"):\n" + broken.joinToString("\n"))
        }
    }
}

tasks.named("check") { dependsOn(checkStructure) }
tasks.named("allTests") { dependsOn(checkStructure) }
