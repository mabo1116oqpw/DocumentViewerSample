# Document Viewer Sample (Android / Java)

This package contains a single Activity (Screen A) that can display:
- Images (jpeg/png) with pinch-to-zoom (PhotoView)
- PDFs with pinch-to-zoom and vertical scroll, plus page indicator (AndroidPdfViewer)

It supports three entry patterns via parameters:
1) Local file picked from device storage (URI)
2) Encrypted .dat stored under app internal filesDir -> decrypt -> display
3) If data not present, download encrypted .dat from server -> save -> decrypt -> display

## How to integrate

### 1) Gradle
Add these dependencies:

```gradle
repositories {
    maven { url "https://jitpack.io" } // for AndroidPdfViewer
}

dependencies {
    implementation "com.google.android.material:material:1.12.0"
    implementation "io.getstream:photoview:1.0.3"
    implementation "com.github.mhiew:android-pdf-viewer:3.2.0-beta.3"
}
```

If you use R8/Proguard, add:

```pro
-keep class com.shockwave.** { *; }
```

### 2) Manifest
Add INTERNET permission if you use download feature:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

And register the activity:

```xml
<activity android:name=".viewer.DocumentViewerActivity" />
```

### 3) Replace decryption implementation
This sample includes `NoOpCryptoProvider` (returns bytes as-is).
Replace it with your decryption library adapter and inject it in `DocumentViewerActivity`.

## Entry examples
See `DocumentViewerContract` static factory methods:
- newIntentFromLocalUri(...)
- newIntentFromEncryptedDat(...)
- newIntentFromRemoteDat(...)

