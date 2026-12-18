package racingmanager;

import java.util.HashMap;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRXmlDataSource;

/**
 * Формирует таблицу PDF и список гонщиков HTML по двум шаблонам JRXML.
 */
public class ReportManager {

    /** Создаёт объект для формирования отчётов. */
    public ReportManager() {
    }

    /**
     * Выбирает элементы racer из XML, заполняет шаблон и сохраняет отчёт.
     *
     * @param xml путь к исходному XML-файлу
     * @param template путь к шаблону JRXML
     * @param output имя выходного файла с расширением .pdf или .html
     * @throws JRException если не удалось прочитать данные или создать отчёт
     * @throws IllegalArgumentException если формат файла не поддерживается
     */
    public void print(String xml, String template, String output) throws JRException {
        JRXmlDataSource data = new JRXmlDataSource(xml, "/racers/racer");
        JasperReport report = JasperCompileManager.compileReport(template);
        JasperPrint result = JasperFillManager.fillReport(report, new HashMap<>(), data);

        if (output.endsWith(".pdf")) {
            JasperExportManager.exportReportToPdfFile(result, output);
        } else if (output.endsWith(".html")) {
            JasperExportManager.exportReportToHtmlFile(result, output);
        } else {
            throw new IllegalArgumentException("Выберите формат PDF или HTML");
        }
    }

    /**
     * Строит оба варианта отчёта для исходной таблицы гонщиков.
     *
     * @throws JRException при ошибке чтения XML или записи отчётов
     */
    public void createReports() throws JRException {
        print("racers.xml", "reports/table.jrxml", "reports/racers.pdf");
        print("racers.xml", "reports/list.jrxml", "reports/racers.html");
    }
}
