package com.local.persianplanner;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/** Backup files: written to a folder the user picked, or to Download/Barnameriz; old automatic copies are pruned. */
final class BackupFiles {
    static final String DEFAULT_DIR = "Download/Barnameriz";

    private BackupFiles() {
    }

    /** A file found in a backup folder: how to delete it, its name and its age. */
    private static final class Item {
        final Uri uri;
        final File file;
        final String name;
        final long time;

        Item(Uri uri, File file, String name, long time) {
            this.uri = uri;
            this.file = file;
            this.name = name;
            this.time = time;
        }
    }

    /** Short text for the picked folder, such as "Documents/Backups" or "SD: Planner". */
    static String label(Uri tree) {
        try {
            String id = DocumentsContract.getTreeDocumentId(tree);
            int colon = id.indexOf(':');
            String vol = colon >= 0 ? id.substring(0, colon) : "";
            String path = colon >= 0 ? id.substring(colon + 1) : id;
            if (path.length() == 0) {
                path = "/";
            }
            if (vol.length() == 0 || "primary".equalsIgnoreCase(vol) || "home".equalsIgnoreCase(vol)) {
                return path;
            }
            if ("raw".equalsIgnoreCase(vol) || "downloads".equalsIgnoreCase(vol)) {
                return "Download";
            }
            return "SD: " + path;
        } catch (Exception e) {
            return tree.getLastPathSegment() == null ? "" : tree.getLastPathSegment();
        }
    }

    // ---------- a folder the user picked (Storage Access Framework) ----------

    private static Uri treeDoc(Uri tree) {
        return DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
    }

    private static ArrayList<Item> listTree(Context ctx, Uri tree, String prefix) {
        ArrayList<Item> out = new ArrayList<Item>();
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        Cursor c = ctx.getContentResolver().query(children, new String[] {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_MIME_TYPE }, null, null, null);
        if (c == null) {
            return out;
        }
        try {
            while (c.moveToNext()) {
                String name = c.getString(1);
                if (name == null || !name.startsWith(prefix)
                        || DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(3))) {
                    continue;
                }
                out.add(new Item(DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)), null, name,
                        c.isNull(2) ? 0 : c.getLong(2)));
            }
        } finally {
            c.close();
        }
        return out;
    }

    static String writeTree(Context ctx, Uri tree, String name, byte[] bytes) throws IOException {
        ContentResolver cr = ctx.getContentResolver();
        // a copy with the same name (same day) is replaced, so the folder never fills with "(1)" copies
        for (Item it : listTree(ctx, tree, name)) {
            if (name.equals(it.name)) {
                try {
                    DocumentsContract.deleteDocument(cr, it.uri);
                } catch (Exception ignored) {
                    // a new copy is still written
                }
            }
        }
        Uri doc;
        try {
            doc = DocumentsContract.createDocument(cr, treeDoc(tree), "application/json", name);
        } catch (Exception e) {
            throw new IOException("create");
        }
        if (doc == null) {
            throw new IOException("create");
        }
        OutputStream out = cr.openOutputStream(doc, "w");
        if (out == null) {
            throw new IOException("open");
        }
        try {
            out.write(bytes);
            out.flush();
        } finally {
            out.close();
        }
        return label(tree) + "/" + name;
    }

    static int pruneTree(Context ctx, Uri tree, String prefix, int keep) {
        ArrayList<Item> items = listTree(ctx, tree, prefix);
        int n = 0;
        for (Item it : oldest(items, keep)) {
            try {
                if (DocumentsContract.deleteDocument(ctx.getContentResolver(), it.uri)) {
                    n++;
                }
            } catch (Exception ignored) {
                // not ours to delete
            }
        }
        return n;
    }

    // ---------- the default folder ----------

    static String writeDefault(Context ctx, String name, byte[] bytes) throws IOException {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = ctx.getContentResolver();
            for (Item it : listDownloads(ctx, name)) {
                if (name.equals(it.name)) {
                    try {
                        cr.delete(it.uri, null, null);
                    } catch (Exception ignored) {
                        // a new copy is still written
                    }
                }
            }
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, DEFAULT_DIR);
            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("Unable to create backup file");
            }
            OutputStream output = cr.openOutputStream(uri);
            if (output == null) {
                throw new IOException("Unable to open backup file");
            }
            try {
                output.write(bytes);
                output.flush();
            } finally {
                output.close();
            }
            return DEFAULT_DIR + "/" + name;
        }
        File target = new File(legacyDir(ctx), name);
        FileOutputStream output = new FileOutputStream(target, false);
        try {
            output.write(bytes);
            output.flush();
        } finally {
            output.close();
        }
        return target.getAbsolutePath();
    }

    static int pruneDefault(Context ctx, String prefix, int keep) {
        int n = 0;
        if (Build.VERSION.SDK_INT >= 29) {
            for (Item it : oldest(listDownloads(ctx, prefix), keep)) {
                try {
                    if (ctx.getContentResolver().delete(it.uri, null, null) > 0) {
                        n++;
                    }
                } catch (Exception ignored) {
                    // a file from an earlier install is not ours to delete
                }
            }
            return n;
        }
        File[] files = legacyDir(ctx).listFiles();
        ArrayList<Item> items = new ArrayList<Item>();
        for (int i = 0; files != null && i < files.length; i++) {
            if (files[i].isFile() && files[i].getName().startsWith(prefix)) {
                items.add(new Item(null, files[i], files[i].getName(), files[i].lastModified()));
            }
        }
        for (Item it : oldest(items, keep)) {
            if (it.file.delete()) {
                n++;
            }
        }
        return n;
    }

    private static File legacyDir(Context ctx) {
        File dir = ctx.getExternalFilesDir(null);
        return dir == null ? ctx.getFilesDir() : dir;
    }

    private static ArrayList<Item> listDownloads(Context ctx, String prefix) {
        ArrayList<Item> out = new ArrayList<Item>();
        if (Build.VERSION.SDK_INT < 29) {
            return out;
        }
        Uri base = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(base, new String[] {
                    MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns.RELATIVE_PATH },
                    MediaStore.MediaColumns.DISPLAY_NAME + " LIKE ?", new String[] { prefix + "%" }, null);
            while (c != null && c.moveToNext()) {
                String rel = c.getString(3);
                String name = c.getString(1);
                if (rel == null || name == null || !name.startsWith(prefix)) {
                    continue;
                }
                String r = rel.endsWith("/") ? rel.substring(0, rel.length() - 1) : rel;
                if (!r.equalsIgnoreCase(DEFAULT_DIR)) {
                    continue;
                }
                out.add(new Item(ContentUris.withAppendedId(base, c.getLong(0)), null, name, c.getLong(2)));
            }
        } catch (Exception ignored) {
            // nothing to list
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return out;
    }

    /** The items beyond the newest `keep`, newest first by time and then by name. */
    private static ArrayList<Item> oldest(ArrayList<Item> items, int keep) {
        Collections.sort(items, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                if (a.time != b.time) {
                    return a.time > b.time ? -1 : 1;
                }
                return b.name.compareTo(a.name);
            }
        });
        ArrayList<Item> out = new ArrayList<Item>();
        for (int i = Math.max(0, keep); i < items.size(); i++) {
            out.add(items.get(i));
        }
        return out;
    }
}
