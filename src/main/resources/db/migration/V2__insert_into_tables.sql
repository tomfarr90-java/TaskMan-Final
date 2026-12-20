INSERT INTO users (id, name, email, password, role, created_at)
VALUES (1, 'Александр Смирнов', 'smirnov@mail.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_ADMIN', NOW()),
       (2, 'Елена Кузнецова', 'kuznetsova@yandex.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (3, 'Дмитрий Попов', 'popov@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (4, 'Анна Васильева', 'vasileva@mail.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (5, 'Максим Петров', 'petrov@yandex.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (6, 'Ольга Соколова', 'sokolova@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (7, 'Иван Михайлов', 'mikhailov@mail.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (8, 'Мария Новикова', 'novikova@yandex.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (9, 'Артем Федоров', 'fedorov@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (10, 'Наталья Морозова', 'morozova@mail.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (11, 'Сергей Волков', 'volkov@yandex.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (12, 'Татьяна Алексеева', 'alekseeva@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (13, 'Андрей Лебедев', 'lebedev@mail.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (14, 'Екатерина Семенова', 'semenova@yandex.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (15, 'Николай Егоров', 'egorov@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (16, 'Юлия Павлова', 'pavlova@mail.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (17, 'Владимир Козлов', 'kozlov@yandex.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (18, 'Светлана Степанова', 'stepanova@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (19, 'Роман Николаев', 'nikolaev@mail.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW()),
       (20, 'Ирина Орлова', 'orlova@yandex.ru', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER', NOW());

-- Сдвигаем счетчик ID пользователей, чтобы регистрация новых через API начиналась с 21
SELECT setval(pg_get_serial_sequence('users', 'id'), (SELECT MAX(id) FROM users));

-- 2. Вставляем 20 задач, привязанных к пользователям
INSERT INTO tasks (title, description, due_date, status, user_id)
VALUES ('Продлить подписку Яндекс Плюс', 'Необходимо продлить подписку Яплюс 25.12.2026', '2026-12-25', 'NEW', 1),
       ('Сдать финальный проект JavaRush', 'Сдать финальный проект на платформе JavaRush до 24.12.2026', '2026-12-24', 'IN_PROGRESS', 1),
       ('Купить корм коту', 'Купить вкусный корм для кота Premium качества', '2026-12-20', 'COMPLETED', 2),
       ('Купить жене подарок на Новый год', 'Золотые серьги с топазами Sunlight', '2026-12-30', 'NEW', 3),
       ('Доделать ремонт в комнате', 'Поклеить обои и прикрутить плинтусы', '2026-12-22', 'IN_PROGRESS', 4),
       ('Записаться к стоматологу', 'Плановый осмотр и чистка перед праздниками', '2026-12-21', 'NEW', 5),
       ('Пройти ТО на автомобиль', 'Замена масла, фильтров и проверка тормозных колодок', '2026-12-23', 'ON_HOLD', 6),
       ('Оплатить коммунальные услуги', 'Передать показания счетчиков воды и электричества', '2026-12-25', 'COMPLETED', 7),
       ('Заказать продукты на новогодний стол', 'Составить список и оформить доставку в ВкусВилл', '2026-12-29', 'NEW', 8),
       ('Настроить Docker Compose для проекта', 'Добавить контейнеры для PostgreSQL и Redis', '2026-12-19', 'COMPLETED', 9),
       ('Подготовить годовой отчет', 'Свести статистику продаж за 4 квартал в презентацию', '2026-12-26', 'IN_PROGRESS', 10),
       ('Купить билеты на поезд в Санкт-Петербург', 'Взять билеты на Сапсан на январские каникулы', '2026-12-20', 'COMPLETED', 11),
       ('Разобрать зимний гардероб', 'Отдать пуховик в химчистку', '2026-12-24', 'CANCELLED', 12),
       ('Поздравить коллег с наступающим', 'Заказать пиццу и торт в офис на пятницу', '2026-12-25', 'NEW', 13),
       ('Обновить резюме на hh.ru', 'Добавить опыт работы со Spring Security и JWT', '2026-12-27', 'IN_PROGRESS', 14),
       ('Купить елку и гирлянды', 'Выбрать живую пихту на елочном базаре', '2026-12-28', 'NEW', 15),
       ('Прочитать книгу по архитектуре ПО', 'Дочитать главы про микросервисы и брокеры сообщений', '2026-12-31', 'ON_HOLD', 16),
       ('Продлить полис ОСАГО', 'Оформить электронный полис через приложение банка', '2026-12-23', 'NEW', 17),
       ('Сходить на тренировку в зал', 'Силовая тренировка и бассейн в 19:00', '2026-12-19', 'COMPLETED', 18),
       ('Настроить бэкапы базы данных', 'Написать cron-скрипт для автоматического дампа PostgreSQL', '2026-12-22', 'IN_PROGRESS', 19);