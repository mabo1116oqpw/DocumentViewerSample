package com.example.viewer.task;

import android.os.AsyncTask;

import com.example.viewer.DocumentRepository;

import java.io.File;
import java.lang.ref.WeakReference;

/**
 * Pattern ②/③: read encrypted .dat from internal storage and decrypt asynchronously.
 */
public class LoadEncryptedDatTask extends AsyncTask<Void, Void, LoadEncryptedDatTask.Result> {

    public interface Callback {
        void onDatDecrypted(byte[] plainBytes);
        void onDatDecryptError(Exception e);
    }

    public static class Result {
        public final byte[] plainBytes;
        public final Exception error;
        public Result(byte[] plainBytes, Exception error) { this.plainBytes = plainBytes; this.error = error; }
    }

    private final WeakReference<Callback> callbackRef;
    private final DocumentRepository repo;
    private final File datFile;

    public LoadEncryptedDatTask(Callback callback, DocumentRepository repo, File datFile) {
        this.callbackRef = new WeakReference<>(callback);
        this.repo = repo;
        this.datFile = datFile;
    }

    @Override
    protected Result doInBackground(Void... voids) {
        try {
            byte[] encrypted = repo.readAllBytesFromFile(datFile);
            byte[] plain = repo.decrypt(encrypted);
            return new Result(plain, null);
        } catch (Exception e) {
            return new Result(null, e);
        }
    }

    @Override
    protected void onPostExecute(Result result) {
        Callback cb = callbackRef.get();
        if (cb == null) return;
        if (result.error != null) cb.onDatDecryptError(result.error);
        else cb.onDatDecrypted(result.plainBytes);
    }
}
