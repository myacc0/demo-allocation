# Модуль «Аллокация» — прототип, версия 0.1.0

Распределение расходов и доходов с объектов-доноров на получателей по связям и весам.
Приложение на Jmix 3.1.1, база данных — PostgreSQL 16.

## Что нужно

- Docker с Docker Compose.
- PostgreSQL 16 — внешняя база: стенд контейнер базы не создаёт. Учётной записи нужно право создавать схемы.
  Параметры подключения задайте в `.env` (см. «Настройки»).
- Доступ в интернет при сборке: к репозиторию Jmix, Maven Central, `nodejs.org` и реестру npm.

Репозиторий Jmix указан в `build.gradle`. Если сборка должна идти через ваш репозиторий — поправьте блок
`repositories`.

## Запуск

```bash
docker compose -f compose.stand.yaml up --build -d
```

Поднимается один контейнер — приложение; база данных внешняя. Первая сборка занимает 5–10 минут, запуск — около
минуты. Затем откройте <http://localhost:8083>. Вход: `admin` / `admin`.

Лог приложения: `docker compose -f compose.stand.yaml logs -f app`.

Другой порт: `ALLOCATION_PORT=9090 docker compose -f compose.stand.yaml up --build -d`.

## Данные при развёртывании

Стенд разворачивается на пустой базе: создаются схема модуля `alloc` и системные справочники (типы связей,
роли субъектов, периоды расчёта, типы значений метрик). Группы, объекты, связи, метрики и модели заводятся
в интерфейсе.

## Остановка и сброс

```bash
docker compose -f compose.stand.yaml down       # остановить приложение; данные во внешней базе сохраняются
```

## Настройки

Задаются в файле `.env` (там значения-заглушки) или переменными окружения при запуске — они перекрывают
значения из `.env`:

| Переменная | Назначение |
|---|---|
| `MAIN_DATASOURCE_URL` | адрес PostgreSQL, например `jdbc:postgresql://db-host:5432/allocation` (обязательна) |
| `MAIN_DATASOURCE_USERNAME`, `MAIN_DATASOURCE_PASSWORD` | учётная запись базы (обязательны) |
| `STARROCKS_DATASOURCE_URL` | адрес StarRocks (DWH), по умолчанию `jdbc:mysql://host.docker.internal:9030/dwh?...` — StarRocks на машине, где запущен Docker |
| `STARROCKS_DATASOURCE_USERNAME`, `STARROCKS_DATASOURCE_PASSWORD` | учётная запись StarRocks |

Переменные StarRocks можно задать при запуске, например
`STARROCKS_DATASOURCE_URL='jdbc:mysql://dwh-host:9030/dwh?useSSL=false&serverTimezone=UTC' docker compose -f compose.stand.yaml up -d`.

## Запросы к StarRocks

В StarRocks (диалект MySQL) выполняются запрос загрузки авто-группы объектов («Справочники → Группы объектов»,
способ заполнения «Авто») и запрос значений метрики («Метрики → Настройка метрик», способ расчёта «Скрипт»).
Разрешён один оператор `SELECT` или `WITH ... SELECT`.

Группа объектов. Обязательные колонки: `object_code`, `object_name`. Необязательные: `object_short_name`,
`start_date`, `end_date`, `description`. Пример:
`SELECT id AS object_code, name AS object_name FROM department`.

Метрика. Параметры `:period_start` и `:period_end` — границы периода расчёта. Колонки зависят от
гранулярности: `period_start` и `val` всегда, плюс `object_code` (объект), `linked_object_code` (связь),
`subject_code` (субъект). Пример:

```sql
SELECT CAST(date_trunc('month', order_date) AS date) AS period_start, SUM(total_sum) AS val
FROM orders
WHERE order_date >= :period_start AND order_date < DATE_ADD(:period_end, INTERVAL 1 DAY)
GROUP BY 1
```

Если колонка — `DATETIME`, условие `BETWEEN :period_start AND :period_end` теряет последний день периода
после полуночи: используйте `< DATE_ADD(:period_end, INTERVAL 1 DAY)`, как в примере.

Стенд подключается к внешней базе PostgreSQL: нужна версия 16 и учётная запись с правом создавать схемы.

## Это стенд для ознакомления, не промышленная установка

Перед промышленной эксплуатацией нужно:

- убрать подстановку логина и пароля на форме входа (`ui.login.defaultUsername`, `ui.login.defaultPassword`
  в `application.properties`);
- сменить пароль пользователя `admin` и пароль базы данных.

## Запуск без Docker

Нужен JDK 25. База: `docker compose up -d` (PostgreSQL на порту 5440), приложение: `./gradlew bootRun`.
Тесты: `./gradlew test`, для них нужен запущенный Docker.
