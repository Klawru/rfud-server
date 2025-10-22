package com.github.klawru.utils;

import lombok.experimental.UtilityClass;
import me.desair.tus.server.core.validation.ContentLengthValidator;
import org.apache.hc.core5.http.impl.io.ContentLengthInputStream;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartException;

@UtilityClass
public class HttpUtils {
    public static final String ACCEPT_RANGES_HEADER_VALUE = "bytes";


    public static MediaType parseMediaType(String contentType) {
        try {
            return MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    public static long parseContentLength(String header) {
        try {
            return Long.parseLong(header);
        } catch (NumberFormatException e) {
            throw new MultipartException("Invalid Content-Length: " + header);
        }
    }
}
