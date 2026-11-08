FROM amazoncorretto:11

VOLUME /tmp

RUN dnf upgrade --releasever=2023.12.20261026 -y && \
    dnf clean all && \
    rm -rf /var/cache/dnf

RUN dnf upgrade ca-certificates --releasever=2023.12.20261028 -y && \
    dnf clean all && \
    rm -rf /var/cache/dnf

COPY build/libs/*.jar app.jar

ENV TZ=America/Sao_Paulo

ENTRYPOINT ["java","-jar","/app.jar"]