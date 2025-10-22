package com.github.klawru.config.properties;

import jakarta.annotation.PostConstruct;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.temporal.ChronoUnit;

@Data
@Validated
@ConfigurationProperties(prefix = "app.s3.upload")
public final class UploadProperty {
    @NotNull
    private String bucketName;

    @NotNull
    private String objectPrefix = "tus";

    @NotNull
    private String tusPartFilePrefix = "tus-part";
    /**
     * Max file size for upload
     */
    @NotNull
    private DataSize maxFileSize = DataSize.ofGigabytes(1);

    /**
     * Preferred upload part size TUS to S3. Должен быть больше {@link #minimumS3MultipartPartSize}
     */
    @NotNull
    private DataSize preferredPartSize = DataSize.ofMegabytes(50);
    /**
     * Минимальный размер части в multipart загрузки в S3.
     * По умолчанию 5 МБ.
     */
    @NotNull
    public DataSize minimumS3MultipartPartSize = DataSize.ofMegabytes(5);

    /**
     * Время после которого загрузка будет прервана.
     */
    @NotNull
    @DurationUnit(ChronoUnit.SECONDS)
    private Duration uploadExpirationPeriod = Duration.ofHours(2);

    /**
     * Количество буферизованных частей TUS на диске перед передачей в S3.
     */
    @Positive
    private int maxBufferedPartsOnDisk = 5;

    /**
     * Максимальное количество частей в одной multipart загрузке.
     */
    private int maxMultipartParts = 10000;
}
