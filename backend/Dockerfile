# Stage 1: 使用 Maven + JDK 21 編譯與打包 Spring Boot JAR
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# 先複製 pom.xml 下載相依套件，善用 Docker Layer Cache
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# 複製原始碼並打包（單元測試於 CI/開發階段執行）
COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: 使用輕量 Eclipse Temurin 21 JRE Alpine 執行應用程式（非 root 硬化）
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# 升級 Alpine 套件以套用已發布的 OS 層級安全修補（透過 APK_CACHE_BUST 避免 GHA 快取鎖死舊版套件）
ARG APK_CACHE_BUST=1
RUN apk upgrade --no-cache && : "${APK_CACHE_BUST}"

# 建立非 root 執行帳號與上傳目錄
RUN addgroup -S appgroup && adduser -S appuser -G appgroup \
    && mkdir -p /app/uploads \
    && chown -R appuser:appgroup /app/uploads

COPY --from=builder --chown=appuser:appgroup /app/target/plus-one-club-backend-*.jar /app/app.jar
USER appuser

EXPOSE 8080
ENV JAVA_OPTS="-Xms128m -Xmx384m -XX:+UseSerialGC"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
