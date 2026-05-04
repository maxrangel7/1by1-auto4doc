FROM amazoncorretto:11

RUN yum update -y && \
    yum install -y openssl tzdata glibc-common && \
    yum remove -y vim-minimal && \
    localedef --delete-from-archive IBM1390 || true && \
    localedef --delete-from-archive IBM1399 || true && \
    yum clean all

# Conferência opcional
RUN openssl version

VOLUME /tmp

COPY build/libs/*.jar app.jar

ENTRYPOINT ["java","-jar","/app.jar"]

ENV TZ=America/Sao_Paulo