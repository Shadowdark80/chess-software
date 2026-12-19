# Etapa 1: compila el servicio y genera un jar ejecutable con sus dependencias
FROM maven:3.9-eclipse-temurin-26 AS build
WORKDIR /app
# Maven solo usa IPv4: en algunas redes de Docker, IPv6 no tiene salida a Internet
ENV MAVEN_OPTS="-Djava.net.preferIPv4Stack=true"
COPY pom.xml .
RUN mvn -B -q org.apache.maven.plugins:maven-dependency-plugin:3.8.1:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Etapa 2: solo el JRE y el jar
FROM eclipse-temurin:26-jre-alpine
WORKDIR /app
COPY --from=build /app/target/authentication-service.jar authentication-service.jar
ENV PORT=8082
EXPOSE 8082
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -qO- http://localhost:8082/health || exit 1
ENTRYPOINT ["java", "-jar", "authentication-service.jar"]
