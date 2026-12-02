# Etapa 1: compila el proyecto y genera el .jar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Primero el pom, para que Docker reutilice las dependencias en caché
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src src
RUN mvn -B -q package -DskipTests

# Etapa 2: imagen liviana solo con el JRE y el .jar
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/target/inventario-*.jar app.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
