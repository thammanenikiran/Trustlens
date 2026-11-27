package com.trustlens.util;

import org.springframework.core.io.ByteArrayResource;

public class NamedByteArrayResource extends ByteArrayResource {
    private final String filename;

    public NamedByteArrayResource(byte[] byteArray, String filename) {
        super(byteArray);
        this.filename = (filename != null && !filename.isBlank()) ? filename : "file";
    }

    @Override
    public String getFilename() {
        return this.filename;
    }
}
