# Stage 1: Build
FROM maven:3.10.3-eclipse-temurin-25 AS build

WORKDIR /app

# Copy Maven configuration first for better dependency caching
COPY pom.xml ./
RUN mvn dependency:go-offline -B

# Copy application source
COPY src ./src

# Package application
RUN mvn clean package -DskipTests -B

# Stage 2: Runtime
FROM eclipse-temurin:25-jre-alpine

WORKDIR /app

# Create a non-root user
RUN addgroup -S spring && adduser -S spring -G spring

# Copy the executable JAR
COPY --from=build --chown=spring:spring /app/target/*.jar app.jar

USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]