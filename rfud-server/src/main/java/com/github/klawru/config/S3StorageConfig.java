package com.github.klawru.config;

import com.github.klawru.config.properties.S3StorageProperties;
import com.google.common.collect.ImmutableSet;
import org.jclouds.ContextBuilder;
import org.jclouds.logging.slf4j.config.SLF4JLoggingModule;
import org.jclouds.s3.S3Client;
import org.jclouds.s3.blobstore.S3BlobStore;
import org.jclouds.s3.blobstore.S3BlobStoreContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.s3.internal.signing.S3SigningUtils;

import java.util.Properties;

import static org.jclouds.Constants.PROPERTY_ENDPOINT;

@Configuration
public class S3StorageConfig {

    @Bean
    S3BlobStoreContext blobStoreContext(S3StorageProperties storageProperties) {
        Properties override = new Properties();
        override.setProperty(PROPERTY_ENDPOINT, storageProperties.getEndpoint());
        ImmutableSet<SLF4JLoggingModule> modules = ImmutableSet.of(new SLF4JLoggingModule());
        return ContextBuilder.newBuilder(storageProperties.getApiProvider())
                .endpoint(storageProperties.getEndpoint())
                .credentials(storageProperties.getIdentity(), storageProperties.getCredential())
                .modules(modules)
                .overrides(override)
                .buildView(S3BlobStoreContext.class);
    }

    @Bean
    S3BlobStore blobStore(S3BlobStoreContext blobStoreContext) {
        return blobStoreContext.getBlobStore();
    }

    @Bean
    S3Client s3Client(S3BlobStoreContext blobStoreContext) {
        return blobStoreContext.unwrapApi(S3Client.class);
    }


}
