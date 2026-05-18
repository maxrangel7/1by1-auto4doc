FROM amazoncorretto:11

RUN yum update -y && \
    yum install -y \
        openssl \
        tzdata \
        glibc-common && \
    yum remove -y \
        vim-minimal \
        vim-data \
        python2 \
        python3 \
        python-libs || true && \
    localedef --delete-from-archive IBM1390 || true && \
    localedef --delete-from-archive IBM1399 || true && \
    yum clean all && \
    rm -rf /var/cache/yum

# Conferência opcional
RUN openssl version

VOLUME /tmp

COPY build/libs/*.jar app.jar

ENTRYPOINT ["java","-jar","/app.jar"]

ENV TZ=America/Sao_Paulo