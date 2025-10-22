package com.github.klawru.utils;

import java.io.IOException;
import java.io.InputStream;

@FunctionalInterface
public interface SupplierIO {

    /**
     * Retrieves an InputStream while allowing for checked IOExceptions to be thrown.
     *
     * @return an InputStream that can be used for reading data
     * @throws IOException if an I/O error occurs during retrieval of the InputStream
     */
    InputStream get() throws IOException;
}