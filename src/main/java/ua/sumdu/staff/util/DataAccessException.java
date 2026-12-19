package ua.sumdu.staff.util;

import java.sql.SQLException;

public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }

    public static DataAccessException from(String action, SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        String text = switch (state) {
            case "23505" -> "Запис з такими даними вже існує (порушено унікальність: "
                    + constraintHint(e) + ").";
            case "23503" -> "Операцію неможливо виконати: запис пов'язаний з іншими даними "
                    + "(наприклад, у підрозділі є працівники).";
            case "23502" -> "Не заповнено обов'язкове поле.";
            case "23514" -> "Значення не відповідає обмеженням БД (наприклад, від'ємна зарплата).";
            case "22001" -> "Введений текст задовгий для поля бази даних.";
            case "28P01", "28000" -> "Невірний логін або пароль.";
            case "3D000" -> "Базу даних з такою назвою не знайдено.";
            case "08001", "08006", "08004" -> "Не вдалося з'єднатися з сервером PostgreSQL. "
                    + "Перевірте хост, порт та чи запущено сервер.";
            default -> e.getMessage();
        };
        return new DataAccessException(action + ": " + text, e);
    }

    private static String constraintHint(SQLException e) {
        String msg = e.getMessage();
        if (msg != null && msg.contains("email")) return "e-mail";
        if (msg != null && msg.contains("department_name")) return "назва підрозділу";
        return "ключ";
    }
}
