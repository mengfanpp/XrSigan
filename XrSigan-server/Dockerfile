FROM maven:3.9.9-eclipse-temurin-17 AS corebuild
WORKDIR /src/XrSigan-core
COPY XrSigan-server/maven-settings.xml /root/.m2/settings.xml
COPY --from=core . .
RUN mvn -DskipTests install

FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY --from=corebuild /root/.m2 /root/.m2
COPY XrSigan-server/pom.xml XrSigan-server/pom.xml
COPY XrSigan-server/src XrSigan-server/src
WORKDIR /src/XrSigan-server
RUN mvn -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/XrSigan-server/target/*.jar /app/app.jar
EXPOSE 8088
ENTRYPOINT ["java","-jar","/app/app.jar"]
