# Se construye desde la carpeta backend: docker build -t moments-backend backend
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
# libvips procesa las fotos; el plugin libde265 le permite leer HEIC de iPhone. curl es para el healthcheck.
RUN apt-get update \
 && apt-get install -y --no-install-recommends libvips-tools libheif-plugin-libde265 curl \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /src/target/moments-backend-*.jar app.jar
# La imagen base ya trae el usuario sin privilegios "ubuntu" (uid 1000), que coincide con el volumen del NAS.
USER 1000
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s CMD curl -fs http://127.0.0.1:8080/api/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
