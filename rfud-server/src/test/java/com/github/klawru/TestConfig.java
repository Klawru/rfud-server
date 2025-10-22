package com.github.klawru;

import com.github.klawru.utill.TestClock;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Instant;
import java.time.ZoneId;

@TestConfiguration
public class TestConfig {
    @Bean
    @Primary
    public TestClock testClock() {
        return new TestClock(Instant.ofEpochMilli(1000), ZoneId.of("UTC"));
    }
}
