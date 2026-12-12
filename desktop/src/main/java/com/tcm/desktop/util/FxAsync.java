package com.tcm.desktop.util;

import com.tcm.desktop.api.ApiException;
import javafx.application.Platform;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Chay goi API o background thread, tra ket qua ve UI thread (NFR02 - UI khong bi treo). */
public final class FxAsync {
    private FxAsync() {
    }

    public static <T> void run(Supplier<T> work, Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return work.get();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            String msg = ex instanceof ApiException api ? api.getMessage() : "Lỗi không xác định: " + ex.getMessage();
            Platform.runLater(() -> Alerts.error(msg));
        });
        Thread t = new Thread(task, "api-call");
        t.setDaemon(true);
        t.start();
    }
}
