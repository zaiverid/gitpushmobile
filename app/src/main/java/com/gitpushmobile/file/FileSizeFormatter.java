package com.gitpushmobile.file;

import java.text.NumberFormat;
import java.util.Locale;

public class FileSizeFormatter {

    public static String format(long bytes, Locale locale) {
        if (bytes < 0) bytes = 0;
        NumberFormat nf = NumberFormat.getNumberInstance(locale != null ? locale : Locale.getDefault());
        nf.setMaximumFractionDigits(1);
        if (bytes < 1024) {
            return nf.format(bytes) + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return nf.format(kb) + " KB";
        }
        double mb = kb / 1024.0;
        if (mb < 1024) {
            return nf.format(mb) + " MB";
        }
        double gb = mb / 1024.0;
        return nf.format(gb) + " GB";
    }
}
