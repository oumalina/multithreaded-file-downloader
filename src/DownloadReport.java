import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class DownloadReport {

    public static void create(
            List<DownloadResult> results,
            Path reportPath) {

        int success = 0;
        int errors = 0;
        int cancelled = 0;

        try (BufferedWriter writer =
                     Files.newBufferedWriter(reportPath)) {

            writer.write("====================================");
            writer.newLine();
            writer.write("       ОТЧЁТ О ЗАГРУЗКАХ");
            writer.newLine();
            writer.write("====================================");
            writer.newLine();

            for (DownloadResult result : results) {

                writer.newLine();

                writer.write("ID: " + result.getId());
                writer.newLine();

                writer.write("URL: " + result.getUrl());
                writer.newLine();

                writer.write("Статус: " + result.getStatus());
                writer.newLine();

                writer.write(
                        "Время загрузки: "
                                + result.getDuration() + " мс"
                );

                writer.newLine();

                switch (result.getStatus()) {
                    case "УСПЕШНО" -> success++;
                    case "ОТМЕНЕНО" -> cancelled++;
                    default -> errors++;
                }
            }

            writer.newLine();
            writer.write("====================================");
            writer.newLine();
            writer.write("ОБЩАЯ СТАТИСТИКА");
            writer.newLine();
            writer.write("Всего файлов: " + results.size());
            writer.newLine();
            writer.write("Успешно: " + success);
            writer.newLine();
            writer.write("Ошибки: " + errors);
            writer.newLine();
            writer.write("Отменено: " + cancelled);
            writer.newLine();

            System.out.println("\nРезультаты загрузки:");
            System.out.println("Всего файлов: " + results.size());
            System.out.println("Успешно: " + success);
            System.out.println("Ошибки: " + errors);
            System.out.println("Отменено: " + cancelled);

        } catch (Exception e) {
            System.out.println(
                    "Ошибка создания отчёта: " + e.getMessage()
            );
        }
    }
}