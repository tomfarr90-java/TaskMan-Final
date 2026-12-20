# 📋 TaskMan — Task Manager REST API


REST API сервис для управления задачами с JWT-аутентификацией, ролевой моделью доступа (`USER` / `ADMIN`), аналитикой, структурированным логированием и развёртыванием в Docker.

---

## 🛠 Стек технологий

* **Backend:** Java 17, Spring Boot 3.5 (Web, Data JPA, Security, Validation, Actuator)
* **Безопасность:** JWT (`jjwt` — Access & Refresh токены с ротацией в БД и автоочисткой)
* **БД:** PostgreSQL 15, Flyway, оптимизация индексами
* **Логи и метрики:** Spring Boot Actuator, Logback (**ECS JSON** для ELK), аудит HTTP-запросов
* **Тесты и DevOps:** JUnit 5, Mockito, MockMvc, Testcontainers, Docker Compose, GitHub Actions

---

## ✨ Возможности

* **Аутентификация:** регистрация, вход, обновление пары токенов (Rotation), выход (`/logout` и `/logout-all`).
* **Задачи (CRUD):** создание, просмотр, редактирование, смена статуса с валидацией переходов, удаление.
* **Фильтрация и статистика:** поиск по статусу и дедлайнам с пагинацией, сводка по статусам и выполненным за 7 дней (`/api/tasks/stats`).
* **Права доступа:** изоляция задач пользователей; полный доступ к задачам и метрикам для `ROLE_ADMIN`.

---

## 🚀 Быстрый запуск

1. Создайте `.env` на основе `.env.example` (формат строк **LF**):
   ```bash
   cp .env.example .env
   ```
2. Запустите приложение и PostgreSQL в Docker:
   ```bash
   docker compose up --build -d
   ```
   Сервис доступен на `http://localhost:8080`.

---

## 📡 Основные эндпоинты

### 🔐 Аутентификация (`/api/v1/auth`)
* `POST /register` — регистрация
* `POST /login` — вход (выдача Access + Refresh JWT)
* `POST /refresh` — обновление пары токенов
* `POST /logout` | `POST /logout-all` — выход с текущего или со всех устройств

### 📝 Задачи (`/api/tasks`) *(требуется `Bearer <token>`)*
* `GET /` — список задач (`?status=`, `?dueDateFrom=`, `?dueDateTo=`)
* `GET /{id}` | `POST /` | `PUT /{id}` | `DELETE /{id}` — базовый CRUD
* `PATCH /{id}/status` — изменение статуса (`NEW`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`, `CANCELLED`)
* `GET /stats` — статистика выполнения

### 📊 Мониторинг (`/actuator`)
* `GET /actuator/health` — статус сервиса (публичный)
* `GET /actuator/metrics` — метрики JVM, БД и HTTP (`ROLE_ADMIN`)

---

## 👨‍💻 Автор

**Дмитрий Васильев** — *Java University 61*