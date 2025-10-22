package com.github.klawru.utill;

import lombok.Cleanup;
import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import org.apache.commons.io.input.BoundedInputStream;
import org.eclipse.collections.api.tuple.Pair;
import org.eclipse.collections.impl.tuple.Tuples;
import org.jclouds.blobstore.domain.Blob;
import org.jetbrains.annotations.NotNull;
import org.springframework.util.ResourceUtils;
import org.springframework.util.unit.DataSize;

import java.io.*;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.ReadableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.DigestOutputStream;
import java.security.MessageDigest;

@UtilityClass
public class FileUtil {

    public static byte[] readFile(String path) throws IOException {
        return Files.readAllBytes(getFileFromResource(path).toPath());
    }

    public static @NotNull File getFileFromResource(String path) throws FileNotFoundException {
        return ResourceUtils.getFile("classpath:" + path);
    }

    public static DigestInputStream randomInputStream(long size, boolean binaryData) {
        return getSha512InputStream(new BoundedInputStream(new RandomInfinityInputStream(binaryData), size));
    }

    @SneakyThrows
    public static Pair<ReadableByteChannel, MessageDigest> randomChannel(long size, boolean binaryData) {
        InputStream inputStream = new BoundedInputStream(new RandomInfinityInputStream(binaryData), size);
        MessageDigest md = getMessageDigestSha512();
        inputStream = new DigestInputStream(inputStream, md);
        return Tuples.pair(Channels.newChannel(inputStream), md);
    }

    @SneakyThrows
    private static MessageDigest getMessageDigestSha512() {
        return MessageDigest.getInstance("SHA-512");
    }

    @SneakyThrows
    public static byte[] downloadForSha512(Blob blob) {
        @Cleanup
        InputStream inputStream = blob.getPayload().openStream();
        return calcSha512(inputStream);
    }

    public static byte[] calcSha512(InputStream inputStream) throws IOException {
        try (DigestOutputStream digestOutputStream = getSha512OutputStream()) {
            inputStream.transferTo(digestOutputStream);
            return digestOutputStream.getMessageDigest().digest();
        }
    }


    public static DigestInputStream getSha512InputStream(InputStream inputStream) {
        MessageDigest algorithm = getMessageDigestSha512();
        return new DigestInputStream(inputStream, algorithm);
    }


    public static DigestOutputStream getSha512OutputStream() {
        MessageDigest algorithm = getMessageDigestSha512();
        return new DigestOutputStream(OutputStream.nullOutputStream(), algorithm);
    }

    public static DigestInputStream createInputStreamWithSha512(DataSize size) {
        return randomInputStream(size.toBytes(), true);
    }

    public static Pair<File, byte[]> createTestFileWithSha512(DataSize size) throws IOException {
        Path tempFilePath = Files.createTempFile("test", ".tmp");
        File file = tempFilePath.toFile();
        file.deleteOnExit();
        @Cleanup
        FileChannel randomFile = (FileChannel) Files.newByteChannel(tempFilePath, StandardOpenOption.WRITE);
        Pair<ReadableByteChannel, MessageDigest> channelWithSha512 = randomChannel(size.toBytes(), true);
        randomFile.transferFrom(channelWithSha512.getOne(), 0, Long.MAX_VALUE);
        randomFile.close();
        return Tuples.pair(file, channelWithSha512.getTwo().digest());
    }


}
