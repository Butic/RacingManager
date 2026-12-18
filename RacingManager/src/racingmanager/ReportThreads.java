package racingmanager;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.function.BiConsumer;

import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Организует загрузку гонщиков, запись изменений и создание HTML.
 * Потоки обмениваются копией таблицы и именем сохранённого файла.
 * Уровень INFO отмечает выполненные операции, DEBUG показывает обмен данными,
 * а WARN сообщает об ошибках и прерывании потоков.
 */
public class ReportThreads {

    /** Журнал трёх потоков. Для подробной записи задайте -Dracing.level=DEBUG. */
    private static final Logger log = LogManager.getLogger(ReportThreads.class);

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

    /** Отмечает в журнале запуск потоков загрузки, записи и построения отчёта. */
    public void start() {
        log.info("Запуск трёх потоков");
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

    /** В режиме DEBUG фиксирует число строк, переданных на запись из формы. */
    public void save() {
        log.debug("Передано строк из формы: {}", model.getRowCount());
        status.accept(true, "Сохранение XML…");
        edits.add(files.getRows(model));
    }

    /** Записывает имя исходного файла и число строк, выведенных в форму. */
    private void loadXml() {
        try {
            log.debug("Чтение racers.xml");
            String[][] data = files.read("racers.xml");
            SwingUtilities.invokeAndWait(() -> {
                files.showData(model, data);
                log.info("В таблицу загружено строк: {}", data.length);
                status.accept(false, "Загружено строк: " + data.length);
            });
        } catch (Exception ex) {
            error(ex);
        }
    }

    /**
     * Второй поток ждёт загрузки, затем принимает изменения из формы.
     * Проверяет очки и передаёт имя XML только после успешной записи.
     * DEBUG показывает ожидание данных, INFO подтверждает запись файла.
     *
     * @param load поток начальной загрузки
     */
    private void writeXml(Thread load) {
        try {
            load.join();
            while (true) {
                log.debug("Ожидание изменений в таблице");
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
                    log.info("Сохранён файл {}", path);
                    saved.add(path);
                } catch (Exception ex) {
                    error(ex);
                }
            }
        } catch (InterruptedException ex) {
            log.warn("Запись прервана");
            Thread.currentThread().interrupt();
        }
    }

    /** Отмечает получение XML и успешное формирование HTML по шаблону. */
    private void createHtml() {
        try {
            while (true) {
                String xml = saved.take();
                try {
                    log.debug("Данные из {}, шаблон list.jrxml", xml);
                    new ReportManager().print(xml, "reports/list.jrxml",
                            "reports/racers-edited.html");
                    log.info("Создан reports/racers-edited.html");
                    SwingUtilities.invokeLater(() ->
                            status.accept(false, "Готово: reports/racers-edited.html"));
                } catch (Exception ex) {
                    error(ex);
                }
            }
        } catch (InterruptedException ex) {
            log.warn("Построение отчёта прервано");
            Thread.currentThread().interrupt();
        }
    }

    /**
     * На уровне WARN сообщает причину ошибки и возвращает управление форме.
     *
     * @param ex причина ошибки
     */
    private void error(Exception ex) {
        log.warn("Операция отменена. {}", ex.getMessage());
        SwingUtilities.invokeLater(() -> status.accept(false, "Ошибка: " + ex.getMessage()));
    }
}
