package com.example.viewer;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Shared I/O layer:
 * - read bytes from URI
 * - read bytes from filesDir .dat
 * - download encrypted .dat
 * - save bytes
 * - decrypt via CryptoProvider
 */
public class DocumentRepository {

    private final Context appContext;
    private final CryptoProvider cryptoProvider;

    public DocumentRepository(Context appContext, CryptoProvider cryptoProvider) {
        this.appContext = appContext.getApplicationContext();
        this.cryptoProvider = cryptoProvider;
    }

    public byte[] readAllBytesFromUri(Uri uri) throws Exception {
        try (InputStream is = appContext.getContentResolver().openInputStream(uri)) {
            if (is == null) throw new IllegalStateException("InputStream is null: " + uri);
            return StreamUtils.readAllBytes(is);
        }
    }

    public byte[] readAllBytesFromFile(File file) throws Exception {
        try (InputStream is = StreamUtils.openFileInputStream(file)) {
            return StreamUtils.readAllBytes(is);
        }
    }

    public byte[] decrypt(byte[] encryptedBytes) throws Exception {
        return cryptoProvider.decrypt(encryptedBytes);
    }

    public File getDatFile(String datRelativePath) {
        if (datRelativePath == null || datRelativePath.trim().isEmpty()) {
            throw new IllegalArgumentException("datRelativePath is empty");
        }
        return new File(appContext.getFilesDir(), datRelativePath);
    }

    public void ensureParentDir(File file) throws Exception {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            boolean ok = parent.mkdirs();
            if (!ok) throw new IllegalStateException("Failed to create dir: " + parent.getAbsolutePath());
        }
    }

    public void saveBytes(File file, byte[] bytes) throws Exception {
        ensureParentDir(file);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(bytes);
            fos.flush();
        }
    }

    public byte[] downloadBytes(String urlString) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setRequestMethod("GET");

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("HTTP " + code);
            }

            try (InputStream is = conn.getInputStream()) {
                return StreamUtils.readAllBytes(is);
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
