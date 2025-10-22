package com.github.klawru.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.klawru.config.properties.UploadProperty;
import me.desair.tus.server.TusFileUploadService;
import me.desair.tus.server.upload.UploadIdFactory;
import me.desair.tus.server.upload.UploadStorageService;
import me.desair.tus.server.upload.UuidUploadIdFactory;
import me.desair.tus.server.upload.s3.S3StoreHelper;
import me.desair.tus.server.upload.s3.S3TusUploadConcatService;
import me.desair.tus.server.upload.s3.S3TusUploadStorageService;
import org.jclouds.s3.S3Client;
import org.jclouds.s3.blobstore.S3BlobStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class TusServerConfig {

    @Bean
    UploadIdFactory uploadIdFactory() {
        return new UuidUploadIdFactory();
    }

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    ExecutorService threadPoolExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Bean
    me.desair.tus.server.config.UploadProperty uploadProperty(UploadProperty uploadProperty) {
        return me.desair.tus.server.config.UploadProperty.builder()
                .bucketName(uploadProperty.getBucketName())
                .objectPrefix(uploadProperty.getObjectPrefix())
                .tusPartFilePrefix(uploadProperty.getTusPartFilePrefix())
                .maxFileSize(uploadProperty.getMaxFileSize().toBytes())
                .preferredPartSize(uploadProperty.getPreferredPartSize().toBytes())
                .minimumS3MultipartPartSize(uploadProperty.getMinimumS3MultipartPartSize().toBytes())
                .uploadExpirationPeriod(uploadProperty.getUploadExpirationPeriod())
                .maxBufferedPartsOnDisk(uploadProperty.getMaxBufferedPartsOnDisk())
                .maxMultipartParts(uploadProperty.getMaxMultipartParts())
                .build();
    }

    @Bean
    S3StoreHelper s3StoreHelper(ExecutorService executorService,
                                S3BlobStore s3BlobStore,
                                S3Client s3Client,
                                me.desair.tus.server.config.UploadProperty uploadProperty,
                                ObjectMapper objectMapper,
                                UploadIdFactory uploadIdFactory) {

        return new S3StoreHelper(executorService,
                s3BlobStore,
                s3Client,
                uploadIdFactory,
                uploadProperty,
                objectMapper);
    }

    @Bean
    S3TusUploadStorageService uploadStorageService(UploadIdFactory uploadIdFactory,
                                                   ExecutorService executorService,
                                                   S3StoreHelper s3StoreHelper,
                                                   Clock clock,
                                                   UploadProperty uploadProperty) {
        var storageService = new S3TusUploadStorageService(s3StoreHelper, executorService, clock);
        storageService.setMaxUploadSize(uploadProperty.getMaxFileSize().toBytes());
        storageService.setUploadExpirationPeriod(uploadProperty.getUploadExpirationPeriod().toMillis());
        storageService.setMaxBufferedPartsOnDisc(uploadProperty.getMaxBufferedPartsOnDisk());
        storageService.setIdFactory(uploadIdFactory);
        return storageService;
    }


    @Bean
    S3TusUploadConcatService s3TusUploadConcatService(S3StoreHelper s3StoreHelper,
                                                      ExecutorService executorService,
                                                      me.desair.tus.server.config.UploadProperty uploadProperty,
                                                      Clock clock,
                                                      S3TusUploadStorageService uploadStorageService) {
        return new S3TusUploadConcatService(s3StoreHelper, executorService, uploadProperty, clock, uploadStorageService);
    }

    @Bean
    TusFileUploadService tusFileUploadService(UploadStorageService uploadStorageService,
                                              UploadIdFactory uploadIdFactory,
                                              UploadProperty uploadProperty,
                                              Clock clock) {
        return new TusFileUploadService(clock)
                .withUploadStorageService(uploadStorageService)
                .withUploadIdFactory(uploadIdFactory)
                .withUploadUri("/api/v1/files/tus-upload")
                .withMaxUploadSize(uploadProperty.getMaxFileSize().toBytes())
                .withUploadExpirationPeriod(uploadProperty.getUploadExpirationPeriod().toMillis());
    }
}
