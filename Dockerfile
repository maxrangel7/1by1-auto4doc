FROM amazoncorretto:11-alpine
RUN apk update && apk upgrade --no-cache openssl
VOLUME /tmp
COPY build/libs/*.jar app.jar
ARG JVM_HEAP_OPTS="-Xms4g -Xmx8g"
ENV JAVA_TOOL_OPTIONS=${JVM_HEAP_OPTS}
ENV TZ=America/Sao_Paulo

ENTRYPOINT ["java","-jar","/app.jar"]