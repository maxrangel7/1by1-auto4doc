package br.com.onebyone.auto4doc.config.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfiguration implements WebMvcConfigurer {
    private static final String GET = "GET";
    private static final String POST = "POST";
    private static final String PUT = "PUT";
    private static final String DELETE = "DELETE";
    private static final String OPTIONS = "OPTIONS";
    private static final String HEAD = "HEAD";
    private static final String TRACE = "TRACE";
    private static final String CONNECT = "CONNECT";

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(
                        "http://localhost:3000",
                        "https://main.d2p9m1kkmgjo3.amplifyapp.com",
                        "https://294f-2804-14c-489-676-7c3e-886e-8169-2f44.sa.ngrok.io",
                        "https://rec4doc-qas.1by1.com.br",
                        "https://rec4doc.1by1.com.br"
                )
                .allowedHeaders("*")
                .allowedMethods(GET, POST, PUT, DELETE, OPTIONS, HEAD, TRACE, CONNECT);
    }
}
