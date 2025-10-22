package com.github.klawru.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.desair.tus.server.TusFileUploadService;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Slf4j
@Service
@RequiredArgsConstructor
public class TusUploadService {
    private final TusFileUploadService tusFileUploadService;

    public void processUpload(HttpServletRequest servletRequest, HttpServletResponse servletResponse) throws IOException {
        tusFileUploadService.process(servletRequest, servletResponse);

        servletResponse.addHeader("Access-Control-Expose-Headers","Location,Upload-Offset,Upload-Length");
    }
}
