package com.github.klawru.controller;

import com.github.klawru.AbstractIntegrationTest;
import com.github.klawru.utill.FileUtil;
import com.github.klawru.utill.InputStreamSizedResources;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.entity.mime.FormBodyPart;
import org.apache.hc.client5.http.entity.mime.FormBodyPartBuilder;
import org.apache.hc.client5.http.entity.mime.InputStreamBody;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;
import org.eclipse.collections.api.tuple.Pair;
import org.eclipse.collections.impl.tuple.Tuples;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.util.unit.DataSize;
import org.springframework.web.reactive.function.BodyInserters;
import reactor.core.publisher.Flux;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.security.DigestInputStream;
import java.security.DigestOutputStream;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.github.klawru.utill.FileUtil.*;
import static com.github.klawru.utill.TestUtils.createLocalhostUri;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.PARTIAL_CONTENT;

@Slf4j
class FileControllerTest extends AbstractIntegrationTest {
    @Autowired
    WebTestClient webTestClient;
    @Autowired
    CloseableHttpClient httpClient;
    @LocalServerPort
    int randomServerPort;

    Pair<String, byte[]> testFileId;

    @BeforeEach
    void setUp() throws IOException {
        File numbers = getFileFromResource("test-file/numbers.txt");
        DigestInputStream sha512InputStream = getSha512InputStream(Files.newInputStream(numbers.toPath()));
        var resources = new InputStreamSizedResources(sha512InputStream, numbers.length());
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", resources, MediaType.TEXT_PLAIN)
                .filename("C:/temp/numbers.txt");
        String fileId = uploadFile(builder);
        testFileId = Tuples.pair(fileId, sha512InputStream.getMessageDigest().digest());
    }

    /**
     * @see FileController#apacheFileUpload(HttpServletRequest)
     */
    @Test
    void uploadDownloadBigFile() throws IOException, URISyntaxException {
        DataSize fileSize = DataSize.ofMegabytes(200);
        DigestInputStream fileInputStream = createInputStreamWithSha512(fileSize);
        ClassicHttpRequest httpRequest = createMultipartRequest(fileInputStream, fileSize);
        //When
        String id = httpClient.execute(httpRequest, response -> {
            try (HttpEntity entity = response.getEntity()) {
                assertThat(response.getCode()).isEqualTo(CREATED.value());
                return EntityUtils.toString(entity);
            }
        });
        //Then
        assertThat(id).isNotBlank();
        log.info("Uploaded downloadFile id: {}", id);
        byte[] sha512Hash = downloadBigFile(id);

        assertThat(sha512Hash).
                isEqualTo(fileInputStream.getMessageDigest().digest());
    }

    private byte[] downloadBigFile(String id) throws URISyntaxException, IOException {
        URI fileUrl = createLocalhostUri(randomServerPort)
                .setPath("/api/v1/files/download/" + id)
                .build();
        ClassicHttpRequest httpGet = ClassicRequestBuilder.get(fileUrl)
                .build();
        return httpClient.execute(httpGet, response -> {
            try (HttpEntity entity = response.getEntity()) {
                assertThat(entity).isNotNull();
                DigestOutputStream sha512OutputStream = FileUtil.getSha512OutputStream();
                try (InputStream is = new BufferedInputStream(entity.getContent());) {
                    is.transferTo(sha512OutputStream);
                }
                return sha512OutputStream.getMessageDigest().digest();
            }
        });
    }

    private ClassicHttpRequest createMultipartRequest(DigestInputStream inputStream, DataSize fileSize)
            throws URISyntaxException, UnknownHostException {
        InputStreamBody fileBody = new InputStreamBody(inputStream,
                ContentType.APPLICATION_PDF,
                "C://temp/file_name.pdf",
                fileSize.toBytes());
        FormBodyPart bodyPart = FormBodyPartBuilder.create("file", fileBody)
                .addField(HttpHeaders.CONTENT_LENGTH, "" + fileSize.toBytes())
                .build();

        HttpEntity file = MultipartEntityBuilder.create()
                .addPart(bodyPart)
                .build();

        return ClassicRequestBuilder.post(createLocalhostUri(randomServerPort)
                        .setPath("/api/v1/files/apache-upload")
                        .build())
                .setEntity(file)
                .build();
    }


    /**
     * @see FileController#getDownload(UUID, Optional, Optional, Optional, Optional, Optional)
     */
    @Test
    void getDownload() throws IOException {
        Flux<DataBuffer> flux = webTestClient.get().uri("/api/v1/files/download/{fileId}", testFileId.getOne())
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("ETag", "\"0b27cc326af65054aaadfa5c3b9c80f1\"")
                .expectHeader().valueEquals("Accept-Ranges", "bytes")
                .expectHeader().exists("Last-Modified")
                .expectHeader().valueEquals("")
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_PLAIN)
                .expectHeader().contentLength(6004)
                .returnResult(DataBuffer.class)
                .getResponseBody();
        byte[] actualSha512 = calcSha512FromFluxBody(flux);
        assertThat(actualSha512)
                .isEqualTo(testFileId.getTwo());
    }

    private Pair<String, byte[]> uploadFile(DataSize fileSize) {
        FileMultipart result = getFileMultipart(fileSize);
        String id = uploadFile(result.getBuilder());
        return Tuples.pair(id, result.getSha512());
    }

    private @NotNull String uploadFile(MultipartBodyBuilder body) {
        String id = webTestClient.post().uri("/api/v1/files/apache-upload")
                .contentType(MediaType.APPLICATION_PDF)
                .body(BodyInserters.fromMultipartData(body.build()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class)
                .returnResult().getResponseBody();
        assertThat(id).isNotBlank();
        return id;
    }

    private static @NotNull FileControllerTest.FileMultipart getFileMultipart(DataSize fileSize) {
        var uploadedFile = createInputStreamWithSha512(fileSize);
        InputStreamResource fileSystemResource = new InputStreamSizedResources(uploadedFile, fileSize.toBytes());
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", fileSystemResource, MediaType.APPLICATION_PDF)
                .filename("C:/temp/file_name.pdf");
        return new FileMultipart(uploadedFile.getMessageDigest().digest(), builder);
    }

    @Value
    private static class FileMultipart {
        byte[] sha512;
        MultipartBodyBuilder builder;
    }


    /**
     * @see FileController#getDownload(UUID, Optional, Optional, Optional, Optional, Optional)
     */
    @Test
    void getDownloadWithRangeHeader() {
        var actual = webTestClient.get().uri("/api/v1/files/download/{fileId}", testFileId.getOne())
                .headers(httpHeaders -> httpHeaders.setRange(List.of(
                                HttpRange.createByteRange(60, 123)
                        ))
                )
                .exchange()
                .expectStatus().isEqualTo(PARTIAL_CONTENT)
                .expectHeader().valueEquals("Accept-Ranges", "bytes")
                .expectHeader().valueEquals("Content-Range", "bytes 60-123/6004")
                .expectHeader().valueEquals("ETag", "\"0b27cc326af65054aaadfa5c3b9c80f1\"")
                .expectHeader().exists("Last-Modified")
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_PLAIN)
                .expectHeader().contentLength(64)
                .expectBody(String.class)
                .returnResult().getResponseBody();
        assertThat(actual).isNotNull()
                .isEqualToIgnoringNewLines("1010\n1011\n1012\n1013\n1014\n1015\n1016\n1017\n1018\n1019\n1020");
    }

    private static byte[] calcSha512FromFluxBody(Flux<DataBuffer> flux) throws IOException {
        try (DigestOutputStream collector = FileUtil.getSha512OutputStream()) {
            DataBufferUtils.write(flux, collector)
                    .map(DataBufferUtils::release)
                    .then()
                    .block();
            return collector.getMessageDigest().digest();
        }
    }

}