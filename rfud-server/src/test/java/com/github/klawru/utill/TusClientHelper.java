package com.github.klawru.utill;

import io.tus.java.client.ProtocolException;
import io.tus.java.client.TusClient;
import io.tus.java.client.TusURLMemoryStore;
import io.tus.java.client.TusUpload;
import io.tus.java.client.TusUploader;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URL;

@Slf4j
public class TusClientHelper {
    /**
     * Uploads a file using the Tus protocol to the specified server URL.
     * Handles file transfer in chunks and supports resuming uploads if interrupted.
     */
    public static String uploadFile(URL tusUploadUrl, TusUpload upload) throws ProtocolException, IOException {
        // Create a new TusClient instance
        TusClient client = new TusClient();
        client.setUploadCreationURL(tusUploadUrl);
        // Enable resumable uploads by storing the upload URL in memory
        client.enableResuming(new TusURLMemoryStore());

        TusUploader uploader = client.resumeOrCreateUpload(upload);
        System.out.println("Starting upload...");
        upload(client, upload);

        log.info("Upload finished.");
        String url = uploader.getUploadURL().toString();
        log.info("Upload available at: {}", url);
        return url;
    }

    private static void upload(TusClient client, TusUpload upload) throws ProtocolException, IOException {
        TusUploader uploader = client.resumeOrCreateUpload(upload);
        uploader.setChunkSize(10000);

        double previous = 0;
        do {
            long totalBytes = upload.getSize();
            long bytesUploaded = uploader.getOffset();
            double progress = (double) bytesUploaded / totalBytes * 100;

            if (previous + 20 < progress) {
                log.info("Upload at %06.2f%%".formatted(progress));
                previous = progress;
            }
        } while (uploader.uploadChunk() > -1);

        uploader.finish();

        log.info("Upload available at: %s", uploader.getUploadURL().toString());
    }
}
