package com.gitpushmobile.model;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

public class FileItem implements Parcelable {

    public enum Category {
        ALL,
        CODE,
        TEXT,
        IMAGE,
        OTHER
    }

    private final String name;
    private final String path;
    private final String uriString;
    private final long size;
    private final long lastModified;
    private final boolean isDirectory;
    private final String extension;
    private final Category category;
    private final boolean isBinary;
    private boolean isSelected;

    public FileItem(
            String name,
            String path,
            String uriString,
            long size,
            long lastModified,
            boolean isDirectory,
            String extension,
            Category category,
            boolean isBinary) {
        this.name = name;
        this.path = path;
        this.uriString = uriString;
        this.size = size;
        this.lastModified = lastModified;
        this.isDirectory = isDirectory;
        this.extension = extension;
        this.category = category;
        this.isBinary = isBinary;
        this.isSelected = false;
    }

    protected FileItem(Parcel in) {
        name = in.readString();
        path = in.readString();
        uriString = in.readString();
        size = in.readLong();
        lastModified = in.readLong();
        isDirectory = in.readByte() != 0;
        extension = in.readString();
        String catName = in.readString();
        category = catName != null ? Category.valueOf(catName) : Category.OTHER;
        isBinary = in.readByte() != 0;
        isSelected = in.readByte() != 0;
    }

    public static final Creator<FileItem> CREATOR = new Creator<FileItem>() {
        @Override
        public FileItem createFromParcel(Parcel in) {
            return new FileItem(in);
        }

        @Override
        public FileItem[] newArray(int size) {
            return new FileItem[size];
        }
    };

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(name);
        dest.writeString(path);
        dest.writeString(uriString);
        dest.writeLong(size);
        dest.writeLong(lastModified);
        dest.writeByte((byte) (isDirectory ? 1 : 0));
        dest.writeString(extension);
        dest.writeString(category.name());
        dest.writeByte((byte) (isBinary ? 1 : 0));
        dest.writeByte((byte) (isSelected ? 1 : 0));
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public String getName() {
        return name;
    }

    public String getPath() {
        return path;
    }

    public String getUriString() {
        return uriString;
    }

    public Uri getUri() {
        return uriString != null ? Uri.parse(uriString) : null;
    }

    public long getSize() {
        return size;
    }

    public long getLastModified() {
        return lastModified;
    }

    public boolean isDirectory() {
        return isDirectory;
    }

    public String getExtension() {
        return extension;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isBinary() {
        return isBinary;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }

    public String getUniqueKey() {
        return uriString != null ? uriString : path;
    }
}
