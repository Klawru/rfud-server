package com.github.klawru.config.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties(prefix = "app.s3.storage")
public class S3StorageProperties {
    @NotNull
    private String apiProvider = "s3";
    @NotNull
    private String endpoint;
    @NotNull
    private String identity;
    @NotNull
    private String credential;

}
