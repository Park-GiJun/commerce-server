# syntax=docker/dockerfile:1
# commerce-server 백엔드 공용 이미지. 모듈마다 Dockerfile 을 두지 않고 deploy/deploy.sh 가 --build-arg APP 으로 고른다 (ADR-0014).
#   APP: bootJar 이름 = 모듈 이름 (예: order-service)
#   GRADLE_TASKS: build 단계가 돌릴 Gradle 태스크. 비우면 모든 모듈의 bootJar. deploy.sh 는 이번 대상의 :bootJar 만 준다.
#   GRADLE_WORKERS: org.gradle.workers.max
# build 단계는 APP 을 쓰지 않는다. 같은 소스 · 같은 GRADLE_TASKS 면 모듈이 달라도 같은 레이어라 Gradle 은 한 번만 돌고 나머지 모듈은 캐시에서 jar 만 고른다.
# BuildKit 전용이다 (RUN --mount). Gradle 사용자 홈(의존성 · 빌드 캐시)은 빌더의 캐시 마운트 commerce-gradle 에 남는다.
# 이미지는 git.gijun.net/gijunpark/commerce-<APP>:<VERSION> 로 push 되고, 배포는 그 태그를 pull 한다 (ADR-0009).
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY . .
ARG GRADLE_TASKS=bootJar
ARG GRADLE_WORKERS=2
RUN --mount=type=cache,target=/root/.gradle,id=commerce-gradle,sharing=locked \
    sh gradlew --no-daemon --console=plain "-Dorg.gradle.workers.max=${GRADLE_WORKERS}" ${GRADLE_TASKS} \
    && mkdir /jars \
    && find platform services -path '*/build/libs/*.jar' -exec cp {} /jars/ \; \
    && ls -l /jars

FROM eclipse-temurin:25-jre
ARG APP
WORKDIR /app
COPY --from=build /jars/${APP}.jar app.jar
USER 65534:65534
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-XX:+UseSerialGC", "-jar", "/app/app.jar"]
