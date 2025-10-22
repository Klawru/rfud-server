package com.github.klawru.controller;

import com.github.klawru.AbstractIntegrationTest;
import io.tus.java.client.ProtocolException;
import io.tus.java.client.TusUpload;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import me.desair.tus.server.upload.UploadId;
import me.desair.tus.server.upload.UploadIdFactory;
import me.desair.tus.server.upload.s3.S3StoreHelper;
import org.eclipse.collections.api.tuple.Pair;
import org.jclouds.blobstore.domain.Blob;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.util.unit.DataSize;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URL;

import static com.github.klawru.utill.FileUtil.*;
import static com.github.klawru.utill.TusClientHelper.uploadFile;
import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
class TusFileUploadTest extends AbstractIntegrationTest {
    @LocalServerPort
    int randomServerPort;
    @Autowired
    private UploadIdFactory idFactory;
    @Autowired
    private S3StoreHelper storeHelper;

    /**
     * @see FileController#tusFileUpload(HttpServletRequest, HttpServletResponse)
     */
    @Test
    @SneakyThrows
    void upload() {
        String serverUrl = "http://localhost:" + randomServerPort;
        URL tusUploadUrl = URI.create("http://localhost:" + randomServerPort + "/api/v1/files/tus-upload").toURL();

        DataSize fileSize = DataSize.ofMegabytes(165);
        Pair<File, byte[]> file = createTestFileWithSha512(fileSize);
        final TusUpload upload = new TusUpload(file.getOne());
        //When
        String url = uploadFile(tusUploadUrl, upload);
        //Then
        UploadId uploadId = idFactory.readUploadIdFromUri(url.substring(serverUrl.length()));
        Blob blob = storeHelper.getFiledBlob(uploadId);
        assertThat(blob).isNotNull();
        assertThat(blob.getMetadata().getContentMetadata().getContentLength())
                .isEqualTo(fileSize.toBytes());
        byte[] sha512 = downloadForSha512(blob);
        assertThat(sha512).isEqualTo(file.getTwo());
    }


}
