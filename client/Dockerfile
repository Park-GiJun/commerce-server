# syntax=docker/dockerfile:1
# commerce-console 이미지. client 빌드에서 web 모듈의 배포 번들을 만들고 nginx 가 정적 파일로 내보낸다 (ADR-0009 · ADR-0011).
# deploy/deploy.sh 가 `git archive HEAD:client` 를 빌드 컨텍스트로 넘긴다. 컨텍스트의 루트가 client/ 다.
# BuildKit 전용이다 (RUN --mount, ADR-0014). Gradle 사용자 홈(의존성 · Node · Yarn)은 빌더의 캐시 마운트 commerce-client-gradle 에 남는다.
# 의존성 내려받기(kotlinNpmInstall)를 소스 복사보다 앞에 두어 소스만 바뀐 빌드에서 그 레이어를 다시 쓴다.
#   BACKEND_DEFAULT: 주소에 ?backend= 가 없을 때의 백엔드 모드 (demo · gateway · mixed). index.html 의 meta 에 적힌다.
#   APP_VERSION: /version.txt 에 적는 값 (루트 VERSION).
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY kotlin-js-store ./kotlin-js-store
COPY contract/build.gradle.kts ./contract/
COPY core/build.gradle.kts ./core/
COPY demo/build.gradle.kts ./demo/
COPY web/build.gradle.kts ./web/
RUN --mount=type=cache,target=/root/.gradle,id=commerce-client-gradle,sharing=locked \
    chmod +x gradlew && ./gradlew kotlinNpmInstall --no-daemon --console=plain
COPY . .
RUN --mount=type=cache,target=/root/.gradle,id=commerce-client-gradle,sharing=locked \
    chmod +x gradlew && ./gradlew :web:jsBrowserDistribution --no-daemon --console=plain

FROM nginx:stable-alpine AS run
COPY web/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/web/build/dist/js/productionExecutable /usr/share/nginx/html
ARG BACKEND_DEFAULT=demo
ARG APP_VERSION=dev
RUN sed -i "s#<meta name=\"commerce-backend\" content=\"[a-z]*\" />#<meta name=\"commerce-backend\" content=\"$BACKEND_DEFAULT\" />#" /usr/share/nginx/html/index.html \
    && grep -q "content=\"$BACKEND_DEFAULT\"" /usr/share/nginx/html/index.html \
    && echo "$APP_VERSION" > /usr/share/nginx/html/version.txt
EXPOSE 80
