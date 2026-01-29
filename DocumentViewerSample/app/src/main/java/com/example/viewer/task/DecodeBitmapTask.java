package com.example.viewer.task;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;

import java.lang.ref.WeakReference;

/**
 * Requirement: Convert bytes -> Bitmap using AsyncTask.
 */
public class DecodeBitmapTask extends AsyncTask<byte[], Void, DecodeBitmapTask.Result> {

    public interface Callback {
        void onBitmapDecoded(Bitmap bitmap);
        void onBitmapDecodeError(Exception e);
    }

    public static class Result {
        public final Bitmap bitmap;
        public final Exception error;
        public Result(Bitmap bitmap, Exception error) { this.bitmap = bitmap; this.error = error; }
    }

    private final WeakReference<Callback> callbackRef;
    private final int maxEdgePx;

    public DecodeBitmapTask(Callback callback, int maxEdgePx) {
        this.callbackRef = new WeakReference<>(callback);
        this.maxEdgePx = maxEdgePx;
    }

    @Override
    protected Result doInBackground(byte[]... params) {
        try {
            byte[] bytes = params[0];

            // bounds
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);

            // inSampleSize: keep long edge <= maxEdgePx
            opts.inSampleSize = calcInSampleSize(opts.outWidth, opts.outHeight, maxEdgePx);
            opts.inJustDecodeBounds = false;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;

            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
            if (bmp == null) throw new IllegalStateException("Bitmap decode failed");
            return new Result(bmp, null);
        } catch (Exception e) {
            return new Result(null, e);
        }
    }

    @Override
    protected void onPostExecute(Result result) {
        Callback cb = callbackRef.get();
        if (cb == null) return;
        if (result.error != null) cb.onBitmapDecodeError(result.error);
        else cb.onBitmapDecoded(result.bitmap);
    }

    private int calcInSampleSize(int w, int h, int maxEdge) {
        int inSampleSize = 1;
        int longEdge = Math.max(w, h);
        while (longEdge / inSampleSize > maxEdge) {
            inSampleSize *= 2;
        }
        return Math.max(1, inSampleSize);
    }
}
