package ua.sumdu.staff.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.staff.model.DataSnapshot;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.util.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataExchangeServiceTest {
    private static DataSnapshot sample() {
        Department d = new Department(1, "Бухгалтерія", "Суми");
        Employee e = new Employee(10, "Олена", "Коваленко", "o.k@company.ua", "+380501112233",
                "Бухгалтер", LocalDate.of(2019, 9, 1), new BigDecimal("26500.00"), 1);
        e.setDepartmentName("Бухгалтерія");
        return new DataSnapshot(List.of(d), List.of(e));
    }

    @Test
    void jsonRoundTripPreservesData() throws Exception {
        String json = DataExchangeService.toJson(sample());
        assertTrue(json.contains("\"hireDate\" : \"2019-09-01\""), json);
        assertFalse(json.contains("fullName"));

        DataSnapshot back = DataExchangeService.parse(json);
        assertEquals(1, back.getDepartments().size());
        Employee e = back.getEmployees().get(0);
        assertEquals("Коваленко", e.getLastName());
        assertEquals(LocalDate.of(2019, 9, 1), e.getHireDate());
        assertEquals(0, new BigDecimal("26500").compareTo(e.getSalary()));
        assertDoesNotThrow(() -> DataExchangeService.validate(back));
    }

    @Test
    void malformedJsonGivesReadableError() {
        ValidationException ex = assertThrows(ValidationException.class,
                () -> DataExchangeService.parse("{ not json"));
        assertTrue(ex.getMessage().startsWith("Файл не є коректним JSON"));
    }

    @Test
    void employeeReferencingMissingDepartmentIsRejected() {
        DataSnapshot s = sample();
        s.getEmployees().get(0).setDepartmentId(99);
        ValidationException ex = assertThrows(ValidationException.class, () -> DataExchangeService.validate(s));
        assertTrue(ex.getMessage().contains("99"));
    }

    @Test
    void invalidRecordIsReportedWithPosition() {
        DataSnapshot s = sample();
        s.getEmployees().get(0).setSalary(new BigDecimal("-1"));
        ValidationException ex = assertThrows(ValidationException.class, () -> DataExchangeService.validate(s));
        assertTrue(ex.getMessage().startsWith("Працівник №1"));
    }

    @Test
    void duplicateDepartmentIdsAreRejected() {
        DataSnapshot s = sample();
        s.getDepartments().add(new Department(1, "Інший", null));
        assertThrows(ValidationException.class, () -> DataExchangeService.validate(s));
    }

    @Test
    void emptyFileIsRejected() {
        assertThrows(ValidationException.class, () -> DataExchangeService.validate(new DataSnapshot()));
    }
}
