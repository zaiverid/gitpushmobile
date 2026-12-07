package com.gitpushmobile.file;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.OpenableColumns;

import com.gitpushmobile.model.FileItem;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Manages browsing local internal/external storage and reading SAF content URIs.
 */
public class FileManager {

    public enum SortOrder {
        NAME,
        DATE,
        SIZE,
        TYPE
    }

    public static File getInternalRoot() {
        return Environment.getExternalStorageDirectory();
    }

    public static List<File> getStorageRoots(Context context) {
        List<File> roots = new ArrayList<>();
        File internal = Environment.getExternalStorageDirectory();
        if (internal != null && internal.exists()) {
            roots.add(internal);
        }
        File[] externalDirs = context.getExternalFilesDirs(null);
        if (externalDirs != null) {
            for (File dir : externalDirs) {
                if (dir != null && dir.exists()) {
                    // Walk up from /Android/data/com.gitpushmobile/files to volume root if accessible
                    String path = dir.getAbsolutePath();
                    int idx = path.indexOf("/Android/data/");
                    File root = idx > 0 ? new File(path.substring(0, idx)) : dir;
                    if (root.exists() && root.canRead() && !roots.contains(root)) {
                        roots.add(root);
                    }
                }
            }
        }
        return roots;
    }

    public static List<FileItem> listDirectory(
            File directory,
            SortOrder sortOrder,
            FileItem.Category categoryFilter,
            String searchQuery) {

        List<FileItem> items = new ArrayList<>();
        if (directory == null || !directory.exists() || !directory.isDirectory()) {
            return items;
        }
        File[] children = directory.listFiles();
        if (children == null) {
            return items;
        }

        String query = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";
        for (File file : children) {
            if (file.getName().startsWith(".")) {
                continue;
            }
            boolean isDir = file.isDirectory();
            String name = file.getName();
            if (!query.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            String ext = isDir ? "" : FileTypeDetector.getExtension(name);
            FileItem.Category cat = isDir ? FileItem.Category.ALL : FileTypeDetector.detectCategory(name);
            if (!isDir && categoryFilter != null && categoryFilter != FileItem.Category.ALL && cat != categoryFilter) {
                continue;
            }
            boolean binary = !isDir && FileTypeDetector.isBinaryFile(name);
            items.add(new FileItem(
                    name,
                    file.getAbsolutePath(),
                    null,
                    isDir ? 0L : file.length(),
                    file.lastModified(),
                    isDir,
                    ext,
                    cat,
                    binary
            ));
        }

        sortItems(items, sortOrder);
        return items;
    }

    public static void sortItems(List<FileItem> items, SortOrder sortOrder) {
        Comparator<FileItem> comparator = (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) {
                return a.isDirectory() ? -1 : 1;
            }
            switch (sortOrder) {
                case DATE:
                    return Long.compare(b.getLastModified(), a.getLastModified());
                case SIZE:
                    return Long.compare(b.getSize(), a.getSize());
                case TYPE:
                    int extCmp = a.getExtension().compareToIgnoreCase(b.getExtension());
                    return extCmp != 0 ? extCmp : a.getName().compareToIgnoreCase(b.getName());
                case NAME:
                default:
                    return a.getName().compareToIgnoreCase(b.getName());
            }
        };
        items.sort(comparator);
    }

    /**
     * Converts a Storage Access Framework content:// Uri into a FileItem.
     */
    public static FileItem fromContentUri(Context context, Uri uri) {
        String name = "selected_file";
        long size = 0L;
        ContentResolver resolver = context.getContentResolver();
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIndex >= 0) {
                    String displayName = cursor.getString(nameIndex);
                    if (displayName != null && !displayName.isEmpty()) {
                        name = displayName;
                    }
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex);
                }
            }
        } catch (Exception ignored) {
        }

        if (size <= 0) {
            try (InputStream is = resolver.openInputStream(uri)) {
                if (is != null) {
                    byte[] buf = new byte[8192];
                    int read;
                    long total = 0;
                    while ((read = is.read(buf)) != -1) {
                        total += read;
                    }
                    size = total;
                }
            } catch (Exception ignored) {
            }
        }

        String ext = FileTypeDetector.getExtension(name);
        FileItem.Category cat = FileTypeDetector.detectCategory(name);
        boolean binary = FileTypeDetector.isBinaryFile(name);
        return new FileItem(
                name,
                uri.toString(),
                uri.toString(),
                size,
                System.currentTimeMillis(),
                false,
                ext,
                cat,
                binary
        );
    }

    public static byte[] readBytes(Context context, FileItem item) throws IOException {
        try (InputStream is = openInputStream(context, item);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            if (is == null) {
                throw new IOException("Unable to open stream for " + item.getName());
            }
            byte[] buffer = new byte[16384];
            int read;
            while ((read = is.read(buffer)) != -1) {
                baos.write(buffer, 0, read);
            }
            return baos.toByteArray();
        }
    }

    public static String readTextPreview(Context context, FileItem item, int maxBytes) throws IOException {
        try (InputStream is = openInputStream(context, item);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            if (is == null) {
                throw new IOException("Unable to open stream for " + item.getName());
            }
            byte[] buffer = new byte[4096];
            int total = 0;
            int read;
            while (total < maxBytes && (read = is.read(buffer, 0, Math.min(buffer.length, maxBytes - total))) != -1) {
                baos.write(buffer, 0, read);
                total += read;
            }
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static InputStream openInputStream(Context context, FileItem item) throws IOException {
        if (item.getUri() != null) {
            return context.getContentResolver().openInputStream(item.getUri());
        }
        return new FileInputStream(new File(item.getPath()));
    }
}
