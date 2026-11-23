# Etapa 1: build com Maven (não exige Maven instalado na máquina)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Etapa 2: imagem final enxuta, apenas com o JRE
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/quiz-api-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
