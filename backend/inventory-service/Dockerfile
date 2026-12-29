FROM eclipse-temurin:25.0.5.1_2-jre
COPY build/libs/inventory-service-0.0.1-SNAPSHOT.jar /app/app.jar
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
