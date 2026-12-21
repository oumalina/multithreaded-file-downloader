import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class DownloadTask implements Callable<DownloadResult> {

    private final int id;
    private final String url;
    private final Path directory;

    private final AtomicBoolean cancelled =
            new AtomicBoolean(false);

    private final AtomicReference<HttpURLConnection> connection =
            new AtomicReference<>();

    private static final int MAX_RETRIES = 3;
    private static final int BUFFER_SIZE = 8192;

    public DownloadTask(int id, String url, Path directory) {
        this.id = id;
        this.url = url;
        this.directory = directory;
    }

    public void cancel() {
        cancelled.set(true);

        HttpURLConnection conn = connection.get();

        if (conn != null) {
            conn.disconnect();
        }
    }

    @Override
    public DownloadResult call() {

        long startTime = System.currentTimeMillis();

        String fileName = getFileName(url);

        Path target = directory.resolve(id + "_" + fileName);
        Path temp = directory.resolve(id + "_" + fileName + ".part");

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {

            if (cancelled.get()
                    || Thread.currentThread().isInterrupted()) {
                return createResult("ОТМЕНЕНО", startTime);
            }

            HttpURLConnection conn = null;

            try {
                System.out.println(
                        "[Файл " + id + "] Попытка " + attempt
                );

                URL address = URI.create(url).toURL();

                conn = (HttpURLConnection) address.openConnection();
                connection.set(conn);

                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setInstanceFollowRedirects(true);

                int responseCode = conn.getResponseCode();

                if (responseCode != 200) {
                    if (responseCode == 429
                            || responseCode >= 500) {
                        throw new IOException(
                                "Временная HTTP-ошибка: " + responseCode
                        );
                    }

                    throw new PermanentDownloadException(
                            "HTTP-ошибка: " + responseCode
                    );
                }

                long fileSize = conn.getContentLengthLong();
                long downloaded = 0;

                try (InputStream input = conn.getInputStream();
                     OutputStream output =
                             Files.newOutputStream(temp)) {

                    byte[] buffer = new byte[BUFFER_SIZE];
                    int bytesRead;

                    while ((bytesRead = input.read(buffer)) != -1) {

                        if (cancelled.get()
                                || Thread.currentThread().isInterrupted()) {
                            throw new InterruptedException();
                        }

                        output.write(buffer, 0, bytesRead);
                        downloaded += bytesRead;

                        showProgress(downloaded, fileSize);
                    }
                }

                if (cancelled.get()) {
                    throw new InterruptedException();
                }

                Files.move(
                        temp,
                        target,
                        StandardCopyOption.REPLACE_EXISTING
                );

                System.out.println(
                        "\n[Файл " + id + "] Загрузка завершена!"
                );

                return createResult("УСПЕШНО", startTime);

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                deleteTemp(temp);

                return createResult("ОТМЕНЕНО", startTime);

            } catch (PermanentDownloadException e) {

                deleteTemp(temp);

                System.out.println(
                        "\n[Файл " + id + "] " + e.getMessage()
                );

                return createResult("ОШИБКА", startTime);

            } catch (Exception e) {

                deleteTemp(temp);

                System.out.println(
                        "\n[Файл " + id + "] Ошибка: " + e.getMessage()
                );

                if (attempt == MAX_RETRIES) {
                    return createResult("ОШИБКА", startTime);
                }

                try {
                    Thread.sleep(2000L * attempt);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return createResult("ОТМЕНЕНО", startTime);
                }

            } finally {
                connection.compareAndSet(conn, null);

                if (conn != null) {
                    conn.disconnect();
                }
            }
        }

        return createResult("ОШИБКА", startTime);
    }

    private void showProgress(long downloaded, long total) {

        if (total > 0) {
            int percent = (int) (downloaded * 100 / total);

            System.out.println(
                    "[Файл " + id + "] Прогресс: "
                            + percent + "%"
            );
        } else {
            System.out.println(
                    "[Файл " + id + "] Загружено: "
                            + downloaded + " байт"
            );
        }
    }

    private String getFileName(String address) {

        String path = URI.create(address).getPath();

        if (path == null || path.isBlank()
                || path.endsWith("/")) {
            return "download_" + id + ".bin";
        }

        String name = path.substring(path.lastIndexOf('/') + 1);

        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private void deleteTemp(Path temp) {
        try {
            Files.deleteIfExists(temp);
        } catch (Exception ignored) {
        }
    }

    private DownloadResult createResult(
            String status, long startTime) {

        long duration = System.currentTimeMillis() - startTime;

        return new DownloadResult(
                id,
                url,
                status,
                duration
        );
    }

    private static class PermanentDownloadException
            extends Exception {

        public PermanentDownloadException(String message) {
            super(message);
        }
    }
}
