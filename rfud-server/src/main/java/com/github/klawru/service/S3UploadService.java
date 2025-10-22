package com.github.klawru.service;

import com.github.klawru.exception.WebException;
import com.github.klawru.utils.HttpUtils;
import com.github.klawru.utils.SupplierIO;
import jakarta.annotation.Nullable;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.desair.tus.server.upload.s3.S3StoreHelper;
import org.apache.commons.fileupload2.core.FileItemInput;
import org.apache.commons.io.FilenameUtils;
import org.jclouds.blobstore.domain.Blob;
import org.jclouds.blobstore.domain.BlobMetadata;
import org.jclouds.blobstore.options.GetOptions;
import org.jclouds.io.Payloads;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.UUID;

import static org.jclouds.blobstore.options.GetOptions.Builder.range;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;


@Slf4j
@Service
@RequiredArgsConstructor
public class S3UploadService {
    private final S3StoreHelper blobStore;

    public Optional<Blob> download(UUID fileId) {
        Blob blob = getBlob(fileId);
        if (blob == null)
            return Optional.empty();
        return Optional.of(blob);
    }

    public Optional<Blob> downloadRange(UUID fileId, HttpRange range, BlobMetadata metadata) {
        Blob blob = getBlob(fileId, range, metadata);
        if (blob == null)
            return Optional.empty();
        return Optional.of(blob);
    }

    @Nullable
    private Blob getBlob(UUID fileId, HttpRange httpRange, BlobMetadata blobMetadata) {
        return blobStore.getFiledBlob(fileId.toString(), range(httpRange.getRangeStart(blobMetadata.getSize()), httpRange.getRangeEnd(blobMetadata.getSize())));
    }

    @Nullable
    private Blob getBlob(UUID fileId) {
        return blobStore.getFiledBlob(fileId.toString(), GetOptions.NONE);
    }

    @Nullable
    private BlobMetadata getBlobMetadata(UUID fileId) {
        return blobStore.getFileMetadata(fileId.toString());
    }


    public String store(FileItemInput item) {
        String header = item.getHeaders().getHeader(HttpHeaders.CONTENT_LENGTH);
        long partSize = HttpUtils.parseContentLength(header);
        return store(item::getInputStream, item.getName(), item.getContentType(), partSize);
    }

    public String store(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        String contentType = file.getContentType();
        long size = file.getSize();
        SupplierIO inputStream = file::getInputStream;

        return store(inputStream, fileName, contentType, size);
    }

    private String store(SupplierIO inputStreamSupplier, String fileName, String contentType, long size) {
        if (size == 0)
            throw new WebException(BAD_REQUEST, "ContentLength must be set, streaming not supported");
        fileName = FilenameUtils.getName(fileName);
        if (fileName == null)
            throw new WebException(BAD_REQUEST, "Filename must be set");
        try (InputStream is = inputStreamSupplier.get()) {
            return blobStore.uploadFile(fileName, contentType, size, Payloads.newPayload(is));
        } catch (IOException e) {
            throw new WebException(INTERNAL_SERVER_ERROR, "Failed to store file.", e);
        }
    }


    @PostConstruct
    void init() {
        blobStore.createS3Container();
    }

    public Optional<BlobMetadata> metadata(UUID fileId) {
        return Optional.ofNullable(blobStore.getFileMetadata(fileId.toString()));
    }
}
