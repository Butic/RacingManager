package racingmanager;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

/** Проверяет обработчики панели поиска без открытия диалоговых окон. */
public class ApplicationTest {

    /** Последнее сообщение обработчика. */
    private String message;

    /** Вместо диалога тест сохраняет текст в поле message. */
    private final Application app = new Application() {
        @Override
        protected void showMessage(String text) {
            message = text;
        }
    };

    /** Создаёт независимый экземпляр для очередного теста. */
    public ApplicationTest() {
    }

    /** Проверяет реакцию кнопки «Найти». */
    @Test
    public void searchButton() {
        app.handleSearch();
        assertEquals("Кнопка поиска нажата.", message);
    }

    /** Проверяет ввод фамилии кириллицей. */
    @Test
    public void validName() {
        app.handleNameInput("Хэмилтон");
        assertEquals("Введено: Хэмилтон", message);
    }

    /** Проверяет обработку пустого поля. */
    @Test
    public void emptyName() {
        app.handleNameInput("");
        assertEquals("Имя гонщика не введено", message);
    }

    /** Проверяет строку из одних пробелов. */
    @Test
    public void spacesOnly() {
        app.handleNameInput("   ");
        assertEquals("Имя гонщика не введено", message);
    }

    /** Проверяет собственное исключение при вводе цифры в имени. */
    @Test
    public void digitInName() {
        app.handleNameInput("Норрис4");
        assertEquals("Имя гонщика не должно содержать цифры", message);
    }

    /** Проверяет повторный ввод и удаление пробелов по краям имени. */
    @Test
    public void correctedName() {
        app.handleNameInput("Норрис4");
        app.handleNameInput("  Ландо Норрис  ");
        assertEquals("Введено: Ландо Норрис", message);
    }
}
