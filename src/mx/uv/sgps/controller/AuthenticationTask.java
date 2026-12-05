package mx.uv.sgps.controller;

import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.concurrent.Task;
import javafx.scene.Node;

final class AuthenticationTask {
    private AuthenticationTask() {
    }

    static <T> void run(Node form, Callable<T> operation, Consumer<T> onSuccess) {
        Task<T> task = new Task<T>() {
            @Override
            protected T call() throws Exception {
                return operation.call();
            }
        };
        form.setDisable(true);
        task.setOnSucceeded(event -> {
            form.setDisable(false);
            onSuccess.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            AuthenticationAlerts.showFailure(task.getException());
        });
        Thread thread = new Thread(task, "sgps-authentication");
        thread.setDaemon(true);
        thread.start();
    }
}
