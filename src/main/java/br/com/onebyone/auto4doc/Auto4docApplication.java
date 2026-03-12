package br.com.onebyone.auto4doc;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@EnableScheduling
@EnableJpaRepositories
@SpringBootApplication
public class Auto4docApplication {
    public static void main(String[] args) {
        SpringApplication.run(Auto4docApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logJvmMemory() {
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory() / 1048576;
        long used = (rt.totalMemory() - rt.freeMemory()) / 1048576;
        long realFree = max - used;
        log.info("JVM Heap: Max={}MB | Consumed={}MB | Available={}MB", max, used, realFree);
    }
}
