FROM amazoncorretto:11-alpine
RUN apk add --no-cache openssl tzdata
RUN openssl version
VOLUME /tmp
COPY build/libs/*.jar app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
ENV TZ=America/Sao_Paulo