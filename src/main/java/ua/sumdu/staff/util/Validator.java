package ua.sumdu.staff.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

public final class Validator {
    private static final Pattern NAME = Pattern.compile("^[\\p{L}][\\p{L}'’ʼ\\- ]{0,49}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9 ()-]{7,20}$");
    public static final BigDecimal MAX_SALARY = new BigDecimal("99999999.99");

    private Validator() {
    }

    public static String requireText(String value, String field, int maxLength) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            throw new ValidationException("Поле «" + field + "» не може бути порожнім.");
        }
        if (v.length() > maxLength) {
            throw new ValidationException("Поле «" + field + "» має містити не більше " + maxLength + " символів.");
        }
        return v;
    }

    public static String optionalText(String value, String field, int maxLength) {
        String v = value == null ? "" : value.trim();
        if (v.length() > maxLength) {
            throw new ValidationException("Поле «" + field + "» має містити не більше " + maxLength + " символів.");
        }
        return v.isEmpty() ? null : v;
    }

    public static String personName(String value, String field) {
        String v = requireText(value, field, 50);
        if (!NAME.matcher(v).matches()) {
            throw new ValidationException("Поле «" + field + "» може містити лише літери, апостроф, дефіс і пробіл.");
        }
        return v;
    }

    public static String email(String value) {
        String v = optionalText(value, "E-mail", 100);
        if (v != null && !EMAIL.matcher(v).matches()) {
            throw new ValidationException("Некоректний формат e-mail (приклад: name@company.ua).");
        }
        return v == null ? null : v.toLowerCase();
    }

    public static String phone(String value) {
        String v = optionalText(value, "Телефон", 20);
        if (v != null && !PHONE.matcher(v).matches()) {
            throw new ValidationException("Некоректний номер телефону (приклад: +380501234567).");
        }
        return v;
    }

    public static BigDecimal salary(String value, String field) {
        String v = requireText(value, field, 20).replaceAll("[\\s\u00A0]", "").replace(',', '.');
        BigDecimal result;
        try {
            result = new BigDecimal(v);
        } catch (NumberFormatException e) {
            throw new ValidationException("Поле «" + field + "» має бути числом (наприклад, 25000.50).");
        }
        return checkSalary(result, field);
    }

    public static BigDecimal optionalSalary(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return salary(value, field);
    }

    public static BigDecimal checkSalary(BigDecimal value, String field) {
        if (value == null) {
            throw new ValidationException("Поле «" + field + "» не може бути порожнім.");
        }
        if (value.signum() < 0) {
            throw new ValidationException("Поле «" + field + "» не може бути від'ємним.");
        }
        if (value.compareTo(MAX_SALARY) > 0) {
            throw new ValidationException("Поле «" + field + "» перевищує допустиме значення " + MAX_SALARY + ".");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Поле «" + field + "» може мати не більше двох знаків після коми.");
        }
        return value.setScale(2, java.math.RoundingMode.UNNECESSARY);
    }

    public static void salaryRange(BigDecimal min, BigDecimal max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new ValidationException("Мінімальна зарплата не може перевищувати максимальну.");
        }
    }

    public static LocalDate hireDate(LocalDate date) {
        if (date == null) {
            throw new ValidationException("Вкажіть дату прийняття на роботу.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException("Дата прийняття на роботу не може бути в майбутньому.");
        }
        if (date.isBefore(LocalDate.of(1950, 1, 1))) {
            throw new ValidationException("Дата прийняття на роботу занадто давня.");
        }
        return date;
    }

    public static <T> T required(T value, String field) {
        if (value == null) {
            throw new ValidationException("Оберіть значення поля «" + field + "».");
        }
        return value;
    }

    public static int port(String value) {
        try {
            int p = Integer.parseInt(value.trim());
            if (p < 1 || p > 65535) throw new NumberFormatException();
            return p;
        } catch (NumberFormatException | NullPointerException e) {
            throw new ValidationException("Порт має бути цілим числом від 1 до 65535.");
        }
    }
}
