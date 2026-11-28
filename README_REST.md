# Blood Donation REST и React

## Быстрый запуск через Docker Compose

Из корня проекта:

```powershell
docker compose --env-file .env -f bloodcenter/src/main/java/ru/mirea/project/backend/docker-compose.yml up --build
```

Сервисы:
- PostgreSQL: `127.0.0.1:5432`;
- backend: `http://127.0.0.1:8080`;
- Swagger UI: `http://127.0.0.1:8080/swagger-ui.html`;
- health: `http://127.0.0.1:8080/actuator/health`.

Данные PostgreSQL сохраняются в именованном томе `blood_donor_pg`.

## Backend без Docker

```powershell
cd bloodcenter/src/main/java/ru/mirea/project/backend
mvn spring-boot:run
```

Тестовые учетные записи создаются seeder'ом:
- администратор: `admin` / `Admin12345`;
- донор: `donor@example.com` / `Donor12345`.

## React frontend

```powershell
cd bloodcenter/src/main/java/ru/mirea/project/frontend
npm install
npm run dev
```

Frontend доступен по адресу Vite, API проксируется на `http://localhost:8080`.

## Основные API

Основная сущность — заявка на донацию: `/api/donations-requests`.
Дополнительные CRUD: `/api/donors`, `/api/doctors`, `/api/examinations`, `/api/donations`, `/api/blood-batches`, `/api/blood-group`.

Аутентификация:
- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `POST /api/auth/logout`
- `GET /api/auth/me`
- `POST /api/auth/password`
