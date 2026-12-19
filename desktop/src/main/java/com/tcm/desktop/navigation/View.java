package com.tcm.desktop.navigation;

/** Moi man hinh = 1 file FXML trong resources/com/tcm/desktop/view/<feature>/. */
public enum View {
    LOGIN("auth/login.fxml", false),
    /** Dang nhap bang mat khau tam (Admin cap / dat lai) -> bat buoc doi mat khau truoc khi vao he thong. */
    CHANGE_PASSWORD("auth/change-password.fxml", false),
    MAIN("main.fxml", false),

    PROJECTS("project/projects.fxml", true),
    REQUIREMENTS("requirement/requirements.fxml", true),
    AI_GENERATE("aigen/ai-generate.fxml", true),
    TEST_CASES("testcase/test-cases.fxml", true),
    TEST_RUNS("testrun/test-runs.fxml", true),
    BUGS("bug/bugs.fxml", true),
    DASHBOARD("dashboard/dashboard.fxml", true),
    USERS("auth/users.fxml", true),
    PROFILE("auth/profile.fxml", true);

    private final String fxml;
    private final boolean inMainContent;

    View(String fxml, boolean inMainContent) {
        this.fxml = fxml;
        this.inMainContent = inMainContent;
    }

    public String fxml() {
        return "/com/tcm/desktop/view/" + fxml;
    }

    /** true = nap vao vung noi dung cua main.fxml; false = thay ca Scene. */
    public boolean inMainContent() {
        return inMainContent;
    }
}
