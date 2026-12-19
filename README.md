# Облік працівників і підрозділів (курсова робота, варіант 3)

Десктопний застосунок на **Java 21 + JavaFX**, що працює з базою даних **PostgreSQL** через **JDBC**.

## Можливості

| Рівень | Функція |
|---|---|
| 60 балів | Підключення до PostgreSQL з логіном і паролем; перегляд, додавання, редагування, видалення працівників і підрозділів; перевірка введених даних; обробка помилок |
| 75 балів | Пошук працівників **за ім'ям** (або фрагментом), фільтр **за діапазоном заробітної плати**, **сортування за ЗП** (зростання/спадання) |
| 85 балів | **Переведення працівника** до іншого підрозділу; **фонд заробітної плати** вибраного підрозділу (сума, середня, мін., макс., частка) + діаграма за всіма підрозділами |
| 100 балів | **Експорт** підрозділів і працівників у JSON та **імпорт** з JSON (з попередньою валідацією й однією транзакцією) |

## Технології

- Java 21, JavaFX 21 (FXML, CSS, TableView, BarChart)
- JDBC + драйвер PostgreSQL 42.7, `PreparedStatement`, транзакції
- Jackson (JSON)
- JUnit 5 (29 тестів: валідація, сервіси з фейковим DAO, JSON, інтеграційні тести DAO)
- Maven

## Структура

```
src/main/java/ua/sumdu/staff/
├── MainApp.java, Launcher.java   – точка входу
├── model/    – Department, Employee, EmployeeFilter, PayrollSummary, DataSnapshot
├── dao/      – CrudDao<T,ID>, DepartmentDao, EmployeeDao, DataExchangeDao + JDBC-реалізації
├── service/  – DepartmentService, EmployeeService, DataExchangeService
├── ui/       – контролери FXML, діалоги, AppContext, Background, Alerts
└── util/     – ConnectionManager, Validator, JsonMapper, винятки
src/main/resources/ua/sumdu/staff/ui/ – login.fxml, main.fxml, style.css
sql/          – schema.sql, data.sql
docs/         – діаграми, скріншоти, приклади JSON
```

## Запуск

1. Створіть БД і заповніть її:
   ```bash
   createdb staff_db
   psql -d staff_db -f sql/schema.sql -f sql/data.sql
   ```
   > Якщо викладач видав власну БД з іншими назвами таблиць/стовпців — змініть SQL-константи в класах `JdbcEmployeeDao`, `JdbcDepartmentDao`, `JdbcDataExchangeDao`.
2. Запустіть застосунок:
   ```bash
   mvn javafx:run
   ```
   або зберіть jar: `mvn package` → `java -jar target/staff-manager-1.0.0-all.jar`
3. У вікні входу вкажіть хост, порт, назву БД, користувача й пароль PostgreSQL.

## Тести

```bash
mvn test
```
Інтеграційні тести DAO запускаються лише якщо задано змінні середовища (вони **перезаписують** вказану БД, тому використовуйте окрему тестову):
```bash
export STAFF_TEST_DB_URL=jdbc:postgresql://localhost:5432/staff_test
export STAFF_TEST_DB_USER=postgres
export STAFF_TEST_DB_PASSWORD=...
mvn test
```
