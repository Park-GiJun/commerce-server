import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    id("commerce.kotlin")
}

dependencies {
    "testImplementation"(catalogLibrary("kotest-runner-junit5"))
    "testImplementation"(catalogLibrary("kotest-assertions-core"))
    "testImplementation"(catalogLibrary("kotest-property"))
    "testImplementation"(catalogLibrary("mockk"))
    "testImplementation"(catalogLibrary("konsist"))
}

tasks.withType<Test>().configureEach {
    testLogging {
        events(TestLogEvent.PASSED, TestLogEvent.FAILED, TestLogEvent.SKIPPED)
        exceptionFormat = TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
        showStandardStreams = false
        quiet {
            events(TestLogEvent.FAILED)
            exceptionFormat = TestExceptionFormat.FULL
        }
    }
    val report = TestReport(path)
    addTestListener(report)
    addTestOutputListener(report)
}
