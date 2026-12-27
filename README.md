# tox-auth

Tox.ID управляет аккаунтами экосистемы и выдаёт токены OAuth 2.0 / OpenID Connect. Spring Boot работает с PostgreSQL. React-интерфейс собран из исходников в [frontend](frontend). Клиент и сервер запускаются одним [Docker Compose](docker-compose.yml).

- `/login` и `/register` открывают формы входа и регистрации.
- `/account/settings` позволяет менять логин, имя, описание, почту и аватар.
- `GET /api/account` возвращает общие и личные поля владельца. Пакетное чтение и поиск требуют access token с разрешением `account.read` или `account.lookup`.
- `POST /api/avatar` обновляет изображение в PostgreSQL. `GET /api/account/{uuid}/avatar` отдаёт байты аватара с `ETag` и поддерживает `304 Not Modified`.
- Клиент `coffeetox-web` использует Authorization Code + PKCE. `coffeetox-backend` использует Client Credentials для поиска аккаунтов.
- Подтверждение почты, её смена и восстановление пароля используют одноразовые ссылки. Сессии входа и аватары сохраняются в PostgreSQL, ключ подписи JWT находится в отдельном Docker-томе.

## Импорт аккаунтов CoffeeTox

Инициализация PostgreSQL на общем стенде TOX загружает профили и аватары из подготовленного SQL в `migration/migrated_data/tox-auth/` рабочей папки. UUID профиля связывает его с числовым ID CoffeeTox в SQLite. Импортированные bcrypt-хеши поддерживаются при входе. Для записей без пригодного хеша вход закрыт. Отсутствующие в исходном снимке адрес почты и дата регистрации могут оставаться пустыми.

## Запуск

Рядом с этим репозиторием нужен checkout [toxutils](https://github.com/ilyakosstin/toxutils) версии 1.4. Compose передаёт его в Docker-сборку, обычная Gradle-сборка подключает его как composite build.

Скопируйте [.env.example](.env.example) в `.env`, заполните значения и выполните `docker compose up --build -d`. Spring доступен через общий frontend-прокси на `127.0.0.1:9001`. Для локального TLS и запуска вместе с соцсетью см. `../dev-proxy/README.md`.

В production задайте публичные `AUTH_ORIGIN`, `COFFEE_ORIGIN`, SMTP и `REQUIRE_VERIFIED_EMAIL=true`. Храните volume с ключом подписи вместе с резервными копиями конфигурации и базы данных.
