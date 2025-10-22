package com.github.klawru;

import com.github.klawru.config.properties.UploadProperty;
import lombok.extern.slf4j.Slf4j;
import org.jclouds.blobstore.BlobStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MinIOContainer;

import java.util.stream.Stream;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@Slf4j
@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureWebTestClient(timeout = "PT5M")
@Import(TestConfig.class)
public abstract class AbstractIntegrationTest {
    static final MinIOContainer s3Container = new MinIOContainer("minio/minio:RELEASE.2025-05-24T17-08-30Z");

    static {
        try {
            Stream.of(s3Container)
                    .forEach(GenericContainer::start);
        } catch (Throwable t) {
            log.error("Failure AbstractIntegrationTest static initialization", t);
            throw new RuntimeException(t);
        }
    }

    @DynamicPropertySource
    static void setLocalStackContainer(DynamicPropertyRegistry registry) {
        registry.add("app.s3.storage.endpoint", s3Container::getS3URL);
        registry.add("app.s3.storage.region", () -> null);
        registry.add("app.s3.storage.identity", s3Container::getUserName);
        registry.add("app.s3.storage.credential", s3Container::getPassword);
    }

}
