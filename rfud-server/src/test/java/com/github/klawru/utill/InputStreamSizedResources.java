package com.github.klawru.utill;

import org.springframework.core.io.InputStreamResource;
import org.springframework.util.unit.DataSize;

import java.io.IOException;
import java.security.DigestInputStream;

public class InputStreamSizedResources extends InputStreamResource {
    private final long fileSize;

    public InputStreamSizedResources(DigestInputStream uploadedFile, long fileSize) {
        super(uploadedFile);
        this.fileSize = fileSize;
    }

    @Override
    public long contentLength() throws IOException {
        return fileSize;
    }
}
