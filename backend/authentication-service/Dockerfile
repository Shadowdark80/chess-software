# Etapa 1: compila el servicio y genera un jar ejecutable con sus dependencias
FROM maven:3.9-eclipse-temurin-26 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# Etapa 2: solo el JRE y el jar
FROM eclipse-temurin:26-jre-alpine
WORKDIR /app
COPY --from=build /app/target/authentication-service.jar authentication-service.jar
ENV PORT=8082
EXPOSE 8082
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -qO- http://localhost:8082/health || exit 1
ENTRYPOINT ["java", "-jar", "authentication-service.jar"]
