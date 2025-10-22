package com.github.klawru.config;

import com.github.klawru.config.properties.UploadProperty;
import com.github.klawru.service.mapper.HttpRangeHeaderConverter;
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletFileUpload;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.springframework.boot.autoconfigure.web.servlet.MultipartProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.util.unit.DataSize;
import org.springframework.web.context.WebApplicationContext;

@Configuration
@EnableConfigurationProperties(MultipartProperties.class)
public class WebConfig {

    @Bean
    HttpRangeHeaderConverter httpRangeHeaderConverter() {
        return new HttpRangeHeaderConverter();
    }

    @Bean
    @Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
    JakartaServletFileUpload upload(UploadProperty property) {
        long oneMegabyte = DataSize.ofMegabytes(1).toBytes();
        JakartaServletFileUpload<?, ?> fileUpload = new JakartaServletFileUpload<>();
        fileUpload.setFileSizeMax(property.getMaxFileSize().toBytes());
        fileUpload.setFileCountMax(1);
        fileUpload.setSizeMax(property.getMaxFileSize().toBytes() + oneMegabyte);
        return fileUpload;
    }

    @Bean
    CloseableHttpClient httpclient() {
        return HttpClients.createDefault();
    }

}
