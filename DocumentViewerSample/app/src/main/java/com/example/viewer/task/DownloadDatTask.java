package com.example.viewer.task;

import android.os.AsyncTask;

import com.example.viewer.DocumentRepository;

import java.io.File;
import java.lang.ref.WeakReference;

/**
 * Pattern ③: download encrypted .dat and save into internal storage asynchronously.
 */
public class DownloadDatTask extends AsyncTask<Void, Void, DownloadDatTask.Result> {

    public interface Callback {
        void onDatDownloaded(File savedFile);
        void onDatDownloadError(Exception e);
    }

    public static class Result {
        public final File file;
        public final Exception error;
        public Result(File file, Exception error) { this.file = file; this.error = error; }
    }

    private final WeakReference<Callback> callbackRef;
    private final DocumentRepository repo;
    private final String url;
    private final File targetFile;

    public DownloadDatTask(Callback callback, DocumentRepository repo, String url, File targetFile) {
        this.callbackRef = new WeakReference<>(callback);
        this.repo = repo;
        this.url = url;
        this.targetFile = targetFile;
    }

    @Override
    protected Result doInBackground(Void... voids) {
        try {
            byte[] downloaded = repo.downloadBytes(url); // encrypted .dat bytes
            repo.saveBytes(targetFile, downloaded);
            return new Result(targetFile, null);
        } catch (Exception e) {
            return new Result(null, e);
        }
    }

    @Override
    protected void onPostExecute(Result result) {
        Callback cb = callbackRef.get();
        if (cb == null) return;
        if (result.error != null) cb.onDatDownloadError(result.error);
        else cb.onDatDownloaded(result.file);
    }
}
