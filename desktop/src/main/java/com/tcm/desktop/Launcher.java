package com.tcm.desktop;

/**
 * Diem vao tach rieng de chay duoc tu fat-jar / IDE ma khong can --module-path
 * (JavaFX yeu cau main class khong ke thua Application).
 */
public final class Launcher {
    public static void main(String[] args) {
        DesktopApp.main(args);
    }
}
