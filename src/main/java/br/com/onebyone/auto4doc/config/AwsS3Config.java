package br.com.onebyone.auto4doc.config;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
public class AwsS3Config {
    public static final String NFSE_BUCKET = "nfse";
    public static final String BOLETO_BUCKET = "boleto";
    public static final String GUIAS_BUCKET = "guias";
    public static final String FATURA_BUCKET = "fatura";
    public static final String NOTA_COBRANCA_BUCKET = "notaCobranca";
    public static final String UPLOAD_BUCKET = "upload";
    public static final String TOMADOR_BUCKET = "tomador";
    public static final String PAGADOR_BUCKET = "pagador";
    public static final String NOTA_DEBITO_BUCKET = "notaDebito";
    public static final String CLIENTE_BUCKET = "cliente";
    public static final String CONTRIBUINTE_BUCKET = "contribuinte";
    public static final String CERTIFICADOS_BUCKET = "certificados";
    public static final String KEYSTORE_BUCKET = "keystore";
    public static final String TRUSTSTORE_BUCKET = "truststore";
    public static final String AVATAR_BUCKET = "avatares";
    @Value("${cloud.aws.region.static}")
    private String region;

    @Value("${cloud.aws.s3.endpoint}")
    private String amazonS3Endpoint;

    @Value("${cloud.aws.s3.bucketname}")
    private String baseBucketName;

    @Bean
    public AmazonS3 amazonS3() {
        return AmazonS3ClientBuilder
                .standard()
                .withCredentials(awsCredentialsProvider())
                .withEndpointConfiguration(endpointConfiguration())
                .withPathStyleAccessEnabled(true)
                .build();
    }

    public AwsClientBuilder.EndpointConfiguration endpointConfiguration() {
        return new AwsClientBuilder.EndpointConfiguration(amazonS3Endpoint, region);
    }

    public AWSCredentialsProvider awsCredentialsProvider() {
        return new DefaultAWSCredentialsProviderChain();
    }

    public String getBaseBucketName() {
        return baseBucketName;
    }
}
