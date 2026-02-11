package br.com.onebyone.auto4doc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@EnableJpaRepositories
@SpringBootApplication
public class Auto4docApplication {
    public static void main(String[] args) {
        SpringApplication.run(Auto4docApplication.class, args);
    }
}
