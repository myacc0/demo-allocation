# Модуль «Аллокация» — прототип, версия 0.1.0

Распределение расходов и доходов с объектов-доноров на получателей по связям и весам.
Приложение на Jmix 3.1.1, база данных — PostgreSQL 16.

## Что нужно

- Docker с Docker Compose.
- Доступ в интернет при сборке: к репозиторию Jmix, Maven Central, `nodejs.org` и реестру npm.

Репозиторий Jmix указан в `build.gradle`. Если сборка должна идти через ваш репозиторий — поправьте блок
`repositories`.

## Запуск

```bash
docker compose -f compose.stand.yaml up --build -d
```

Поднимаются два контейнера: база данных и приложение. Первая сборка занимает 5–10 минут, запуск — около
минуты. Затем откройте <http://localhost:8083>. Вход: `admin` / `admin`.

Лог приложения: `docker compose -f compose.stand.yaml logs -f app`.

Другой порт: `ALLOCATION_PORT=9090 docker compose -f compose.stand.yaml up --build -d`.

## Как проверить, что всё работает

1. «Справочники → Группы объектов». По очереди выберите группы `ATM_DN`, `ATM_NCR`, `FA`, `IA` и нажмите
   «Загрузить объекты».
   Без этого шага объекты загрузятся сами по расписанию, в 06:00.
2. «Модели аллокации». Выберите модель `ALM-D001`, период — октябрь 2026, нажмите «Запустить».
3. Вкладка «Журнал»: расчёт завершён, на третьем шаге распределено 324,7 млн.
4. «Результаты аллокации» и «Нераспределённое» — строки результата и остатки с причинами.

## Демо-данные

Вместе со схемой модуля создаются демо-данные: группы, объекты, связи, метрики, модель `ALM-D001` и схема
`dwh_stub`, которая заменяет хранилище. Данные синтетические.

Чтобы развернуть модуль без них (только схема и системные справочники), запустите на пустой базе:

```bash
ALLOCATION_DATA=none docker compose -f compose.stand.yaml up --build -d
```

## Остановка и сброс

```bash
docker compose -f compose.stand.yaml down       # остановить, данные сохранятся
docker compose -f compose.stand.yaml down -v    # остановить и удалить базу
```

## Настройки

Задаются переменными окружения контейнера `app` в `compose.stand.yaml`:

| Переменная | Назначение |
|---|---|
| `MAIN_DATASOURCE_URL` | адрес базы данных |
| `MAIN_DATASOURCE_USERNAME`, `MAIN_DATASOURCE_PASSWORD` | учётная запись базы |
| `MAIN_LIQUIBASE_CONTEXTS` | `demo` — с демо-данными, любое другое значение — без них |
| `STARROCKS_DATASOURCE_URL` | адрес StarRocks (DWH), по умолчанию `jdbc:mysql://host.docker.internal:9030/dwh?...` — StarRocks на машине, где запущен Docker |
| `STARROCKS_DATASOURCE_USERNAME`, `STARROCKS_DATASOURCE_PASSWORD` | учётная запись StarRocks |

Переменные StarRocks можно задать при запуске, например
`STARROCKS_DATASOURCE_URL='jdbc:mysql://dwh-host:9030/dwh?useSSL=false&serverTimezone=UTC' docker compose -f compose.stand.yaml up -d`.

## Загрузка объектов из StarRocks

Запрос загрузки авто-группы объектов («Справочники → Группы объектов», способ заполнения «Авто») выполняется
в StarRocks, диалект MySQL. Разрешён один оператор `SELECT` или `WITH ... SELECT`. Обязательные колонки:
`object_code`, `object_name`. Необязательные: `object_short_name`, `start_date`, `end_date`, `description`.

Пример: `SELECT id AS object_code, name AS object_name FROM department`.

Запросы метрик по-прежнему выполняются в схеме-заглушке `dwh_stub`. Запросы демо-групп `ATM_DN`, `ATM_NCR`,
`FA`, `IA` читают таблицы `dwh_stub`, которых в StarRocks нет: пока их не переписать под таблицы StarRocks,
загрузка этих групп завершится ошибкой.

Стенд рассчитан на PostgreSQL из `compose.stand.yaml`. Если подключаете свою базу — нужна версия 16 и
учётная запись с правом создавать схемы и роли.

## Это стенд для ознакомления, не промышленная установка

Перед промышленной эксплуатацией нужно:

- убрать подстановку логина и пароля на форме входа (`ui.login.defaultUsername`, `ui.login.defaultPassword`
  в `application.properties`);
- сменить пароль пользователя `admin` и пароль базы данных;
- отключить демо-данные.

## Запуск без Docker

Нужен JDK 25. База: `docker compose up -d` (PostgreSQL на порту 5440), приложение: `./gradlew bootRun`.
Тесты: `./gradlew test`, для них нужен запущенный Docker.
