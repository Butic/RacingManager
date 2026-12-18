package racingmanager;

import java.awt.FileDialog;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Класс для сохранения и загрузки данных приложения из XML-файлов.
 */
public class FileManager {

    /** Создаёт менеджер для чтения и записи таблицы гонщиков. */
    public FileManager() {
    }

    /**
     * Читает XML-файл и строит его DOM-представление в памяти.
     *
     * @param fileName путь к XML-файлу
     * @return документ с деревом XML-элементов
     * @throws ParserConfigurationException если не удалось настроить парсер
     * @throws SAXException если XML имеет неверный синтаксис
     * @throws IOException если не удалось прочитать файл
     */
    private Document readXml(String fileName)
            throws ParserConfigurationException, SAXException, IOException {
        // Фабрика создает парсер с нужными настройками.
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

        // Парсер читает файл и строит дерево документа.
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.parse(new File(fileName));

        // Объединяем соседние текстовые узлы и удаляем пустые текстовые узлы.
        document.getDocumentElement().normalize();
        return document;
    }

    /**
     * Копирует значения ячеек в потоке событий до передачи данных потоку записи.
     *
     * @param model модель таблицы гонщиков
     * @return копия текущих строк
     */
    public String[][] getRows(DefaultTableModel model) {
        String[][] data = new String[model.getRowCount()][3];
        for (int i = 0; i < data.length; i++) {
            for (int j = 0; j < 3; j++) {
                data[i][j] = model.getValueAt(i, j).toString();
            }
        }
        return data;
    }

    /**
     * Записывает копию строк в XML без обращения к компонентам Swing.
     *
     * @param fileName путь к новому файлу
     * @param data строки с именами, командами и очками
     * @throws ParserConfigurationException при ошибке создания документа
     * @throws TransformerException при ошибке преобразования XML
     * @throws IOException если файл нельзя записать
     */
    public void write(String fileName, String[][] data)
            throws ParserConfigurationException, TransformerException, IOException {
        // Создаем пустой DOM-документ и его корневой элемент.
        DocumentBuilder builder =
            DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document document = builder.newDocument();
        Element root = document.createElement("racers");
        document.appendChild(root);

        for (String[] row : data) {
            Element racer = document.createElement("racer");
            racer.setAttribute("name", row[0]);
            racer.setAttribute("team", row[1]);
            racer.setAttribute("points", row[2]);
            root.appendChild(racer);
        }

        // Создаем преобразователь DOM-дерева в текст XML.
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");

        // Записываем документ.
        try (FileWriter writer = new FileWriter(fileName, StandardCharsets.UTF_8)) {
            transformer.transform(new DOMSource(document), new StreamResult(writer));
        }
    }

    /**
     * Сохраняет данные таблицы гонщиков в XML-файл в кодировке UTF-8.
     *
     * @param parent главное окно приложения
     * @param model модель таблицы гонщиков
     */
    public void save(JFrame parent, DefaultTableModel model) {

        // Создание диалогового окна выбора файла для сохранения.
        FileDialog saveDialog = new FileDialog(
            parent,
            "Сохранение данных",
            FileDialog.SAVE
        );

        // Предлагаем имя файла по умолчанию.
        saveDialog.setFile("racers.xml");

        // Показываем окно выбора файла.
        saveDialog.setVisible(true);

        // Если пользователь нажал "Отмена", прекращаем выполнение метода.
        if (saveDialog.getFile() == null) {
            return;
        }

        // Формируем полный путь к выбранному файлу.
        String fileName =
            saveDialog.getDirectory() + saveDialog.getFile();

        try {

            write(fileName, getRows(model));

            JOptionPane.showMessageDialog(
                parent,
                "Данные успешно сохранены в XML"
            );

        } catch (ParserConfigurationException ex) {

            JOptionPane.showMessageDialog(
                parent,
                "Не удалось создать XML-документ"
            );

            ex.printStackTrace();

        } catch (TransformerException ex) {

            JOptionPane.showMessageDialog(
                parent,
                "Ошибка преобразования XML: " + ex.getMessage()
            );

            ex.printStackTrace();

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                parent,
                "Ошибка при сохранении файла"
            );

            ex.printStackTrace();
        }
    }

    /**
     * Читает и проверяет все записи до изменения таблицы.
     *
     * @param fileName путь к XML-файлу
     * @return строки с именем, командой и очками гонщика
     * @throws ParserConfigurationException при ошибке настройки парсера
     * @throws SAXException если нарушена структура XML
     * @throws IOException если файл нельзя прочитать
     */
    public String[][] read(String fileName)
            throws ParserConfigurationException, SAXException, IOException {
        // Читаем XML и получаем корневой элемент документа.
        Document document = readXml(fileName);
        Element root = document.getDocumentElement();
        if (!"racers".equals(root.getTagName())) {
            throw new SAXException("Ожидается корневой элемент <racers>");
        }

        // Находим элементы racer и подготавливаем строки таблицы.
        NodeList racers = root.getElementsByTagName("racer");
        String[][] data = new String[racers.getLength()][3];
        for (int i = 0; i < racers.getLength(); i++) {
            Element racer = (Element) racers.item(i);
            if (!racer.hasAttribute("name") || !racer.hasAttribute("team")
                    || !racer.hasAttribute("points")) {
                throw new SAXException(
                    "У каждого гонщика должны быть атрибуты name, team и points"
                );
            }

            data[i] = new String[] {
                racer.getAttribute("name"),
                racer.getAttribute("team"),
                racer.getAttribute("points")
            };
        }

        return data;
    }

    /**
     * Заменяет строки модели данными из файла в потоке событий Swing.
     *
     * @param model модель таблицы гонщиков
     * @param data новые строки таблицы
     */
    public void showData(DefaultTableModel model, String[][] data) {
        model.setRowCount(0);
        for (String[] row : data) {
            model.addRow(row);
        }
    }

    /**
     * Загружает данные гонщиков из XML-файла в таблицу.
     * При ошибке чтения или отсутствии обязательных атрибутов
     * сохраняет прежние данные таблицы.
     *
     * @param parent главное окно приложения
     * @param model модель таблицы гонщиков
     */
    public void load(JFrame parent, DefaultTableModel model) {

        // Создание диалогового окна выбора файла для загрузки.
        FileDialog loadDialog = new FileDialog(
            parent,
            "Загрузка данных",
            FileDialog.LOAD
        );

        // Задаем шаблон имени XML-файла.
        loadDialog.setFile("*.xml");

        // Показываем окно выбора файла.
        loadDialog.setVisible(true);

        // Если пользователь нажал "Отмена", прекращаем выполнение метода.
        if (loadDialog.getFile() == null) {
            return;
        }

        // Формируем полный путь к выбранному файлу.
        String fileName =
            loadDialog.getDirectory() + loadDialog.getFile();

        try {

            showData(model, read(fileName));

            JOptionPane.showMessageDialog(
                parent,
                "Данные успешно загружены из XML"
            );

        } catch (ParserConfigurationException ex) {

            JOptionPane.showMessageDialog(
                parent,
                "Не удалось настроить XML-парсер"
            );

            ex.printStackTrace();

        } catch (SAXException ex) {

            JOptionPane.showMessageDialog(
                parent,
                "Ошибка XML: " + ex.getMessage()
            );

            ex.printStackTrace();

        } catch (FileNotFoundException ex) {

            JOptionPane.showMessageDialog(
                parent,
                "Файл не найден"
            );

            ex.printStackTrace();

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                parent,
                "Ошибка при загрузке файла"
            );

            ex.printStackTrace();
        }
    }
}
