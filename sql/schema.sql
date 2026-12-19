DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS departments;

CREATE TABLE departments (
    department_id   SERIAL       PRIMARY KEY,
    department_name VARCHAR(100) NOT NULL UNIQUE,
    location        VARCHAR(100)
);

CREATE TABLE employees (
    employee_id   SERIAL        PRIMARY KEY,
    first_name    VARCHAR(50)   NOT NULL,
    last_name     VARCHAR(50)   NOT NULL,
    email         VARCHAR(100)  UNIQUE,
    phone         VARCHAR(20),
    position      VARCHAR(100)  NOT NULL,
    hire_date     DATE          NOT NULL,
    salary        NUMERIC(10,2) NOT NULL CHECK (salary >= 0),
    department_id INTEGER       NOT NULL
        REFERENCES departments (department_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE INDEX idx_employees_department ON employees (department_id);
CREATE INDEX idx_employees_first_name ON employees (LOWER(first_name));
CREATE INDEX idx_employees_salary     ON employees (salary);
