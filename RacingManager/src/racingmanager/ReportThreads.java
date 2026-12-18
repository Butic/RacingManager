package racingmanager;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.function.BiConsumer;

import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Организует загрузку гонщиков, запись изменений и создание HTML.
 * Потоки обмениваются копией таблицы и именем сохранённого файла.
 */
public class ReportThreads {

    /** Таблица формы, доступная только из потока событий Swing. */
    private final DefaultTableModel model;
    /** Изменяет доступность кнопок и текст в строке состояния. */
    private final BiConsumer<Boolean, String> status;
    /** Чтение и запись XML. */
    private final FileManager files = new FileManager();
    /** Строки, переданные кнопкой «Сохранить + HTML». */
    private final BlockingQueue<String[][]> edits = new ArrayBlockingQueue<>(1);
    /** Файл, запись которого успешно закончилась. */
    private final BlockingQueue<String> saved = new ArrayBlockingQueue<>(1);

    /**
     * Связывает рабочие потоки с формой.
     *
     * @param model модель таблицы гонщиков
     * @param status обработчик признака занятости и сообщения
     */
    public ReportThreads(DefaultTableModel model, BiConsumer<Boolean, String> status) {
        this.model = model;
        this.status = status;
    }

    /** Запускает три потока. Ожидание в очередях не мешает закрыть окно. */
    public void start() {
        status.accept(true, "Загрузка XML…");
        Thread load = new Thread(this::loadXml, "Загрузка");
        Thread edit = new Thread(() -> writeXml(load), "Запись");
        Thread report = new Thread(this::createHtml, "Отчёт");
        edit.setDaemon(true);
        report.setDaemon(true);
        load.start();
        edit.start();
        report.start();
    }

    /** Передаёт копию отредактированных строк из формы второму потоку. */
    public void save() {
        status.accept(true, "Сохранение XML…");
        edits.add(files.getRows(model));
    }

    /** Первый поток читает исходный XML и ждёт заполнения таблицы в Swing. */
    private void loadXml() {
        try {
            String[][] data = files.read("racers.xml");
            SwingUtilities.invokeAndWait(() -> {
                files.showData(model, data);
                status.accept(false, "Загружено строк: " + data.length);
            });
        } catch (Exception ex) {
            error(ex);
        }
    }

    /**
     * Второй поток ждёт загрузки, затем принимает изменения из формы.
     * Проверяет очки и передаёт имя XML только после успешной записи.
     *
     * @param load поток начальной загрузки
     */
    private void writeXml(Thread load) {
        try {
            load.join();
            while (true) {
                String[][] data = edits.take();
                try {
                    for (String[] row : data) {
                        row[2] = row[2].trim();
                        if (!row[2].matches("[0-9]+")) {
                            throw new IllegalArgumentException("Проверьте очки: " + row[0]);
                        }
                    }
                    String path = "racers-edited.xml";
                    files.write(path, data);
                    saved.add(path);
                } catch (Exception ex) {
                    error(ex);
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /** Третий поток строит HTML по файлу, полученному из очереди после записи. */
    private void createHtml() {
        try {
            while (true) {
                String xml = saved.take();
                try {
                    new ReportManager().print(xml, "reports/list.jrxml",
                            "reports/racers-edited.html");
                    SwingUtilities.invokeLater(() ->
                            status.accept(false, "Готово: reports/racers-edited.html"));
                } catch (Exception ex) {
                    error(ex);
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Возвращает управление форме после неудачной операции.
     *
     * @param ex причина ошибки
     */
    private void error(Exception ex) {
        SwingUtilities.invokeLater(() -> status.accept(false, "Ошибка: " + ex.getMessage()));
    }
}
