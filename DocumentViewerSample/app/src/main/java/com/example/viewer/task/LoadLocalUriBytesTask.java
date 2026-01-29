package com.example.viewer.task;

import android.net.Uri;
import android.os.AsyncTask;

import com.example.viewer.DocumentRepository;

import java.lang.ref.WeakReference;

/**
 * Pattern ①: read bytes from URI asynchronously.
 */
public class LoadLocalUriBytesTask extends AsyncTask<Void, Void, LoadLocalUriBytesTask.Result> {

    public interface Callback {
        void onLocalUriLoaded(byte[] bytes);
        void onLocalUriLoadError(Exception e);
    }

    public static class Result {
        public final byte[] bytes;
        public final Exception error;
        public Result(byte[] bytes, Exception error) { this.bytes = bytes; this.error = error; }
    }

    private final WeakReference<Callback> callbackRef;
    private final DocumentRepository repo;
    private final Uri uri;

    public LoadLocalUriBytesTask(Callback callback, DocumentRepository repo, Uri uri) {
        this.callbackRef = new WeakReference<>(callback);
        this.repo = repo;
        this.uri = uri;
    }

    @Override
    protected Result doInBackground(Void... voids) {
        try {
            return new Result(repo.readAllBytesFromUri(uri), null);
        } catch (Exception e) {
            return new Result(null, e);
        }
    }

    @Override
    protected void onPostExecute(Result result) {
        Callback cb = callbackRef.get();
        if (cb == null) return;
        if (result.error != null) cb.onLocalUriLoadError(result.error);
        else cb.onLocalUriLoaded(result.bytes);
    }
}
