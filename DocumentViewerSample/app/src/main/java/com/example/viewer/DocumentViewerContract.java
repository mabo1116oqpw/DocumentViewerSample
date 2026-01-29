package com.example.viewer;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

/**
 * Screen A: single Activity entry contract.
 * Use Request to support 3 patterns via parameters.
 */
public final class DocumentViewerContract {

    private DocumentViewerContract() {}

    public static final String EXTRA_REQUEST = "com.example.viewer.EXTRA_REQUEST";

    public enum SourceType { LOCAL_URI, ENCRYPTED_DAT, REMOTE_DAT }
    public enum DocType { UNKNOWN, IMAGE, PDF }

    /**
     * Pattern ①: open selected file by URI (internal storage / SAF etc.)
     */
    public static Intent newIntentFromLocalUri(Context context, Uri uri, String displayNameOptional) {
        Request req = new Request(
                SourceType.LOCAL_URI,
                DocType.UNKNOWN,
                displayNameOptional,
                uri.toString(),
                null,
                null
        );
        return new Intent(context, DocumentViewerActivity.class).putExtra(EXTRA_REQUEST, req);
    }

    /**
     * Pattern ②: read encrypted .dat from app internal storage, decrypt, display.
     */
    public static Intent newIntentFromEncryptedDat(Context context,
                                                   String displayName,
                                                   DocType docType,
                                                   String datRelativePath) {
        Request req = new Request(
                SourceType.ENCRYPTED_DAT,
                docType,
                displayName,
                null,
                datRelativePath,
                null
        );
        return new Intent(context, DocumentViewerActivity.class).putExtra(EXTRA_REQUEST, req);
    }

    /**
     * Pattern ③: if .dat missing, download encrypted .dat, save to internal storage, decrypt, display.
     */
    public static Intent newIntentFromRemoteDat(Context context,
                                                String displayName,
                                                DocType docType,
                                                String downloadUrl,
                                                String datRelativePath) {
        Request req = new Request(
                SourceType.REMOTE_DAT,
                docType,
                displayName,
                null,
                datRelativePath,
                downloadUrl
        );
        return new Intent(context, DocumentViewerActivity.class).putExtra(EXTRA_REQUEST, req);
    }

    public static class Request implements Parcelable {
        public final SourceType sourceType;
        public final DocType docType;

        /** Shown on title bar (ellipsized in UI). */
        public final String displayName;

        /** Only for LOCAL_URI */
        public final String uriString;

        /** Relative path under filesDir (e.g., "docs/xxx.dat") */
        public final String datRelativePath;

        /** Only for REMOTE_DAT */
        public final String downloadUrl;

        public Request(SourceType sourceType,
                       DocType docType,
                       String displayName,
                       String uriString,
                       String datRelativePath,
                       String downloadUrl) {
            this.sourceType = sourceType;
            this.docType = docType;
            this.displayName = displayName;
            this.uriString = uriString;
            this.datRelativePath = datRelativePath;
            this.downloadUrl = downloadUrl;
        }

        protected Request(Parcel in) {
            sourceType = SourceType.valueOf(in.readString());
            docType = DocType.valueOf(in.readString());
            displayName = in.readString();
            uriString = in.readString();
            datRelativePath = in.readString();
            downloadUrl = in.readString();
        }

        public static final Creator<Request> CREATOR = new Creator<Request>() {
            @Override public Request createFromParcel(Parcel in) { return new Request(in); }
            @Override public Request[] newArray(int size) { return new Request[size]; }
        };

        @Override public int describeContents() { return 0; }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeString(sourceType.name());
            dest.writeString(docType.name());
            dest.writeString(displayName);
            dest.writeString(uriString);
            dest.writeString(datRelativePath);
            dest.writeString(downloadUrl);
        }
    }
}
