package com.gitpushmobile.file;

import com.gitpushmobile.R;
import com.gitpushmobile.model.FileItem;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Detects file categories, binary/text nature, and icon drawables by file extension.
 */
public class FileTypeDetector {

    private static final Set<String> CODE_EXTENSIONS = new HashSet<>(Arrays.asList(
            "java", "kt", "kts", "py", "js", "jsx", "ts", "tsx", "html", "htm",
            "css", "scss", "php", "cpp", "cc", "cxx", "c", "h", "hpp", "cs",
            "go", "rs", "swift", "rb", "sh", "bash", "dart", "vue", "xml",
            "json", "yaml", "yml", "sql", "gradle", "toml", "properties"
    ));

    private static final Set<String> TEXT_EXTENSIONS = new HashSet<>(Arrays.asList(
            "txt", "md", "markdown", "log", "csv", "tsv", "gitignore",
            "env", "license", "readme", "conf", "ini", "cfg"
    ));

    private static final Set<String> IMAGE_EXTENSIONS = new HashSet<>(Arrays.asList(
            "png", "jpg", "jpeg", "gif", "webp", "bmp", "svg", "ico"
    ));

    public static String getExtension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        return "";
    }

    public static FileItem.Category detectCategory(String fileName) {
        String ext = getExtension(fileName);
        if (CODE_EXTENSIONS.contains(ext)) {
            return FileItem.Category.CODE;
        }
        if (TEXT_EXTENSIONS.contains(ext)) {
            return FileItem.Category.TEXT;
        }
        if (IMAGE_EXTENSIONS.contains(ext)) {
            return FileItem.Category.IMAGE;
        }
        return FileItem.Category.OTHER;
    }

    public static boolean isBinaryFile(String fileName) {
        String ext = getExtension(fileName);
        if ("svg".equals(ext)) return false;
        if (CODE_EXTENSIONS.contains(ext) || TEXT_EXTENSIONS.contains(ext)) {
            return false;
        }
        return true;
    }

    public static int getFileIconRes(FileItem item) {
        if (item.isDirectory()) {
            return R.drawable.ic_file_folder;
        }
        String ext = item.getExtension();
        switch (ext) {
            case "kt":
            case "kts":
                return R.drawable.ic_lang_kotlin;
            case "java":
                return R.drawable.ic_lang_java;
            case "py":
                return R.drawable.ic_lang_python;
            case "js":
            case "jsx":
                return R.drawable.ic_lang_javascript;
            case "ts":
            case "tsx":
                return R.drawable.ic_lang_typescript;
            case "html":
            case "htm":
                return R.drawable.ic_lang_html;
            case "css":
            case "scss":
                return R.drawable.ic_lang_css;
            case "php":
                return R.drawable.ic_lang_php;
            case "cpp":
            case "cc":
            case "cxx":
            case "h":
            case "hpp":
                return R.drawable.ic_lang_cpp;
            case "cs":
                return R.drawable.ic_lang_csharp;
            case "go":
                return R.drawable.ic_lang_go;
            case "rs":
                return R.drawable.ic_lang_rust;
            case "swift":
                return R.drawable.ic_lang_swift;
            case "rb":
                return R.drawable.ic_lang_ruby;
            case "sh":
            case "bash":
                return R.drawable.ic_lang_shell;
            case "dart":
                return R.drawable.ic_lang_dart;
            case "vue":
                return R.drawable.ic_lang_vue;
            default:
                break;
        }

        if (item.getCategory() == FileItem.Category.IMAGE) {
            return R.drawable.ic_file_image;
        }
        if (item.getCategory() == FileItem.Category.CODE) {
            return R.drawable.ic_lang_default;
        }
        if (item.getCategory() == FileItem.Category.TEXT) {
            return R.drawable.ic_file_text;
        }
        return R.drawable.ic_file_generic;
    }
}
