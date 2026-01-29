package com.example.viewer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

public final class StreamUtils {
    private StreamUtils() {}

    public static byte[] readAllBytes(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16 * 1024];
        int read;
        while ((read = is.read(buf)) != -1) {
            bos.write(buf, 0, read);
        }
        return bos.toByteArray();
    }

    public static InputStream openFileInputStream(File file) throws Exception {
        if (!file.exists()) throw new IllegalStateException("File not found: " + file.getAbsolutePath());
        return new FileInputStream(file);
    }
}
