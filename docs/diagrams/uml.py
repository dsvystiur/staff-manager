# Генерує UML-діаграму класів у форматі Graphviz
def cls(name, stereo="", attrs=(), methods=(), color="#ffffff", head="#12355b"):
    esc = lambda s: s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
    rows = [f'<tr><td bgcolor="{head}"><font color="white">' + (f'<i>«{stereo}»</i><br/>' if stereo else '') + f'<b>{esc(name)}</b></font></td></tr>']
    rows.append('<tr><td align="left" balign="left">' + ('<br/>'.join(esc(a) for a in attrs) if attrs else ' ') + '</td></tr>')
    rows.append('<tr><td align="left" balign="left">' + ('<br/>'.join(esc(m) for m in methods) if methods else ' ') + '</td></tr>')
    return f'<<table border="0" cellborder="1" cellspacing="0" cellpadding="4" bgcolor="{color}" color="#12355b">' + ''.join(rows) + '</table>>'

N = {}
N['Department'] = cls('Department', '', ['- id: Integer','- name: String','- location: String'], ['+ getters / setters','+ toString(): String'])
N['Employee'] = cls('Employee', '', ['- id: Integer','- firstName, lastName: String','- email, phone, position: String','- hireDate: LocalDate','- salary: BigDecimal','- departmentId: Integer','- departmentName: String'], ['+ getFullName(): String','+ getters / setters'])
N['EmployeeFilter'] = cls('EmployeeFilter', 'record', ['nameQuery: String','minSalary, maxSalary: BigDecimal','departmentId: Integer','salarySort: SortOrder'], ['+ empty(): EmployeeFilter'])
N['PayrollSummary'] = cls('PayrollSummary', 'record', ['departmentName: String','employeeCount: int','totalFund, averageSalary: BigDecimal','minSalary, maxSalary: BigDecimal'], [])
N['DataSnapshot'] = cls('DataSnapshot', '', ['- exportedAt: LocalDateTime','- departments: List<Department>','- employees: List<Employee>'], [])

H2="#1f5fa8"
N['CrudDao'] = cls('CrudDao<T, ID>', 'interface', [], ['+ findAll(): List<T>','+ findById(id: ID): Optional<T>','+ insert(e: T): ID','+ update(e: T): boolean','+ delete(id: ID): boolean'], head=H2)
N['DepartmentDao'] = cls('DepartmentDao', 'interface', [], ['+ countEmployees(id: int): int'], head=H2)
N['EmployeeDao'] = cls('EmployeeDao', 'interface', [], ['+ findByFilter(f: EmployeeFilter): List<Employee>','+ updateDepartment(empId, deptId): boolean','+ payrollByDepartment(id): Optional<PayrollSummary>','+ payrollForAllDepartments(): List<PayrollSummary>'], head=H2)
N['DataExchangeDao'] = cls('DataExchangeDao', 'interface', [], ['+ merge(depts, emps): ImportResult'], head=H2)
N['ConnectionProvider'] = cls('ConnectionProvider', 'interface', [], ['+ getConnection(): Connection'], head=H2)
N['JdbcDepartmentDao'] = cls('JdbcDepartmentDao', '', ['- connections: ConnectionProvider'], ['SQL через PreparedStatement'])
N['JdbcEmployeeDao'] = cls('JdbcEmployeeDao', '', ['- connections: ConnectionProvider'], ['- escapeLike(s): String','- map(rs: ResultSet): Employee'])
N['JdbcDataExchangeDao'] = cls('JdbcDataExchangeDao', '', ['- connections: ConnectionProvider'], ['транзакція: commit / rollback'])

H3="#2e7d4f"
N['DepartmentService'] = cls('DepartmentService', '', ['- dao: DepartmentDao'], ['+ getAll()','+ save(d: Department)','+ delete(d: Department)','+ validate(d) {static}'], head=H3)
N['EmployeeService'] = cls('EmployeeService', '', ['- dao: EmployeeDao'], ['+ search(f: EmployeeFilter)','+ save(e) / delete(e)','+ transfer(e: Employee, to: Department)','+ payroll(d: Department): PayrollSummary','+ validate(e) {static}'], head=H3)
N['DataExchangeService'] = cls('DataExchangeService', '', ['- departmentDao, employeeDao','- exchangeDao: DataExchangeDao'], ['+ exportTo(file: Path): DataSnapshot','+ importFrom(file: Path): ImportResult','+ validate(s: DataSnapshot) {static}'], head=H3)

H4="#8a4b0f"
N['MainApp'] = cls('MainApp', '', [], ['+ start(stage: Stage)','- showLogin() / showMain()'], head=H4)
N['AppContext'] = cls('AppContext', '', ['- departmentService','- employeeService','- dataExchangeService'], [], head=H4)
N['LoginController'] = cls('LoginController', 'FXML controller', ['- hostField, portField, …'], ['- onConnect()'], head=H4)
N['MainController'] = cls('MainController', 'FXML controller', ['- employeeTable: TableView','- departmentTable: TableView','- payrollChart: BarChart'], ['- onSearch() / onTransfer()','- onCalculatePayroll()','~ exportTo(f) / importFrom(f)'], head=H4)
N['FormDialog'] = cls('FormDialog<T>', 'abstract', [], ['# buildResult(): T {abstract}'], head=H4)
N['EmployeeDialog'] = cls('EmployeeDialog', '', [], ['# buildResult(): Employee'], head=H4)
N['DepartmentDialog'] = cls('DepartmentDialog', '', [], ['# buildResult(): Department'], head=H4)
N['TransferDialog'] = cls('TransferDialog', '', [], ['# buildResult(): Department'], head=H4)

H5="#5b6675"
N['ConnectionManager'] = cls('ConnectionManager', 'singleton', ['- url, user: String','- password: char[]'], ['+ getInstance()','+ configure(url, user, pwd)','+ getConnection(): Connection'], head=H5)
N['Validator'] = cls('Validator', 'utility', [], ['+ personName(), email(), phone()','+ salary(), salaryRange()','+ hireDate()'], head=H5)

out = ['digraph UML {',
 'graph [rankdir=TB, bgcolor="white", nodesep=0.35, ranksep=0.55, fontname="DejaVu Sans", newrank=true, pad=0.3];',
 'node [shape=plain, fontname="DejaVu Sans", fontsize=10];',
 'edge [fontname="DejaVu Sans", fontsize=9, color="#333333"];']
groups = {
 'ui': ('пакет ui', ['MainApp','AppContext','LoginController','MainController','FormDialog','EmployeeDialog','DepartmentDialog','TransferDialog'], '#fbf3ea'),
 'service': ('пакет service', ['DepartmentService','EmployeeService','DataExchangeService'], '#eaf6ef'),
 'dao': ('пакет dao', ['CrudDao','DepartmentDao','EmployeeDao','DataExchangeDao','ConnectionProvider','JdbcDepartmentDao','JdbcEmployeeDao','JdbcDataExchangeDao'], '#eaf1fb'),
 'model': ('пакет model', ['Department','Employee','EmployeeFilter','PayrollSummary','DataSnapshot'], '#f2f4f7'),
 'util': ('пакет util', ['ConnectionManager','Validator'], '#f2f4f7'),
}
for key,(label,names,bg) in groups.items():
    out.append(f'subgraph cluster_{key} {{ label="{label}"; style="rounded,filled"; fillcolor="{bg}"; color="#9aa7b5"; fontsize=12;')
    for n in names: out.append(f'  {n} [label={N[n]}];')
    out.append('}')
real = lambda a,b: out.append(f'{b} -> {a} [dir=back, arrowtail=onormal, style=dashed];')
inh  = lambda a,b: out.append(f'{b} -> {a} [dir=back, arrowtail=onormal];')
assoc= lambda a,b,l='': out.append(f'{a} -> {b} [arrowhead=vee, label="{l}"];')
dep  = lambda a,b,l='': out.append(f'{a} -> {b} [arrowhead=vee, style=dashed, color="#888888", label="{l}"];')
comp = lambda a,b: out.append(f'{b} -> {a} [dir=back, arrowtail=diamond, arrowhead=none];')
inh('DepartmentDao','CrudDao'); inh('EmployeeDao','CrudDao')
real('JdbcDepartmentDao','DepartmentDao'); real('JdbcEmployeeDao','EmployeeDao'); real('JdbcDataExchangeDao','DataExchangeDao')
for d in ['JdbcDepartmentDao','JdbcEmployeeDao','JdbcDataExchangeDao']: assoc(d,'ConnectionProvider')
assoc('DepartmentService','DepartmentDao'); assoc('EmployeeService','EmployeeDao')
assoc('DataExchangeService','DataExchangeDao'); dep('DataExchangeService','DepartmentDao'); dep('DataExchangeService','EmployeeDao')
inh('EmployeeDialog','FormDialog'); inh('DepartmentDialog','FormDialog'); inh('TransferDialog','FormDialog')
comp('AppContext','DepartmentService'); comp('AppContext','EmployeeService'); comp('AppContext','DataExchangeService')
assoc('MainController','AppContext'); dep('MainApp','MainController','створює'); dep('MainApp','LoginController','створює')
dep('MainController','EmployeeDialog'); dep('MainController','TransferDialog'); dep('MainController','DepartmentDialog')
dep('LoginController','ConnectionManager'); dep('AppContext','ConnectionManager')
dep('EmployeeService','Validator'); dep('JdbcEmployeeDao','Employee'); dep('JdbcEmployeeDao','PayrollSummary'); dep('JdbcDepartmentDao','Department')
dep('EmployeeDao','EmployeeFilter')
out.append('DataSnapshot -> Department [arrowhead=odiamond, dir=back, arrowtail=odiamond, arrowhead=vee, label="0..*"];')
out.append('DataSnapshot -> Employee [dir=back, arrowtail=odiamond, arrowhead=vee, label="0..*"];')
out.append('Employee -> Department [arrowhead=vee, label="departmentId"];')
out.append('}')
open('uml.dot','w').write('\n'.join(out))
