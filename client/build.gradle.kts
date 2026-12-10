import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import java.util.concurrent.ConcurrentHashMap

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotest) apply false
}

class TestReport(
    private val task: String,
) : TestListener,
    TestOutputListener {
    private val logger = Logging.getLogger(TestReport::class.java)
    private val outputs = ConcurrentHashMap<String, StringBuffer>()

    private fun key(descriptor: TestDescriptor): String = generateSequence(descriptor) { it.parent }.joinToString(" < ") { it.name }

    override fun beforeSuite(suite: TestDescriptor) = Unit

    override fun afterSuite(
        suite: TestDescriptor,
        result: TestResult,
    ) {
        outputs.remove(key(suite))
        if (suite.parent != null) return
        val seconds = (result.endTime - result.startTime) / 1000.0
        val line =
            "$task 테스트 ${result.testCount}개 · 통과 ${result.successfulTestCount} · 실패 ${result.failedTestCount} · " +
                "건너뜀 ${result.skippedTestCount} · ${"%.1f".format(seconds)}초"
        if (result.failedTestCount > 0) logger.error(line) else logger.lifecycle(line)
    }

    override fun beforeTest(descriptor: TestDescriptor) = Unit

    override fun afterTest(
        descriptor: TestDescriptor,
        result: TestResult,
    ) {
        val output = outputs.remove(key(descriptor))
        if (result.resultType == TestResult.ResultType.FAILURE && !output.isNullOrBlank()) {
            logger.lifecycle("${descriptor.name} 의 출력:\n$output")
        }
    }

    override fun onOutput(
        descriptor: TestDescriptor,
        event: TestOutputEvent,
    ) {
        outputs.getOrPut(key(descriptor)) { StringBuffer() }.append(event.message)
    }
}

subprojects {
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
    tasks.withType<AbstractTestTask>().configureEach {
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
}
