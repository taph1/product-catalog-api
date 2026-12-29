# 1. Build the app
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/main src/main
RUN mvn -q -B package -Dmaven.test.skip=true && java -Djarmode=tools -jar target/product-catalog-api-*.jar extract --destination /out

# 2. Run it with only Java, as a normal user
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /out/lib lib
COPY --from=build /out/product-catalog-api-*.jar app.jar
RUN useradd --system app

# Small free servers have 512 MB of memory and a slow processor
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"

# Start once now and save the loaded classes, so the real start is faster
RUN java -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh -jar app.jar

USER app
EXPOSE 8082
CMD ["java", "-XX:SharedArchiveFile=app.jsa", "-Dspring.main.lazy-initialization=true", "-jar", "app.jar"]
