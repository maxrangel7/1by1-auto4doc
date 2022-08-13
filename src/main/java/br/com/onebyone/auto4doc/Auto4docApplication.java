package br.com.onebyone.auto4doc;

import br.com.onebyone.auto4doc.db.repository.dynamodb.UploadRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@EnableJpaRepositories(excludeFilters =
    @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, value = UploadRepository.class))
@SpringBootApplication
public class Auto4docApplication {
    public static void main(String[] args) {
        SpringApplication.run(Auto4docApplication.class, args);
    }
}
