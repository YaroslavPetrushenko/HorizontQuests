# HorizontQuests

Система квестов для Paper-совместимых серверов 1.21.1 (Paper / Spigot / Arclight), Java 21. Плагин с YAML-пакетами квестов, категориями, целями, наградами, условиями, прогрессом игроков и хранением данных в SQLite.

## Статус

Версия 1.0.0 — рабочий каркас плагина. Базовые команды, загрузка квестов из YAML, база данных и часть интеграций реализованы. Интеграции Create, Aeronautics, Sable, Cold Sweat и Frozzify пока содержат TODO-заглушки; перед использованием на рабочем сервере проверьте плагин на тестовом.

## Возможности

- Категории квестов: сюжетные, ежедневные, еженедельные, событийные, боевые, экономические и национальные.
- Цели, награды, условия, кулдауны и история прогресса игрока.
- Загрузка квестов из YAML-пакетов; при первом запуске создаются стандартные пакеты в `plugins/HorizontQuests/packages/`.
- Хранение данных игроков в SQLite (`plugins/HorizontQuests/data.db`).
- Интеграции с PlaceholderAPI, Vault, LuckPerms, DeluxeMenus, Towny, TownyConquest, EssentialsX, Citizens, Sentinel и Dynmap.

## Требования

- Paper / Spigot / Arclight 1.21.1, Java 21.
- Плагины из списка `depend` в `src/main/resources/plugin.yml`: PlaceholderAPI, Vault, LuckPerms, DeluxeMenus, Towny, TownyConquest, EssentialsX, Citizens, Sentinel. Без них сервер не включит HorizontQuests.

## Сборка

Нужны JDK 21 и Maven 3.9+:

```bash
mvn clean package
```

Готовый файл: `target/HorizontQuests-1.0.0.jar`.

## Установка

1. Установите обязательные плагины из раздела «Требования».
2. Положите `HorizontQuests-1.0.0.jar` в `plugins/` сервера.
3. Запустите сервер: создадутся `config.yml`, `messages.yml` и папка `packages/`.
4. При необходимости отредактируйте конфигурацию и выполните `/questadmin reload`.

## Команды

Основная команда: `/quests` (алиасы `/q`, `/quest`).

| Команда | Назначение |
|---|---|
| `/quests menu` | Открыть меню квестов. |
| `/quests list [категория]` | Показать доступные квесты. |
| `/quests accept <id>` | Взять квест. |
| `/quests abandon <id>` | Отменить квест. |
| `/quests progress <id>` | Показать прогресс. |
| `/quests journal` | Журнал завершённых квестов. |
| `/quests rewards <id>` | Посмотреть награды. |
| `/quests help` | Справка. |

Администрирование: `/questadmin` (алиасы `/qa`, `/questadmin`) с подкомандами `create`, `edit`, `delete`, `reload`, `give`, `complete`, `reset`, `list`.

Права игроков: `horizontquests.menu`, `horizontquests.list`, `horizontquests.accept`, `horizontquests.abandon`, `horizontquests.progress`, `horizontquests.journal`, `horizontquests.rewards`, `horizontquests.help`. Права администратора: `horizontquests.admin.*`. Полный список — в `src/main/resources/plugin.yml`.

## Настройка

- `src/main/resources/config.yml` — основные параметры квестов, GUI, наград, интеграций и базы данных.
- `src/main/resources/messages.yml` — тексты сообщений.
- `src/main/resources/plugin.yml` — команды, права и зависимости.
- Квесты описываются YAML-файлами в `plugins/HorizontQuests/packages/`.

## Лицензия

MIT — см. [LICENSE](LICENSE).
