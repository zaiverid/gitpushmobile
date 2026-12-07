package com.gitpushmobile.utils;

import android.content.Context;

import androidx.annotation.ColorInt;

import com.gitpushmobile.stats.LanguageMapper;

public class LanguageColorMapper {

    @ColorInt
    public static int getColor(Context context, String language) {
        return LanguageMapper.getColor(context, language);
    }
}
