package com.example.viewer;

import android.content.Context;
import android.net.Uri;
import android.webkit.MimeTypeMap;

public final class MimeTypeUtils {
    private MimeTypeUtils() {}

    public static DocumentViewerContract.DocType guessDocType(Context context, Uri uri) {
        String type = context.getContentResolver().getType(uri);
        if (type != null) {
            if (type.startsWith("image/")) return DocumentViewerContract.DocType.IMAGE;
            if ("application/pdf".equals(type)) return DocumentViewerContract.DocType.PDF;
        }

        // fallback: extension
        String ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString());
        if (ext != null) {
            ext = ext.toLowerCase();
            if ("png".equals(ext) || "jpg".equals(ext) || "jpeg".equals(ext)) return DocumentViewerContract.DocType.IMAGE;
            if ("pdf".equals(ext)) return DocumentViewerContract.DocType.PDF;
        }
        return DocumentViewerContract.DocType.UNKNOWN;
    }
}
