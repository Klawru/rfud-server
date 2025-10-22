package com.github.klawru.utill;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.RandomUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@RequiredArgsConstructor
public class RandomInfinityInputStream extends InputStream {
    private final boolean binaryData;

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        byte[] bytes;
        if (binaryData) {
            bytes = RandomUtils.insecure().randomBytes(len);
        } else {
            bytes = RandomStringUtils.insecure().nextAscii(len).getBytes(StandardCharsets.UTF_8);
        }
        System.arraycopy(bytes, 0, b, off, len);
        return len;
    }

    @Override
    public int read() throws IOException {
        if (binaryData) {
            return RandomUtils.insecure().randomInt(0, 255);
        } else {
            return RandomStringUtils.insecure().nextAscii(1).charAt(0);
        }
    }
}