FROM amazoncorretto:11

# Atualiza pacotes e garante OpenSSL e timezone atualizados
RUN yum update -y && \
    yum install -y openssl tzdata && \
    yum update -y libtasn1 && \
    yum clean all

# Apenas para conferência no build (opcional)
RUN openssl version

VOLUME /tmp

COPY build/libs/*.jar app.jar

ENTRYPOINT ["java","-jar","/app.jar"]

ENV TZ=America/Sao_Paulo
