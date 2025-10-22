package com.github.klawru.controller;

import com.github.klawru.exception.WebException;
import com.github.klawru.service.S3UploadService;
import com.github.klawru.service.TusUploadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.fileupload2.core.FileItemInput;
import org.apache.commons.fileupload2.core.FileItemInputIterator;
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletFileUpload;
import org.jclouds.blobstore.domain.Blob;
import org.jclouds.blobstore.domain.BlobMetadata;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static com.github.klawru.utils.HttpUtils.ACCEPT_RANGES_HEADER_VALUE;
import static com.github.klawru.utils.HttpUtils.parseMediaType;
import static org.springframework.http.HttpHeaders.*;
import static org.springframework.http.HttpStatus.*;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.web.bind.annotation.RequestMethod.HEAD;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/files", produces = APPLICATION_JSON_VALUE)
public class FileController {
    private final S3UploadService s3UploadService;
    private final TusUploadService tusUploadService;
    private final JakartaServletFileUpload fileUpload;

    /**
     * Файл загружается сначала в память или файл до контроллера, и только потом в S3.
     */
    @PostMapping("/simple-upload")
    @ResponseStatus(CREATED)
    public String simpleFileUpload(@RequestParam("file") MultipartFile file) {
        String id = s3UploadService.store(file);
        log.info("id={}| File {} uploaded", id, file.getOriginalFilename());
        return id;
    }

    @PostMapping("/apache-upload")
    @ResponseStatus(CREATED)
    public String apacheFileUpload(HttpServletRequest request) throws IOException {
        if (!JakartaServletFileUpload.isMultipartContent(request)) {
            throw new MultipartException("Current request is not a multipart request");
        }
        FileItemInputIterator itemIterator = fileUpload.getItemIterator(request);

        Optional<String> id = Optional.empty();
        while (itemIterator.hasNext()) {
            FileItemInput item = itemIterator.next();
            if (id.isPresent())
                throw new MultipartException("Multiple files not allowed");
            if (item.isFormField()) {
                throw new MultipartException("Form fields are not supported");
            }
            if (!Objects.equals(item.getFieldName(), "file")) {
                throw new MultipartException("File part not found");
            }

            String fileId = s3UploadService.store(item);
            id = Optional.of(fileId);
            log.info("id={}| File uploaded", fileId);
        }
        if (id.isEmpty()) {
            throw new MultipartException("File part not found");
        } else
            return id.get();
    }

    @RequestMapping(value = {"/tus-upload", "/tus-upload/**"}, method = {RequestMethod.POST, RequestMethod.PATCH, HEAD,
            RequestMethod.DELETE, RequestMethod.OPTIONS, RequestMethod.GET})
    public void tusFileUpload(final HttpServletRequest servletRequest, final HttpServletResponse servletResponse) throws IOException {
        try {
            tusUploadService.processUpload(servletRequest, servletResponse);
        } catch (RuntimeException | IOException e) {
            log.error("Error during tus upload processing", e);
            throw e;
        }
    }

    @RequestMapping(method = HEAD, path = "/download/{fileId}")
    public ResponseEntity<StreamingResponseBody> headDownload(@PathVariable UUID fileId,
                                                              @RequestHeader(value = RANGE, required = false)
                                                              Optional<HttpRange> range,
                                                              @RequestHeader(value = IF_MATCH, required = false)
                                                              Optional<ETag> ifMathHeader,
                                                              @RequestHeader(value = IF_NONE_MATCH, required = false)
                                                              Optional<ETag> noneMatchHeader,
                                                              @RequestHeader(value = IF_MODIFIED_SINCE, required = false)
                                                              Optional<Instant> ifModifiedSinceHeader,
                                                              @RequestHeader(value = IF_UNMODIFIED_SINCE, required = false)
                                                              Optional<Instant> ifUnmodifiedSinceHeader) {
        Optional<BlobMetadata> optionalFileMetadata = s3UploadService.metadata(fileId);
        if (optionalFileMetadata.isEmpty())
            throw new WebException(HttpStatus.NOT_FOUND, "File not found");
        BlobMetadata blobMetadata = optionalFileMetadata.get();
        verifyObjectMatching(ifMathHeader, noneMatchHeader, ifModifiedSinceHeader, ifUnmodifiedSinceHeader, blobMetadata);

        return ResponseEntity.ok()
                .eTag(blobMetadata.getETag())
                .header(HttpHeaders.ACCEPT_RANGES, ACCEPT_RANGES_HEADER_VALUE)
                .lastModified(blobMetadata.getLastModified().toInstant())
                .contentLength(blobMetadata.getSize())
                .contentType(parseMediaType(blobMetadata.getContentMetadata().getContentType()))
                .build();
    }

    @GetMapping("/download/{fileId}")
    public ResponseEntity<StreamingResponseBody> getDownload(@PathVariable UUID fileId,
                                                             @RequestHeader(value = RANGE, required = false)
                                                             Optional<HttpRange> range,
                                                             @RequestHeader(value = IF_MATCH, required = false)
                                                             Optional<ETag> ifMathHeader,
                                                             @RequestHeader(value = IF_NONE_MATCH, required = false)
                                                             Optional<ETag> noneMatchHeader,
                                                             @RequestHeader(value = IF_MODIFIED_SINCE, required = false)
                                                             Optional<Instant> ifModifiedSinceHeader,
                                                             @RequestHeader(value = IF_UNMODIFIED_SINCE, required = false)
                                                             Optional<Instant> ifUnmodifiedSinceHeader) {
        Optional<BlobMetadata> optionalFileMetadata = s3UploadService.metadata(fileId);
        if (optionalFileMetadata.isEmpty())
            throw new WebException(HttpStatus.NOT_FOUND, "File not found");
        BlobMetadata blobMetadata = optionalFileMetadata.get();
        verifyObjectMatching(ifMathHeader, noneMatchHeader, ifModifiedSinceHeader, ifUnmodifiedSinceHeader, blobMetadata);
        if (range.isPresent()) {
            return getFileStreamResponseWithRange(fileId, range.get(), blobMetadata);
        }
        return getFileStreamResponse(fileId, blobMetadata);
    }

    private ResponseEntity<StreamingResponseBody> getFileStreamResponse(UUID fileId, BlobMetadata blobMetadata) {
        return ResponseEntity
                .ok()
                .eTag(blobMetadata.getETag())
                .header(HttpHeaders.ACCEPT_RANGES, ACCEPT_RANGES_HEADER_VALUE)
                .lastModified(blobMetadata.getLastModified().toInstant())
                .contentLength(blobMetadata.getSize())
                .contentType(parseMediaType(blobMetadata.getContentMetadata().getContentType()))
                .header(CONTENT_DISPOSITION, blobMetadata.getContentMetadata().getContentDisposition())
                .body(outputStream -> {
                    Blob blob = s3UploadService.download(fileId)
                            .orElseThrow(() -> new WebException(HttpStatus.NOT_FOUND, "File not found"));
                    try (InputStream is = blob.getPayload().openStream()) {
                        is.transferTo(outputStream);
                    }
                });
    }


    private ResponseEntity<StreamingResponseBody> getFileStreamResponseWithRange(UUID fileId, HttpRange range, BlobMetadata metadata) {
        Long fileSize = metadata.getSize();
        var bytesToRead = Math.min(fileSize - 1, range.getRangeEnd(fileSize)) - range.getRangeStart(fileSize) + 1;
        if (bytesToRead < 0 || fileSize < range.getRangeStart(fileSize)) {
            return ResponseEntity.status(REQUESTED_RANGE_NOT_SATISFIABLE.value()).build();
        }

        return ResponseEntity
                .status(PARTIAL_CONTENT.value())
                .header(HttpHeaders.ACCEPT_RANGES, ACCEPT_RANGES_HEADER_VALUE)
                .header(HttpHeaders.CONTENT_RANGE,
                        String.format("bytes %s-%s/%s", range.getRangeStart(fileSize), bytesToRead + range.getRangeStart(fileSize) - 1, fileSize))
                .eTag(metadata.getETag())
                .contentType(parseMediaType(metadata.getContentMetadata().getContentType()))
                .lastModified(metadata.getLastModified().toInstant())
                .contentLength(bytesToRead)
                .body(mapToStreamingBody(fileId, range, metadata)
                );
    }

    private StreamingResponseBody mapToStreamingBody(UUID fileId, HttpRange range, BlobMetadata metadata) {
        return outputStream -> {
            Blob blob = s3UploadService.downloadRange(fileId, range, metadata)
                    .orElseThrow(() -> new WebException(HttpStatus.NOT_FOUND, "File not found"));
            try (var is = blob.getPayload().openStream()) {
                is.transferTo(outputStream);
            }
        };
    }

    public void verifyObjectMatching(
            Optional<ETag> ifMatchHeader,
            Optional<ETag> noneMatchHeader,
            Optional<Instant> ifModifiedSinceHeader,
            Optional<Instant> ifUnmodifiedSinceHeader,
            BlobMetadata blobMetadata) {
        ETag eTag = ETag.parse(blobMetadata.getETag()).getFirst();
        Instant lastModified = blobMetadata.getLastModified().toInstant();
        if (ifModifiedSinceHeader.isPresent()) {
            Instant ifModifiedSince = ifModifiedSinceHeader.get();
            if (ifModifiedSince.isAfter(lastModified)) {
                log.debug("id={}| Object not modified since {}", blobMetadata.getName(), ifModifiedSince);
                throw new WebException(NOT_MODIFIED, "Object not modified since " + lastModified);
            }
        }

        if (ifMatchHeader.isPresent()) {
            ETag eTagMath = ifMatchHeader.get();
            if (eTagMath.isWildcard() || eTagMath.compare(eTag, false)) {
                //request cares only that the object exists or that the etag matches.
                log.debug("id={}, Object match by eTag {}", blobMetadata.getName(), eTagMath);
                return;
            } else if (!eTagMath.compare(eTag, false)) {
                log.debug("Object {} does not match etag {}", blobMetadata.getName(), eTag);
                throw new WebException(PRECONDITION_FAILED, "Object does not match etag " + eTagMath);
            }
        }

        if (ifUnmodifiedSinceHeader.isPresent()) {
            Instant ifUnmodifiedSince = ifUnmodifiedSinceHeader.get();
            if (ifUnmodifiedSince.isBefore(lastModified)) {
                log.debug("id={}| Object modified since {}", blobMetadata.getName(), ifUnmodifiedSince);
                throw new WebException(PRECONDITION_FAILED, "Object modified since " + lastModified);
            }
        }

        if (noneMatchHeader.isPresent()) {
            ETag eTagNoneMatch = noneMatchHeader.get();
            if (eTagNoneMatch.isWildcard() || eTagNoneMatch.compare(eTag, false)) {
                //request cares only that the object etag does not match.
                log.debug("id={}| Object is equal match {}!={}", blobMetadata.getName(), eTagNoneMatch, eTag);
                throw new WebException(NOT_MODIFIED, "Object is equal match " + eTagNoneMatch);
            }
        }
    }

}
