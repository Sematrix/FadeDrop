package de.sematrix.fadedrop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FadeDropApplication {

    public static void main(String[] args) {
        SpringApplication.run(FadeDropApplication.class, args);
    }
}
