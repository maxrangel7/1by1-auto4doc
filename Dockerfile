FROM amazoncorretto:11

VOLUME /tmp

RUN dnf update rpm pcre2 pcre2-syntax curl-minimal libcurl-minimal libxml2 --releasever 2023.12.20260928 -y && \
    dnf clean all

COPY build/libs/*.jar app.jar

ENTRYPOINT ["java","-jar","/app.jar"]

ENV TZ=America/Sao_Paulo