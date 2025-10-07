FROM amazoncorretto:11-alpine
RUN apk update && apk upgrade --no-cache openssl
VOLUME /tmp
COPY build/libs/*.jar app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
ENV TZ=America/Sao_Paulo