# tox-auth-service

Сервис аккаунтов и входа для [distributedAuthTest](https://github.com/ilyakosstin/distributedAuthTest). Он ведёт профили и браузерные сессии, выдаёт OAuth 2.0 / OpenID Connect токены и передаёт аватары файловому сервису.

![Клиент обращается к Auth, который хранит аккаунты и сессии в PostgreSQL, а аватары передаёт FS](assets/readme/architecture.svg)

## Что можно сделать

- Зарегистрироваться, войти и открыть настройки аккаунта через [веб-интерфейс](https://github.com/ilyakosstin/tox-auth-service/tree/client).
- Получить текущий профиль, изменить email или отображаемое имя, загрузить аватар.
- Запросить публичный профиль по UUID или получить несколько профилей одним запросом.
- Использовать Auth как OAuth 2.0 / OIDC-провайдера для клиентов файлов и постов.

## Архитектура

Сервер на Java 21 и Spring Boot разделяет обработку OAuth 2.0 / OIDC и работу приложения с формой входа, CSRF и сессией в двух цепочках Spring Security. `AccountService` управляет аккаунтами через JPA, а Spring Session JDBC хранит сессии в PostgreSQL. Отдельная ветка `client` содержит React-интерфейс на TanStack с формами регистрации и входа, настройками профиля и обрезкой аватара.

[Загрузка аватара](src/main/java/ru/ilya/auth/controller/AvatarUploadController.java) отправляет multipart-файл в FS через служебный OAuth-клиент. Auth хранит UUID каталога аватара в аккаунте, FS хранит файл и отдаёт его браузеру. Публичный контракт профиля берётся из [toxutils](https://github.com/ilyakosstin/toxutils).

| Маршрут | Назначение |
| --- | --- |
| `GET /api/csrf` | Получить токен CSRF для запросов интерфейса |
| `POST /api/register`, `POST /spring/login`, `POST /logout` | Регистрация, вход и завершение сессии |
| `GET /api/account` | Текущий профиль |
| `PATCH /api/account/email`, `PATCH /api/account/profileName` | Изменение email и отображаемого имени |
| `GET /api/account/{accountId}`, `GET /api/account/populate` | Публичный профиль и пакетная выборка по `ids` |
| `POST /api/avatar` | Загрузка аватара |
| `/oauth2/authorize`, `/oauth2/token`, `/oauth2/jwks`, `/userinfo` | Авторизация, выпуск токенов, ключи и данные пользователя |

## Локальный запуск

Из ветки `server` выполните `bash gradlew bootRun` с JDK 21. Для загрузки `ru.coffeetox:toxutils:1.3` задайте `GITHUB_USERNAME` и `GITHUB_TOKEN` с доступом на чтение пакета GitHub Packages. Подготовьте PostgreSQL, примените [SQL для сессий](postgres/init_scripts/01-session-init.sql) к базе Auth и задайте `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`. Конфигурация почты использует `MAIL_USERNAME` и `MAIL_PASSWORD`.

В отдельной копии ветки `client` выполните `npm ci` и `npm run dev`. Форма входа ожидается на `http://localhost:4004/login`, issuer — на `http://auth.local.test:9000`. Для аватаров нужен FS. Сверьте его URL и административные маршруты с [настройкой Auth](src/main/java/ru/ilya/auth/config/RestClientConfiguration.java). В текущем серверном коде Auth добавляет префикс `/admin`, а FS в основном репозитории объявляет эти маршруты без префикса.
