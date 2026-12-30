package com.marafis.voltwise.legacysimulators;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import java.nio.file.Path;

@SpringBootApplication
public class LegacySimulatorsApplication {

    public static void main(String[] args) {
        SpringApplication.run(LegacySimulatorsApplication.class, args);
    }

    @Bean
    SeedData seedData(@Value("${voltwise.seed.dir:data/seed}") String seedDir) {
        return new SeedData(Path.of(seedDir));
    }
}
