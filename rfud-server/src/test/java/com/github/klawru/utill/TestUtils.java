package com.github.klawru.utill;

import lombok.experimental.UtilityClass;
import org.apache.hc.core5.net.URIBuilder;

import java.net.URISyntaxException;
import java.net.UnknownHostException;

@UtilityClass
public class TestUtils {

    public static URIBuilder createLocalhostUri(int randomServerPort) throws UnknownHostException {
        return URIBuilder.localhost().setPort(randomServerPort)
                .setScheme("http");
    }
}
