package com.gitpushmobile.utils;

import android.content.Context;
import android.text.format.DateUtils;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Formats ISO-8601 GitHub timestamps and numbers according to the active Locale.
 */
public class DateFormatter {

    private static final String[] ISO_PATTERNS = {
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
    };

    public static Date parseIso(String isoString) {
        if (isoString == null || isoString.trim().isEmpty()) {
            return null;
        }
        for (String pattern : ISO_PATTERNS) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                return sdf.parse(isoString);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public static String formatRelative(Context context, String isoString) {
        Date date = parseIso(isoString);
        if (date == null) return isoString != null ? isoString : "";
        long now = System.currentTimeMillis();
        return DateUtils.getRelativeTimeSpanString(
                date.getTime(),
                now,
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString();
    }

    public static String formatDateTime(Context context, long millis) {
        Locale locale = LocaleHelper.getActiveLocale(context);
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale);
        return df.format(new Date(millis));
    }

    public static String formatDateTime(Context context, String isoString) {
        Date date = parseIso(isoString);
        if (date == null) return isoString != null ? isoString : "";
        Locale locale = LocaleHelper.getActiveLocale(context);
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale);
        return df.format(date);
    }

    public static String formatNumber(Context context, long number) {
        Locale locale = LocaleHelper.getActiveLocale(context);
        return NumberFormat.getIntegerInstance(locale).format(number);
    }

    public static String formatPercent(Context context, double pct) {
        Locale locale = LocaleHelper.getActiveLocale(context);
        NumberFormat nf = NumberFormat.getNumberInstance(locale);
        nf.setMinimumFractionDigits(1);
        nf.setMaximumFractionDigits(1);
        return nf.format(pct);
    }
}
