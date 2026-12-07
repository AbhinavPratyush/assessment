FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache fontconfig ttf-dejavu font-noto font-noto-devanagari || true
COPY --from=builder /build/target/*.jar app.jar
RUN mkdir -p /app/reports /app/seed
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

