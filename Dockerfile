# Stage 1: Build JAR with Maven and JDK 17
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B package -DskipTests

# Stage 2: Slim JRE 17 runtime running as non-root user
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S rideease && adduser -S rideease -G rideease

COPY --from=builder /workspace/target/rideease-1.0.0.jar /app/app.jar
RUN chown -R rideease:rideease /app

USER rideease

ENV PORT=8080
EXPOSE 8080

HEALTHCHECK --interval=20s --timeout=5s --start-period=30s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:${PORT}/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "export DB_URL=jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}; exec java -jar /app/app.jar"]
