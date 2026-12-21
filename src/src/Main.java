package src.src;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("====================================");
        System.out.println("     МНОГОПОТОЧНЫЙ ЗАГРУЗЧИК");
        System.out.println("====================================");

        System.out.print("Введите путь к файлу со ссылками (urls.txt): ");
        String fileName = scanner.nextLine();

        List<String> urls;

        try {
            urls = Files.readAllLines(Path.of(fileName))
                    .stream()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty())
                    .filter(line -> !line.startsWith("#"))
                    .toList();
        } catch (IOException e) {
            System.out.println("Ошибка чтения файла: " + e.getMessage());
            scanner.close();
            return;
        }

        if (urls.isEmpty()) {
            System.out.println("Список URL пуст!");
            scanner.close();
            return;
        }

        System.out.print("Введите максимальное количество потоков: ");

        int threads;

        try {
            threads = Integer.parseInt(scanner.nextLine());

            if (threads <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            System.out.println("Некорректное количество потоков!");
            scanner.close();
            return;
        }

        DownloadManager manager =
                new DownloadManager(threads, Path.of("downloads"));

        System.out.println("\nНачинаем загрузку файлов...\n");

        manager.start(urls);

        System.out.println("Команда отмены: cancel ID");
        System.out.println("Например: cancel 2");
        System.out.println("Ожидание завершения загрузок...\n");

        Thread commandThread = new Thread(() -> {
            while (!manager.isFinished()) {
                if (!scanner.hasNextLine()) {
                    break;
                }

                String command = scanner.nextLine().trim();

                if (command.startsWith("cancel ")) {
                    try {
                        int id = Integer.parseInt(
                                command.substring(7).trim()
                        );

                        if (manager.cancel(id)) {
                            System.out.println(
                                    "Запрос на отмену загрузки №" + id
                            );
                        } else {
                            System.out.println(
                                    "Загрузка №" + id + " не найдена "
                                    + "или уже завершена."
                            );
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Неверный ID!");
                    }
                }
            }
        });

        commandThread.setDaemon(true);
        commandThread.start();

        manager.awaitCompletion();

        System.out.println("\nВсе загрузки завершены.");

        DownloadReport.create(
                manager.getResults(),
                Path.of("report.txt")
        );

        System.out.println("Отчёт сохранён в report.txt");

        scanner.close();
    }
}