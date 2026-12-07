package com.gitpushmobile.utils;

import androidx.annotation.DrawableRes;

import com.gitpushmobile.stats.LanguageMapper;

public class LanguageIconMapper {

    @DrawableRes
    public static int getIconRes(String language) {
        return LanguageMapper.getIconRes(language);
    }
}
