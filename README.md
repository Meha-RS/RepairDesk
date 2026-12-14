# RepairDesk

Приложение для приёма устройств в ремонт на **Spring Boot 4.2.0** (JDK 25). Сотрудник регистрирует устройство и неисправность, назначает мастера, фиксирует результат ремонта и выдаёт устройство клиенту. Мастерская видит очередь и заявки, по которым истёк срок ремонта.

## Технологический стек
- JDK 25 (без preview-функций)
- Maven
- Spring Boot 4.2.0
- JUnit Jupiter
- Spring Web MVC, Validation

## Назначение дополнительных зависимостей
- `spring-boot-starter-webmvc` — REST-контроллеры и встроенный Tomcat.
- `spring-boot-starter-validation` — валидация входящих DTO (`@NotBlank`).
- `spring-boot-starter-webmvc-test` — `MockMvc` и `@AutoConfigureMockMvc` для тестов (в Spring Boot 4 вынесено в отдельный модуль).
- `spring-boot-starter-validation-test` — тестовая поддержка валидации.

## Сборка, запуск и тесты

```bash
# Сборка и запуск всех тестов (обязательная проверка по ТЗ)
mvn verify

# Запуск приложения
mvn spring-boot:run

# Запуск собранного jar
java -jar target/repair-desk-0.0.1-SNAPSHOT.jar
```

> **Windows PowerShell:** если `mvn` берёт не ту Java, задайте JDK 25:
> ```powershell
> $env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.4"
> ```

## Демо-данные
`DemoDataInitializer` при старте создаёт:
- 2 мастеров (ID 1 — «Иван Иванов», ID 2 — «Петр Петров»);
- 3 заявки: `RECEIVED` + `URGENT` (доступна для назначения), `IN_PROGRESS` + `NORMAL` (назначен мастер 1), `READY` + `NORMAL` (назначен мастер 2, ремонт завершён).

## Цепочка HTTP-запросов (от приёма до выдачи)

### 1. Приём заявки

**Linux/macOS/WSL:**
```bash
curl -s -X POST http://localhost:8080/tickets \
  -H "Content-Type: application/json" \
  -d '{"deviceName":"iPhone","issueDescription":"Broken screen","priority":"URGENT"}'
```

**Windows PowerShell:**
```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/tickets -ContentType "application/json" -Body '{"deviceName": "iPhone", "issueDescription": "Broken screen", "priority": "URGENT"}'
```

Возвращает `201 Created`, DTO заявки и заголовок `Location`.

### 2. Назначение мастера

**Linux/macOS/WSL:**
```bash
curl -s -X PATCH http://localhost:8080/tickets/4/status \
  -H "Content-Type: application/json" \
  -d '{"status":"IN_PROGRESS","technicianId":1}'
```

**Windows PowerShell:**
```powershell
Invoke-RestMethod -Method Patch -Uri http://localhost:8080/tickets/4/status -ContentType "application/json" -Body '{"status": "IN_PROGRESS", "technicianId": 1}'
```

### 3. Завершение ремонта

**Linux/macOS/WSL:**
```bash
curl -s -X PATCH http://localhost:8080/tickets/4/status \
  -H "Content-Type: application/json" \
  -d '{"status":"READY","resolution":"Screen replaced"}'
```

**Windows PowerShell:**
```powershell
Invoke-RestMethod -Method Patch -Uri http://localhost:8080/tickets/4/status -ContentType "application/json" -Body '{"status": "READY", "resolution": "Screen replaced"}'
```

### 4. Выдача устройства

**Linux/macOS/WSL:**
```bash
curl -s -X PATCH http://localhost:8080/tickets/4/status \
  -H "Content-Type: application/json" \
  -d '{"status":"ISSUED"}'
```

**Windows PowerShell:**
```powershell
Invoke-RestMethod -Method Patch -Uri http://localhost:8080/tickets/4/status -ContentType "application/json" -Body '{"status": "ISSUED"}'
```

### 5. Отчёт о загрузке

**Linux/macOS/WSL:**
```bash
curl -s http://localhost:8080/reports/workload
```

**Windows PowerShell:**
```powershell
Invoke-RestMethod -Uri http://localhost:8080/reports/workload
```

Возвращает JSON с `byStatus` (количество в каждом статусе, включая нули) и `overdueCount`.

### 6. Выгрузка CSV (выбранный модуль)

**Linux/macOS/WSL:**
```bash
curl -s http://localhost:8080/reports/workload/csv
cat reports/workload.csv
```

**Windows PowerShell:**
```powershell
Invoke-RestMethod -Uri http://localhost:8080/reports/workload/csv
Get-Content .\reports\workload.csv
```

Файл появится в `./reports/workload.csv`.

> **Примечание:** в PowerShell русский текст в теле запроса может отображаться в консоли как `?????` — это особенность кодировки терминала, внутри приложения и в JSON всё корректно.

## Пример отказа

Недопустимый переход (выдача без завершения ремонта).

**Linux/macOS/WSL:**
```bash
curl -i -s -X PATCH http://localhost:8080/tickets/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"ISSUED"}'
```

**Windows PowerShell:**
```powershell
Invoke-RestMethod -Method Patch -Uri http://localhost:8080/tickets/1/status -ContentType "application/json" -Body '{"status": "ISSUED"}'
```

Ответ: `409 Conflict`, формат Problem Details:
```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Cannot issue. Invalid status: RECEIVED",
  "instance": "/tickets/1/status",
  "code": "INVALID_TRANSITION"
}
```

Другие коды ошибок: `400 INVALID_REQUEST` (некорректный JSON, пустое обязательное поле, неизвестный статус/приоритет), `404 TICKET_NOT_FOUND` (неизвестная заявка), `404 TECHNICIAN_NOT_FOUND` (неизвестный мастер), `409 INVALID_TRANSITION` (недопустимый переход, в том числе проигравшее параллельное назначение).

## Переопределение YAML

По умолчанию в `application.yml`:
```yaml
repair:
  sla:
    normal: 48h
    urgent: 8h
```

Запуск с переопределением срочного SLA на 4 часа без пересборки:

**Linux/macOS/WSL:**
```bash
java -jar target/repair-desk-0.0.1-SNAPSHOT.jar --repair.sla.urgent=4h
```

**Windows PowerShell:**
```powershell
& "C:\Program Files\Java\jdk-25.0.4\bin\java.exe" -jar target/repair-desk-0.0.1-SNAPSHOT.jar --repair.sla.urgent=4h
```

Новая срочная заявка получит срок `receivedAt + 4h`, обычная — `receivedAt + 48h`. При недопустимой комбинации (например, `urgent=100h`) приложение останавливается с ошибкой:
```
IllegalStateException: Urgent SLA must be less than Normal SLA
```

## Выбранный модуль: «Файлы» (CSV)
- `GET /reports/workload/csv` формирует отчёт о загрузке в CSV (UTF-8).
- Каталог задаётся через `repair.report.dir` (по умолчанию `./reports`).
- Запись идёт во временный файл, затем публикуется атомарным перемещением (`StandardCopyOption.ATOMIC_MOVE`, `REPLACE_EXISTING`).
- При отсутствии поддержки атомарного перемещения возвращается `500`, ранее опубликованный отчёт остаётся нетронутым.
- Временный файл удаляется в случае ошибки.

Формат CSV:
```csv
Status,Count
RECEIVED,<n>
IN_PROGRESS,<n>
READY,<n>
ISSUED,<n>
OVERDUE,<n>
```

## Архитектура

Луковая архитектура, зависимости направлены внутрь:
- `domain` — сущности, правила переходов, интерфейсы репозиториев, доменные исключения (чистая Java, без Spring);
- `application` — прикладные сервисы (`TicketService`, `ReportExportService`), тестируются без Spring;
- `infrastructure` — реализации репозиториев в памяти (`ConcurrentHashMap`, `@Repository`);
- `web` — REST-контроллеры, DTO, маппер (`@Component`), глобальный обработчик ошибок (`@RestControllerAdvice`);
- `config` — `AppConfig` (`@Bean Clock`, `SlaValidator`, `TicketService`), `SlaProperties` (`@ConfigurationProperties`), демо-данные.

Правила переходов и расчёт срока реализованы в одном месте — в доменной сущности `Ticket` и в `TicketService` при создании. Атомарность назначения мастера обеспечивается в `InMemoryTicketRepository.assignTechnicianAtomically` через `ConcurrentHashMap.compute()`: ключ `ticketId` блокируется на время операции, поэтому при двух одновременных запросах ровно один успешно переводит заявку в `IN_PROGRESS`.

## Тесты

Запускаются через `mvn verify` — 18 тестов:
- **Unit** (`TicketServiceTest`, 7) — без Spring, фиксированный `Clock`: сроки, просрочка ровно в срок и после, полный цикл заявки, запрещённый переход, фильтры, отчёт с нулевыми значениями.
- **Web** (`TicketControllerTest`, 5) — MockMvc: 201 + Location, успешная смена статуса, 400/404/409 с проверкой поля `code`.
- **Интеграционный** (`IntegrationTest`, 2) — реальный HTTP на `RANDOM_PORT`, переопределение `repair.sla.urgent=4h`.
- **Конкурентный** (`ConcurrentAssignmentTest`, 1) — два потока синхронно назначают разных мастеров на одну заявку, проверяется ровно один успех и сохранение мастера успешной операции.
- **Модуль** (`ReportExportServiceTest`, 1) — CSV в UTF-8 через `@TempDir`.
- **Конфигурация** (`SlaValidationTest`, 1) — `ApplicationContextRunner`: недопустимая длительность останавливает запуск.
- **Smoke** (`RepairDeskApplicationTests`, 1) — контекст загружается.
