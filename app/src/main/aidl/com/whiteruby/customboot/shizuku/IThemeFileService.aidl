package com.whiteruby.customboot.shizuku;

interface IThemeFileService {
    List<String> listBootAnimations();
    String replaceBootAnimation(String targetName, String generatedPath);
    void destroy() = 16777114;
}