package com.github.klawru.config.properties;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@Data
@Validated
@ConfigurationProperties(prefix = "app.s3.web")
public class WebProperty {
    /**
     * Max file size for upload
     */
    @NotNull
    private URI basePathProblem = URI.create("https://example.org/exceptions/");
}
