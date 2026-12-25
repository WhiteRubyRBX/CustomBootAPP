package com.whiteruby.customboot.shizuku;

interface IThemeFileService {
    List<String> listBootAnimations() = 1;
    String replaceBootAnimation(String targetName, String generatedPath, boolean createBackup) = 2;
    void destroy() = 3;
    String getBootAnimationDiagnostics() = 4;
}
