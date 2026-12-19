package ua.sumdu.staff.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DataSnapshot {
    private String application = "StaffManager";
    private int formatVersion = 1;
    private LocalDateTime exportedAt;
    private List<Department> departments = new ArrayList<>();
    private List<Employee> employees = new ArrayList<>();

    public DataSnapshot() {
    }

    public DataSnapshot(List<Department> departments, List<Employee> employees) {
        this.exportedAt = LocalDateTime.now().withNano(0);
        this.departments = new ArrayList<>(departments);
        this.employees = new ArrayList<>(employees);
    }

    public String getApplication() { return application; }
    public void setApplication(String application) { this.application = application; }

    public int getFormatVersion() { return formatVersion; }
    public void setFormatVersion(int formatVersion) { this.formatVersion = formatVersion; }

    public LocalDateTime getExportedAt() { return exportedAt; }
    public void setExportedAt(LocalDateTime exportedAt) { this.exportedAt = exportedAt; }

    public List<Department> getDepartments() { return departments; }
    public void setDepartments(List<Department> departments) { this.departments = departments; }

    public List<Employee> getEmployees() { return employees; }
    public void setEmployees(List<Employee> employees) { this.employees = employees; }
}
