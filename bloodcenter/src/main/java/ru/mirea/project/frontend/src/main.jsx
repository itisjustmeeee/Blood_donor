import React, { useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import axios from "axios";
import "./styles.css";

const api = axios.create({ baseURL: "/api" });
api.interceptors.request.use((c) => {
  const t = localStorage.getItem("accessToken");
  if (t) c.headers.Authorization = `Bearer ${t}`;
  return c;
});

const requestStatus = {
  created: "создано",
  confirmed: "принято",
  completed: "завершено",
  cancelled: "отклонено",
};
const examinationStatus = {
  pending: "на рассмотрении",
  accepted: "допущен(а)",
  rejected: "не допущен(а)",
  cancelled: "отменена",
};
const donationType = {
  whole_blood: "цельная кровь",
  plasma: "плазма",
  platelets: "тромбоциты",
};
const donationResult = { successful: "успешно", unsuccessful: "отмена" };
const batchStatus = {
  available: "доступна",
  reserved: "зарезервирована",
  used: "использована",
  expired: "просрочена",
  disposed: "утилизирована",
};
const gender = { male: "мужской", female: "женский", other: "другой" };

function localize(v, map) {
  return map?.[String(v)] || v;
}

function App() {
  const [token, setToken] = useState(localStorage.getItem("accessToken"));
  const [me, setMe] = useState(null);
  const [tab, setTab] = useState("Заявки на донацию");
  useEffect(() => {
    if (token)
      api
        .get("/auth/me")
        .then((r) => setMe(r.data))
        .catch(() => {
          localStorage.removeItem("accessToken");
          setToken(null);
        });
  }, [token]);
  async function login(e) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    try {
      const r = await api.post("/auth/login", {
        username: f.get("username"),
        password: f.get("password"),
      });
      localStorage.setItem("accessToken", r.data.accessToken);
      localStorage.setItem("refreshToken", r.data.refreshToken);
      setToken(r.data.accessToken);
    } catch (e) {
      alert(e.response?.data?.message || "Ошибка входа");
    }
  }
  function logout() {
    localStorage.removeItem("accessToken");
    localStorage.removeItem("refreshToken");
    setToken(null);
    setMe(null);
  }
  if (!token)
    return (
      <main className="login">
        <div className="loginCard">
          <h1>Центр донорства крови</h1>
          <form onSubmit={login}>
            <label>
              Email / логин
              <input name="username" placeholder="example@mail.com" required />
            </label>
            <label>
              Пароль
              <input
                name="password"
                type="password"
                placeholder="Введите пароль"
                required
              />
            </label>
            <button className="primary" type="submit">
              Войти
            </button>
          </form>
        </div>
      </main>
    );
  const isDoctor = me?.roles?.includes("ROLE_ADMIN") || me?.roles?.includes("ROLE_DOCTOR");
  const isDonor = me?.roles?.includes("ROLE_DONOR");
  const tabs = ["Профиль", "Обследования", "Заявки на донацию"];
  if (isDonor) {
    tabs.push("Мои донации", "Статистика");
  }
  if (isDoctor) {
    tabs.push("Доноры", "Донации", "Партии крови", "Статистика");
  }
  if (isDoctor) tabs.push("Пользователи", "Справочники групп крови", "Аудит");
  return (
    <main className="shell">
      <header>
        <h1>Центр донорства крови</h1>
        <div>
          <span>{me?.fullName || "Пользователь"}</span>
          <button className="secondary" onClick={logout}>
            Выйти
          </button>
        </div>
      </header>
      <nav>
        {tabs.map((t) => (
          <button
            key={t}
            className={tab === t ? "active" : ""}
            onClick={() => setTab(t)}
          >
            {t}
          </button>
        ))}
      </nav>
      <section className="content">
        {tab === "Профиль" && <Profile me={me} />}{" "}
        {tab === "Заявки на донацию" && <Requests me={me} />}{" "}
        {tab === "Обследования" && (
          <Aux
            title="Обследования"
            endpoint="examinations"
            kind="examinations"
          />
        )}{" "}
        {tab === "Доноры" && (
          <Aux title="Доноры" endpoint="donors" kind="donors" />
        )}{" "}
        {tab === "Мои донации" && (
          <Aux title="Мои донации" endpoint="donations" kind="donations" />
        )}{" "}
        {tab === "Донации" && (
          <Aux title="Донации" endpoint="donations" kind="donations" />
        )}{" "}
        {tab === "Партии крови" && (
          <Aux title="Партии крови" endpoint="blood-batches" kind="batches" />
        )}{" "}
        {tab === "Статистика" && <Analytics />}{" "}
        {tab === "Пользователи" && <Users />}{" "}
        {tab === "Справочники групп крови" && <BloodGroups />}{" "}
        {tab === "Аудит" && <Audit />}
      </section>
    </main>
  );
}

function Profile({ me }) {
  return (
    <Panel title="Профиль">
      <div className="profile">
        <b>{me?.fullName}</b>
        <span>Логин: {me?.username}</span>
        <span>
          Роли:{" "}
          {me?.roles
            ?.map((r) =>
              r === "ROLE_ADMIN"
                ? "Врач / администратор"
                : r === "ROLE_DONOR"
                  ? "Донор"
                  : r,
            )
            .join(", ")}
        </span>
      </div>
    </Panel>
  );
}
function Panel({ title, children, actions }) {
  return (
    <>
      <div className="panelHead">
        <h2>{title}</h2>
        {actions}
      </div>
      {children}
    </>
  );
}

function Requests({ me }) {
  const isDonor = me?.roles?.includes("ROLE_DONOR");
  const [rows, setRows] = useState([]),
    [q, setQ] = useState(""),
    [status, setStatus] = useState(""),
    [urgent, setUrgent] = useState(""),
    [page, setPage] = useState(0),
    [total, setTotal] = useState(0);
  async function load() {
    const p = {
      q: q || undefined,
      status: status || undefined,
      urgent: urgent || undefined,
      page,
      size: 20,
    };
    const r = await api.get("/donations-requests", { params: p });
    setRows(r.data.content || []);
    setTotal(r.data.totalElements || 0);
  }
  useEffect(() => {
    load();
  }, [q, status, urgent, page]);
  async function remove(id) {
    if (confirm("Архивировать заявку на донацию?")) {
      await api.delete("/donations-requests/" + id);
      load();
    }
  }
  const labels = {
    externalCode: "Внешний номер",
    donorName: "Донор",
    donationDate: "Дата заявки",
    status: "Статус",
    bloodVolumeGoal: "Желаемый объём",
    calculatedPriority: "Приоритет",
  };
  return (
    <>
      <Panel
        title="Заявки на донацию"
        actions={
          isDonor && (
            <button
              className="primary"
              onClick={async () => {
                await api.post("/donations-requests", {
                  externalCode: "REQ-" + Date.now(),
                  donorId: me?.id,
                  donationDate: new Date().toISOString().slice(0, 10),
                  status: "created",
                  urgent: false,
                  priorityScore: 50,
                  bloodVolumeGoal: 450,
                  description: "Новая заявка",
                  tags: ["контроль"],
                });
                load();
              }}
            >
              Записаться на донацию
            </button>
          )
        }
      >
        <div className="filters">
          <input
            placeholder="Поиск по заявке или донору"
            value={q}
            onChange={(e) => setQ(e.target.value)}
          />
          <select value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">Все статусы</option>
            <option value="created">Создано</option>
            <option value="confirmed">Принято</option>
            <option value="completed">Завершено</option>
            <option value="cancelled">Отклонено</option>
          </select>
          <select value={urgent} onChange={(e) => setUrgent(e.target.value)}>
            <option value="">Все заявки</option>
            <option value="true">Срочные</option>
            <option value="false">Обычные</option>
          </select>
        </div>
        <Table
          rows={rows}
          columns={[
            "externalCode",
            "donorName",
            "donationDate",
            "status",
            "bloodVolumeGoal",
            "calculatedPriority",
          ]}
          labels={labels}
          format={(r) =>
            r === "status"
              ? (v) => localize(v, requestStatus)
              : r === "bloodVolumeGoal"
                ? (v) => (v ? `${v} мл` : "")
                : r === "calculatedPriority"
                  ? (v) =>
                      ({
                        HIGH: "высокий",
                        MEDIUM: "средний",
                        NORMAL: "обычный",
                        ARCHIVED: "архив",
                      })[v] || v
                  : null
          }
          actions={(r) => (
            <>
              <button
                onClick={() =>
                  api.post(`/donations-requests/${r.id}/restore`).then(load)
                }
              >
                Восстановить
              </button>
              <button className="danger" onClick={() => remove(r.id)}>
                В архив
              </button>
            </>
          )}
        />
        <Pager page={page} total={total} setPage={setPage} />
      </Panel>
    </>
  );
}

function Table({ rows, columns, labels = {}, format, actions }) {
  const formatValue = (key, value) => {
    if (format?.(key)) return format(key)(value);
    if (typeof value === "boolean") return value ? "Да" : "Нет";
    return String(value ?? "—");
  };
  return (
    <div className="tableWrap">
      <table>
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c}>{labels[c] || c}</th>
            ))}
            {actions && <th>Действия</th>}
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.id}>
              {columns.map((c) => (
                <td key={c}>{formatValue(c, r[c])}</td>
              ))}
              {actions && <td>{actions(r)}</td>}
            </tr>
          ))}
        </tbody>
      </table>
      {rows.length === 0 && <div className="empty">Нет данных</div>}
    </div>
  );
}
function Pager({ page, total, setPage }) {
  return (
    <div className="pager">
      <button disabled={page === 0} onClick={() => setPage(page - 1)}>
        Назад
      </button>
      <span>
        Страница {page + 1} · всего {total}
      </span>
      <button
        disabled={(page + 1) * 20 >= total}
        onClick={() => setPage(page + 1)}
      >
        Вперёд
      </button>
    </div>
  );
}

const auxLabels = {
  donors: {
    fullName: "ФИО",
    email: "Email",
    age: "Возраст",
    gender: "Пол",
    weight: "Вес",
    bloodGroup: "Группа крови",
    active: "Активен",
  },
  examinations: {
    donorName: "Донор",
    examinationDate: "Дата обследования",
    hemoglobin: "Гемоглобин",
    bloodPressure: "Давление",
    admissionStatus: "Статус",
    conclusion: "Заключение",
    requestId: "Заявка",
  },
  donations: {
    donationDate: "Дата донации",
    bloodVolume: "Объём",
    donationType: "Тип",
    result: "Результат",
    active: "Активна",
  },
  batches: {
    batchNumber: "Номер",
    bloodGroup: "Группа крови",
    preparationDate: "Заготовка",
    expirationDate: "Годна до",
    totalVolume: "Объём",
    status: "Статус",
    active: "Активна",
  },
};
function Aux({ title, endpoint, kind }) {
  const [rows, setRows] = useState([]);
  useEffect(() => {
    api.get("/" + endpoint).then((r) => setRows(r.data));
  }, [endpoint]);
  const keys = rows[0]
    ? Object.keys(rows[0])
        .filter((k) => typeof rows[0][k] !== "object")
        .filter((k) => k !== "id" && !k.toLowerCase().endsWith("id") && k !== "apiId")

    : [];
  const labels = auxLabels[kind] || {};
  return (
    <Panel title={title}>
      <Table
        rows={rows}
        columns={keys}
        labels={labels}
        format={(key) =>
          key === "gender"
            ? (v) => localize(v, gender)
            : key === "admissionStatus"
              ? (v) => localize(v, examinationStatus)
              : key === "donationType"
                ? (v) => localize(v, donationType)
                : key === "result"
                  ? (v) => localize(v, donationResult)
                  : key === "status"
                    ? (v) => localize(v, batchStatus)
                    : key === "bloodVolume" || key === "totalVolume"
                      ? (v) => (v ? `${v} мл` : "")
                      : key === "weight"
                        ? (v) => (v ? `${v} кг` : "")
                        : null
        }
      />
    </Panel>
  );
}

function Analytics() {
  const [d, setD] = useState(null);
  useEffect(() => {
    api.get("/analytics/summary").then((r) => setD(r.data));
  }, []);
  return (
    <Panel title="Статистика">
      {d ? (
        <div className="stats">
          <Stat label="Всего заявок" value={d.total} />
          <Stat label="Активные" value={d.active} />
          <Stat label="Архивные" value={d.archived} />
          <Stat label="Срочные" value={d.urgentCount} />
          <Stat label="Средний объем" value={d.averageBloodVolumeGoal} />
        </div>
      ) : (
        <p>Загрузка...</p>
      )}
    </Panel>
  );
}
function Stat({ label, value }) {
  return (
    <div className="stat">
      <b>{value}</b>
      <span>{label}</span>
    </div>
  );
}
function Users() {
  const [rows, setRows] = useState([]);
  useEffect(() => {
    api.get("/admin/users").then((r) => setRows(r.data.content || []));
  }, []);
  const labels = {
    username: "Логин",
    fullName: "ФИО",
    active: "Активна",
    temporaryPassword: "Временный пароль",
    roles: "Роли",
  };
  return (
    <Panel title="Управление пользователями">
      <Table
        rows={rows}
        columns={[
          "username",
          "fullName",
          "active",
          "temporaryPassword",
          "roles",
        ]}
        labels={labels}
      />
    </Panel>
  );
}
function BloodGroups() {
  const [rows, setRows] = useState([]);
  useEffect(() => {
    api.get("/blood-group").then((r) => setRows(r.data));
  }, []);
  return (
    <Panel title="Справочник групп крови">
      <Table
        rows={rows}
        columns={["code", "name", "enabled"]}
        labels={{ code: "Код", name: "Название", enabled: "Включена" }}
      />
    </Panel>
  );
}
function Audit() {
  const [rows, setRows] = useState([]);
  useEffect(() => {
    api.get("/admin/audit").then((r) => setRows(r.data.content || []));
  }, []);
  return (
    <Panel title="Журнал аудита">
      <Table
        rows={rows}
        columns={[
          "createdAt",
          "eventType",
          "entityType",
          "description",
          "correlationId",
        ]}
        labels={{
          createdAt: "Дата и время",
          eventType: "Событие",
          entityType: "Сущность",
          description: "Описание",
          correlationId: "Correlation ID",
        }}
      />
    </Panel>
  );
}

createRoot(document.getElementById("root")).render(<App />);
