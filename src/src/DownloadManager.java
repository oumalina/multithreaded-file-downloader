package src.src;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class DownloadManager {

    private final ExecutorService executor;
    private final Path directory;

    private final Map<Integer, DownloadTask> tasks =
            new ConcurrentHashMap<>();

    private final List<DownloadResult> results =
            Collections.synchronizedList(new ArrayList<>());

    private volatile boolean finished = false;

    public DownloadManager(int maxThreads, Path directory) {
        this.executor = Executors.newFixedThreadPool(maxThreads);
        this.directory = directory;
    }

    public void start(List<String> urls) {

        try {
            Files.createDirectories(directory);
        } catch (Exception e) {
            System.out.println(
                    "Не удалось создать папку загрузок: "
                            + e.getMessage()
            );
            finished = true;
            executor.shutdownNow();
            return;
        }

        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < urls.size(); i++) {

            int id = i + 1;

            DownloadTask task = new DownloadTask(
                    id,
                    urls.get(i),
                    directory
            );

            tasks.put(id, task);

            Future<?> future = executor.submit(() -> {
                try {
                    DownloadResult result = task.call();
                    results.add(result);
                } catch (Exception e) {
                    results.add(new DownloadResult(
                            id,
                            urls.get(id - 1),
                            "ОШИБКА",
                            0
                    ));
                } finally {
                    tasks.remove(id);
                }
            });

            futures.add(future);
        }

        executor.shutdown();

        Thread monitor = new Thread(() -> {
            try {
                executor.awaitTermination(
                        Long.MAX_VALUE,
                        TimeUnit.NANOSECONDS
                );
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                finished = true;
            }
        });

        monitor.setDaemon(true);
        monitor.start();
    }

    public boolean cancel(int id) {

        DownloadTask task = tasks.get(id);

        if (task == null) {
            return false;
        }

        task.cancel();
        return true;
    }

    public boolean isFinished() {
        return finished;
    }

    public void awaitCompletion() {

        while (!finished) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public List<DownloadResult> getResults() {

        synchronized (results) {
            return new ArrayList<>(results);
        }
    }
}
