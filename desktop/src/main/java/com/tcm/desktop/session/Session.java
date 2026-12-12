package com.tcm.desktop.session;

import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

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
        PROJECT.set(null);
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
        PROJECT.set(project);
    }

    /** Du an dang chon dang property - thanh tren cung lang nghe de cap nhat ten du an. */
    private static final ObjectProperty<ProjectDto> PROJECT = new SimpleObjectProperty<>();

    public static ReadOnlyObjectProperty<ProjectDto> currentProjectProperty() {
        return PROJECT;
    }
}
