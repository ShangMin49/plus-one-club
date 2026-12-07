# Stage 1: 使用 Maven + JDK 21 編譯與打包 Spring Boot JAR
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# 先複製 pom.xml 下載相依套件，善用 Docker Layer Cache
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# 複製原始碼並打包（單元測試於 CI/開發階段執行）
COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: 使用輕量 Eclipse Temurin 21 JRE Alpine 執行應用程式
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=builder /app/target/plus-one-club-backend-*.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
