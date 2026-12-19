package ua.sumdu.staff.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorTest {
    @Test
    void acceptsUkrainianNamesWithApostropheAndHyphen() {
        assertEquals("Мар'яна", Validator.personName("  Мар'яна ", "Ім'я"));
        assertEquals("Анна-Марія", Validator.personName("Анна-Марія", "Ім'я"));
    }

    @Test
    void rejectsNamesWithDigitsOrEmpty() {
        assertThrows(ValidationException.class, () -> Validator.personName("Іван1", "Ім'я"));
        assertThrows(ValidationException.class, () -> Validator.personName("   ", "Ім'я"));
    }

    @Test
    void parsesSalaryWithCommaAndSpaces() {
        assertEquals(new BigDecimal("25000.50"), Validator.salary("25 000,5", "ЗП"));
        assertEquals(new BigDecimal("100.00"), Validator.salary("100", "ЗП"));
    }

    @Test
    void rejectsInvalidSalary() {
        assertThrows(ValidationException.class, () -> Validator.salary("-1", "ЗП"));
        assertThrows(ValidationException.class, () -> Validator.salary("abc", "ЗП"));
        assertThrows(ValidationException.class, () -> Validator.salary("10.555", "ЗП"));
        assertThrows(ValidationException.class, () -> Validator.salary("100000000", "ЗП"));
    }

    @Test
    void optionalSalaryAllowsEmpty() {
        assertNull(Validator.optionalSalary("", "ЗП"));
        assertNull(Validator.optionalSalary(null, "ЗП"));
    }

    @Test
    void salaryRangeMinMustNotExceedMax() {
        assertDoesNotThrow(() -> Validator.salaryRange(BigDecimal.ONE, BigDecimal.TEN));
        assertDoesNotThrow(() -> Validator.salaryRange(null, BigDecimal.TEN));
        assertThrows(ValidationException.class,
                () -> Validator.salaryRange(BigDecimal.TEN, BigDecimal.ONE));
    }

    @Test
    void validatesEmailAndPhone() {
        assertEquals("a.b@company.ua", Validator.email("A.B@Company.ua"));
        assertNull(Validator.email(""));
        assertThrows(ValidationException.class, () -> Validator.email("not-an-email"));
        assertEquals("+380501234567", Validator.phone("+380501234567"));
        assertThrows(ValidationException.class, () -> Validator.phone("12ab"));
    }

    @Test
    void hireDateCannotBeInFuture() {
        assertThrows(ValidationException.class, () -> Validator.hireDate(LocalDate.now().plusDays(1)));
        assertThrows(ValidationException.class, () -> Validator.hireDate(null));
        assertEquals(LocalDate.of(2020, 1, 1), Validator.hireDate(LocalDate.of(2020, 1, 1)));
    }

    @Test
    void validatesPort() {
        assertEquals(5432, Validator.port("5432"));
        assertThrows(ValidationException.class, () -> Validator.port("70000"));
        assertThrows(ValidationException.class, () -> Validator.port("abc"));
    }
}
