package ua.sumdu.staff.ui;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class Background {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "db-worker");
        t.setDaemon(true);
        return t;
    });

    private Background() {
    }

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, String errorHeader) {
        run(work, onSuccess, errorHeader, () -> { });
    }

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, String errorHeader,
                               Runnable onFinally) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(ev -> {
            onFinally.run();
            onSuccess.accept(task.getValue());
        });
        task.setOnFailed(ev -> {
            onFinally.run();
            Alerts.error(errorHeader, task.getException());
        });
        EXECUTOR.submit(task);
    }
}
