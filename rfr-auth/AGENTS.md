## Назначение

Spring Authorization Server, схема `rangiffler-auth`, Thymeleaf-страницы login/register. Эндпоинты, процессы входа, регистрации и logout — `rfr-auth/README.md`.

## Версия модуля

Одна минорная версия на PR. Если в модуле изменились файлы, кроме Markdown (`.md`), увеличьте минорную версию в `build.gradle` ровно на единицу и сбросьте патч до нуля. При следующих правках в том же PR повторно повышать версию не нужно.

Хук `Stop` сравнивает рабочее дерево с общим предком текущей ветки и её базы: `git config branch.<ветка>.base`, без этой настройки — `origin/HEAD`, при его отсутствии — `master`. Ветка, которая уйдёт в PR не в `master`, задаёт базу явно: `git config branch.<ветка>.base <целевая-ветка>`. Если такой базы нет, хук блокирует остановку и называет настройку, которую нужно исправить. Учитываются также новые файлы, ещё не добавленные в Git.

## Запуск

```bash
./gradlew :rfr-auth:bootRun
curl http://localhost:9001/.well-known/openid-configuration
```

## Клиент и токены

- `/oauth2/revoke` для публичного клиента из коробки отвечает `401 invalid_client`; работает только благодаря `PublicClientRevocationAuthenticationConverter/Provider`.
- Два `SecurityFilterChain` в `RangifflerAuthServiceConfig`.
- OAuth-авторизации и HTTP-сессии хранятся в памяти и теряются при перезапуске.
- Экрана согласия нет, хотя `require-authorization-consent: true`: фронт запрашивает только `scope=openid`, а для него согласие не спрашивается.
- `GET /login` без сохранённого OAuth-запроса уводит на фронтенд — вход начинать с `/oauth2/authorize` или кнопки Login на фронте.
