FROM eclipse-temurin:17-jdk-jammy
WORKDIR /app

COPY target/finance-agent-service-0.0.1-SNAPSHOT.jar /app/finance-agent-service.jar

EXPOSE 8000

ENTRYPOINT ["java", "-jar", "/app/finance-agent-service.jar"]
