package com.tcm.desktop.session;

import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;

/** Trang thai dang nhap + du an dang chon (singleton trong RAM). Dang xuat = clear(). */
public final class Session {

    private static String token;
    private static UserDto user;
    private static ProjectDto currentProject;

    private Session() {
    }

    public static void start(String accessToken, UserDto loggedIn) {
        token = accessToken;
        user = loggedIn;
    }

    public static void clear() {
        token = null;
        user = null;
        currentProject = null;
    }

    public static String token() {
        return token;
    }

    public static UserDto user() {
        return user;
    }

    public static boolean hasRole(Role... roles) {
        if (user == null) {
            return false;
        }
        for (Role r : roles) {
            if (user.role() == r) {
                return true;
            }
        }
        return false;
    }

    public static ProjectDto currentProject() {
        return currentProject;
    }

    public static void selectProject(ProjectDto project) {
        currentProject = project;
    }
}
