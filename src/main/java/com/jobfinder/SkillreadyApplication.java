package com.jobfinder;

import com.jobfinder.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@EnableConfigurationProperties(AppProperties.class)
public class SkillreadyApplication {

    public static void main(String[] args) {
        SpringApplication.run(SkillreadyApplication.class, args);
    }
}
