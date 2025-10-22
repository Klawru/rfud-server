package com.github.klawru.service.mapper;

import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpRange;

import java.util.List;

public class HttpRangeHeaderConverter implements Converter<String, HttpRange> {
    @Override
    public HttpRange convert(String source) {
        List<HttpRange> httpRanges = HttpRange.parseRanges(source);
        if (httpRanges.isEmpty())
            return null;
        else
            return httpRanges.getFirst();
    }
}
