package com.example.viewer;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.viewer.task.DecodeBitmapTask;
import com.example.viewer.task.DownloadDatTask;
import com.example.viewer.task.LoadEncryptedDatTask;
import com.example.viewer.task.LoadLocalUriBytesTask;
import com.github.barteksc.pdfviewer.PDFView;
import com.github.barteksc.pdfviewer.util.FitPolicy;
import com.google.android.material.appbar.MaterialToolbar;

import java.io.File;
import java.util.Locale;

import io.getstream.photoview.PhotoView;

/**
 * Screen A: shows an image or PDF.
 *
 * Features:
 * - Image (jpeg/png): pinch zoom (PhotoView)
 * - PDF: vertical scroll + pinch zoom (AndroidPdfViewer), plus "Xページ目／全Y" indicator
 * - Shows progress overlay until rendering is done
 *
 * Entry patterns are unified via DocumentViewerContract.Request.
 */
public class DocumentViewerActivity extends AppCompatActivity
        implements LoadLocalUriBytesTask.Callback,
                   DownloadDatTask.Callback,
                   LoadEncryptedDatTask.Callback,
                   DecodeBitmapTask.Callback {

    private static final String STATE_PDF_PAGE = "state_pdf_page";

    private MaterialToolbar toolbar;
    private TextView toolbarTitle;
    private PhotoView photoView;
    private PDFView pdfView;
    private TextView pageIndicator;
    private View loadingOverlay;

    private DocumentRepository repo;
    private DocumentViewerContract.Request request;

    private int currentPdfPage = 0; // 0-based

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_viewer);

        toolbar = findViewById(R.id.toolbar);
        toolbarTitle = findViewById(R.id.toolbarTitle);
        photoView = findViewById(R.id.photoView);
        pdfView = findViewById(R.id.pdfView);
        pageIndicator = findViewById(R.id.pageIndicator);
        loadingOverlay = findViewById(R.id.loadingOverlay);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        request = getIntent().getParcelableExtra(DocumentViewerContract.EXTRA_REQUEST);
        if (request == null) {
            toast("Request is missing");
            finish();
            return;
        }

        if (savedInstanceState != null) {
            currentPdfPage = savedInstanceState.getInt(STATE_PDF_PAGE, 0);
        }

        // Title (ellipsize is handled by XML)
        toolbarTitle.setText(request.displayName != null ? request.displayName : "");

        // Decryption is handled by your external library.
        // Replace NoOpCryptoProvider with your adapter implementation.
        CryptoProvider cryptoProvider = new NoOpCryptoProvider();
        repo = new DocumentRepository(getApplicationContext(), cryptoProvider);

        startFlow();
    }

    private void startFlow() {
        showLoading(true);

        switch (request.sourceType) {
            case LOCAL_URI: {
                // Pattern ①: just load bytes from URI (not encrypted)
                Uri uri = Uri.parse(request.uriString);
                new LoadLocalUriBytesTask(this, repo, uri)
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                break;
            }
            case ENCRYPTED_DAT: {
                // Pattern ②: load encrypted .dat -> decrypt -> show
                File dat = repo.getDatFile(request.datRelativePath);
                new LoadEncryptedDatTask(this, repo, dat)
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                break;
            }
            case REMOTE_DAT: {
                // Pattern ③: if missing, download encrypted .dat -> save -> decrypt -> show
                File dat = repo.getDatFile(request.datRelativePath);
                if (dat.exists()) {
                    new LoadEncryptedDatTask(this, repo, dat)
                            .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                } else {
                    if (request.downloadUrl == null || request.downloadUrl.trim().isEmpty()) {
                        toast("downloadUrl is missing");
                        showLoading(false);
                        return;
                    }
                    new DownloadDatTask(this, repo, request.downloadUrl, dat)
                            .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
                break;
            }
        }
    }

    // --- LoadLocalUriBytesTask.Callback ---
    @Override
    public void onLocalUriLoaded(byte[] bytes) {
        DocumentViewerContract.DocType docType = request.docType;
        if (docType == DocumentViewerContract.DocType.UNKNOWN) {
            docType = MimeTypeUtils.guessDocType(this, Uri.parse(request.uriString));
        }
        onPlainBytesReady(docType, bytes);
    }

    @Override
    public void onLocalUriLoadError(Exception e) {
        showLoading(false);
        toast("読み込みに失敗: " + e.getMessage());
    }

    // --- DownloadDatTask.Callback ---
    @Override
    public void onDatDownloaded(File savedFile) {
        new LoadEncryptedDatTask(this, repo, savedFile)
                .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    @Override
    public void onDatDownloadError(Exception e) {
        showLoading(false);
        toast("ダウンロードに失敗: " + e.getMessage());
    }

    // --- LoadEncryptedDatTask.Callback ---
    @Override
    public void onDatDecrypted(byte[] plainBytes) {
        onPlainBytesReady(request.docType, plainBytes);
    }

    @Override
    public void onDatDecryptError(Exception e) {
        showLoading(false);
        toast("復号に失敗: " + e.getMessage());
    }

    private void onPlainBytesReady(DocumentViewerContract.DocType docType, byte[] plainBytes) {
        if (docType == DocumentViewerContract.DocType.IMAGE) {
            showImageFlow(plainBytes);
        } else if (docType == DocumentViewerContract.DocType.PDF) {
            showPdfFlow(plainBytes);
        } else {
            showLoading(false);
            toast("ファイル種別を判定できません（IMAGE/PDFのみ対応）");
        }
    }

    private void showImageFlow(byte[] imageBytes) {
        pageIndicator.setVisibility(View.GONE);
        pdfView.setVisibility(View.GONE);
        photoView.setVisibility(View.VISIBLE);

        int maxEdge = getScreenLongEdgePx();
        new DecodeBitmapTask(this, maxEdge)
                .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, imageBytes);
    }

    private void showPdfFlow(byte[] pdfBytes) {
        photoView.setVisibility(View.GONE);
        pdfView.setVisibility(View.VISIBLE);
        pageIndicator.setVisibility(View.VISIBLE);

        pdfView.fromBytes(pdfBytes)
                .enableSwipe(true)
                .swipeHorizontal(false)    // vertical scroll
                .enableDoubletap(true)
                .defaultPage(currentPdfPage)
                .spacing(8)                // dp
                .pageFitPolicy(FitPolicy.WIDTH)
                .onLoad(nbPages -> updatePageIndicator(pdfView.getCurrentPage(), nbPages))
                .onPageChange((page, pageCount) -> {
                    currentPdfPage = page;
                    updatePageIndicator(page, pageCount);
                })
                .onRender(nbPages -> showLoading(false))
                .onError(t -> {
                    showLoading(false);
                    toast("PDF表示に失敗: " + t.getMessage());
                })
                .load();
    }

    private void updatePageIndicator(int pageZeroBased, int totalPages) {
        int current = pageZeroBased + 1;
        pageIndicator.setText(String.format(Locale.JAPAN, "%dページ目／全%d", current, totalPages));
    }

    // --- DecodeBitmapTask.Callback ---
    @Override
    public void onBitmapDecoded(Bitmap bitmap) {
        photoView.setImageBitmap(bitmap);
        showLoading(false);
    }

    @Override
    public void onBitmapDecodeError(Exception e) {
        showLoading(false);
        toast("画像デコードに失敗: " + e.getMessage());
    }

    private void showLoading(boolean show) {
        loadingOverlay.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    private int getScreenLongEdgePx() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        return Math.max(dm.widthPixels, dm.heightPixels);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PDF_PAGE, currentPdfPage);
    }
}
