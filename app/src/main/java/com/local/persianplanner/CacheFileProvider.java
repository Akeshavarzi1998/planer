package com.local.persianplanner;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

public final class CacheFileProvider extends ContentProvider {
    @Override
    public boolean onCreate() {
        return true;
    }

    public static Uri uriFor(Context context, File file) throws IOException {
        File cacheRoot = context.getCacheDir().getCanonicalFile();
        File canonical = file.getCanonicalFile();
        String rootPath = cacheRoot.getPath() + File.separator;
        if (!canonical.getPath().startsWith(rootPath)) {
            throw new SecurityException("File is outside the application cache");
        }
        String relative = canonical.getPath().substring(rootPath.length());
        return new Uri.Builder()
                .scheme("content")
                .authority(context.getPackageName() + ".files")
                .appendPath(relative)
                .build();
    }

    @Override
    public String getType(Uri uri) {
        return "application/json";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) {
            throw new FileNotFoundException("Only read access is allowed");
        }
        return ParcelFileDescriptor.open(fileFor(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder
    ) {
        File file = fileFor(uri);
        MatrixCursor cursor = new MatrixCursor(new String[] {
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE
        });
        cursor.addRow(new Object[] { file.getName(), file.length() });
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Insert is not supported");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    private File fileFor(Uri uri) {
        Context context = getContext();
        if (context == null || uri.getLastPathSegment() == null) {
            throw new SecurityException("Invalid content URI");
        }
        try {
            File cacheRoot = context.getCacheDir().getCanonicalFile();
            File target = new File(cacheRoot, uri.getLastPathSegment()).getCanonicalFile();
            String rootPath = cacheRoot.getPath() + File.separator;
            if (!target.getPath().startsWith(rootPath) || !target.isFile()) {
                throw new SecurityException("Invalid content URI");
            }
            return target;
        } catch (IOException error) {
            throw new SecurityException("Invalid content URI", error);
        }
    }
}
