# Blood donor application

Рабочее консольное и JavaFX-приложение находятся в каталоге `bloodcenter`.<br>
Оно использует пакетную структуру `ru.mirea.project`, PostgreSQL через JDBC и таблицы из classpath-ресурса `blood_donor.sql`.

## Структура проекта

- `bloodcenter` — исходное приложение (консоль + JavaFX + JDBC);
- `bloodcenter/src/main/java/ru/mirea/project/backend` — Spring Boot REST API + Flyway + JWT;
- `bloodcenter/src/main/java/ru/mirea/project/frontend` — React/Vite frontend;
- `.env.example` — пример переменных окружения;
- `.env` — локальные значения для запуска Docker Compose и backend.

## Запуск REST backend и React frontend

### Backend (локально)

Backend подключается к базе `blood_donor` по параметрам из
`bloodcenter/src/main/java/ru/mirea/project/backend/src/main/resources/database.properties`.
Их можно переопределить переменными `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME` и `SPRING_DATASOURCE_PASSWORD`.

```powershell
Set-Location bloodcenter/src/main/java/ru/mirea/project/backend
mvn spring-boot:run
```

Swagger UI: `http://127.0.0.1:8080/swagger-ui.html`.

### Frontend (локально)

```powershell
Set-Location bloodcenter/src/main/java/ru/mirea/project/frontend
npm install
npm run dev
```

### Backend + PostgreSQL через Docker Compose

```powershell
docker compose --env-file .env -f bloodcenter/src/main/java/ru/mirea/project/backend/docker-compose.yml up --build
```

## Подготовка базы данных

1. Установите PostgreSQL и запомните пароль пользователя, созданного при
   установке.
2. Настройте параметры подключения через переменные окружения:

- `BLOOD_DB_HOST`;
- `BLOOD_DB_PORT`;
- `BLOOD_DB_NAME`;
- `BLOOD_DB_USER`;
- `BLOOD_DB_PASSWORD`.

3. Запустите приложение:

- оно прочитает схему из classpath-ресурса `blood_donor.sql` и создаст базу при наличии права `CREATEDB`.

Например, в PowerShell перед запуском:

```powershell
$env:BLOOD_DB_HOST = "localhost"
$env:BLOOD_DB_PORT = "5432"
$env:BLOOD_DB_NAME = "blood_donor"
$env:BLOOD_DB_USER = "postgres"
$env:BLOOD_DB_PASSWORD = "пароль, указанный при установке PostgreSQL"
```

Если пароль неизвестен, его можно изменить в pgAdmin: **Login/Group Roles** -> нужный пользователь (обычно `postgres`) -> **Properties** -> **Definition** -> **Password**.<br>
Через SQL это выполняется командой под администратором:

```sql
ALTER USER postgres WITH PASSWORD 'новый_пароль';
```

Вместо `postgres` можно создать отдельного пользователя для приложения:

```sql
CREATE USER blood_app WITH PASSWORD 'пароль_приложения';
ALTER USER blood_app CREATEDB;
```

После этого укажите `blood_app` и его пароль в `BLOOD_DB_USER` и `BLOOD_DB_PASSWORD`.

## Запуск JavaFX-приложения

Из каталога `bloodcenter` настройте `src/main/resources/database.properties`:

```properties
db.url=jdbc:postgresql://localhost:5432/blood_donor
db.user=postgres
db.password=пароль_postgresql
```

Запустите приложение:

```powershell
mvn clean javafx:run
```

При запуске отображается окно загрузки, а подключение к PostgreSQL, создание
схемы и добавление тестовых данных выполняются в фоновом потоке. После этого
открывается FXML-окно входа. Самостоятельная регистрация доступна только
донорам, учётные записи врачей создаются заранее.

## Запуск консольного приложения

Из каталога `bloodcenter`:

```powershell
mvn compile
mvn exec:java
```

При запуске приложение проверяет наличие базы `blood_donor` в PostgreSQL.<br>
Если базы нет, она создаётся автоматически, после чего Инициализатор читает типы, таблицы и начальные партии из classpath-ресурса `blood_donor.sql`.<br>
При повторном запуске существующая база и схема не создаются заново.

Если в терминале IntelliJ IDEA русские символы отображаются как `����`, проверьте настройку **Settings | Editor | General | Console | Default Encoding**: должно быть выбрано `UTF-8`.<br>
Для встроенного терминала PowerShell в настройке **Settings | Tools | Terminal | Shell path** укажите `powershell.exe`.

```powershell
[Console]::InputEncoding = [System.Text.Encoding]::UTF8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
```

Приложение дополнительно принудительно использует UTF-8 для стандартного вывода и ввода.<br>
После изменения кода выполните `mvn clean compile`, чтобы пересобрать классы.

Консоль поддерживает:

- регистрацию и вход;
- создание записей на донацию;
- медицинские обследования;
- обработку результатов;
- просмотр групп крови;
- партий и выполненных донаций.

Донор и врач могут изменить дату записи на медицинское обследование или удалить запись.<br>
Изменение даты синхронно обновляет дату связанной заявки, а обследование, по которому уже оформлена донация, удалить нельзя.

В главном меню есть пункт **«Внести тестовые данные»**.<br>
Он добавляет идемпотентный набор:

- донора с семью обследованиями и несколькими донациями;
- донора с обследованием без донации;
- донора с положительным обследованием и донацией;
- донора с отклонённым обследованием;
- врача и всего десять записей на медицинское обследование (семь обследований принадлежат первому донору, три —
  остальным донорам. Повторный выбор пункта не дублирует записи).

Для тестовых пользователей используется пароль `password`, а email-адреса имеют домен `example.com`.

Проект разделён на слои:

- `ui` — консольный интерфейс и ввод/вывод;
- `service` — бизнес-правила и сценарии приложения;
- `repository` — JDBC-доступ к PostgreSQL;
- `model` — предметные модели;
- `exception` — бизнес- и доменные исключения;
- `util` — подключение к БД (`DatabaseManager`) и экспорт (`ExcelExporter`);
- `security` — хеширование паролей.

Для входа используется email.

Репозитории соответствуют таблицам:

- `blood_group`;
- `donor`;
- `donation_request`;
- `medical_examination`;
- `blood_batch`;
- `donation`.

Пароли сохраняются в `donor.password_hash` как SHA-256-хеш длиной 64 символа.<br>
Тестовые записи в SQL-файле используют пароль `password`.

При регистрации указывается возраст пользователя.<br>
В таблице `donor` используется поле `age`, а регистрация пользователей младше 18 лет запрещена.<br>
При запуске существующей базы приложение переносит значение из старого `birth_date` в возраст и удаляет устаревшее поле.

Актуальная ER-диаграмма находится в [`er-diagram.md`](er-diagram.md).
