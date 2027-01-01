# Хранение и целостность данных

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Фактическая схема

SQLiteOpenHelper v5, прямые Cursor и ContentValues. Таблицы artists → albums → tracks, playlists → playlist_tracks ← tracks. Включены внешние ключи и каскадное удаление, пара (playlist_id, track_id) уникальна. Запись треков и пакетное добавление связей обёрнуты в транзакции, запросы параметризованы, Cursor закрываются через use. Краткая выдача getLibraryEntries использует один запрос и передаёт пустые trackIds. Полная и страничная выдачи загружают состав отдельно. Данные устройства сохраняются с префиксом device, при чтении каталога локальные песни берутся из MediaStore. Room, DAO, серверной схемы и конвертеров Room нет.

В отдельной SQLite 3.46.1 в памяти исполнены пять CREATE TABLE и четыре индекса из onCreate с foreign_keys=ON. Попытка INSERT OR IGNORE связи с отсутствующим треком закончилась FOREIGN KEY constraint failed. Условный профиль B для строки владельца A получил 1 строку при поиске только по ID и 0 с проверкой владельца. Это тест SQL без доступа к БД телефона. EXPLAIN для порядка position использует idx_playlist_tracks_playlist и TEMP B-TREE, для track_id даёт SCAN, для списка пользователя — idx_playlists_user_id. Реальные длительности на Android ещё предстоит измерить.

<a id="b1"></a>

## B1 · Путь обновления v4 → v5 несовместим со старыми SQLite

**P1 · Факт · M**\
[MusicDatabaseHelper:122](../app/src/main/java/com/shokhrukhyusupov/music/data/db/MusicDatabaseHelper.kt#L122) · [app/build.gradle.kts:21](../app/build.gradle.kts#L21)

RENAME COLUMN доступен с [SQLite 3.25](https://www.sqlite.org/releaselog/3_25_0.html). В [таблице версий Android](https://developer.android.com/reference/android/database/sqlite/package-summary) для API 28 указан 3.22. Ветка вызывается при oldVersion < 5.

**Последствие.** На старом движке существующая БД не откроется. Чистая установка обходит эту ветку. Наличие реальных установок v4 не подтверждено.

**Исправление.** Сделать совместимый перенос с проверкой PRAGMA table_info. Скопировать родительские строки и связи в согласованном порядке, учесть CASCADE. Поддержать уже обновлённые v5.

**Приёмка.** На копиях v2–v5 с непустыми данными проверить счётчики, обложки, позиции и пустой foreign_key_check после обновления на API 24, 28 и 37.

<a id="b2"></a>

## B2 · Избыточные запросы полного списка и сортировка связей

**P2 · Факт · M**\
[SqlitePlaylistDataSource:46](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt#L46) · [SqlitePlaylistDataSource:73](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt#L73) · [SqlitePlaylistDataSource:170](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt#L170) · [MusicDatabaseHelper:83](../app/src/main/java/com/shokhrukhyusupov/music/data/db/MusicDatabaseHelper.kt#L83)

Два варианта полной выдачи делают 1+N запросов. Индекс только на playlist_id не покрывает ORDER BY position. На краткой выдаче N+1 нет.

**Последствие.** Растут задержки при синхронизации и открытии длинных списков.

**Исправление.** Измерить пакетную выборку состава, миграцию к (playlist_id, position) и индекс по track_id для обратной связи. Удалять дубли индексов только после замеров.

**Приёмка.** Сравнить EXPLAIN и время на 100 плейлистах по 500 песен, проверить порядок и отсутствие повторов.

<a id="b3"></a>

## B3 · Удалённые записи могут остаться в кэше и истории

**P1 · Риск · M**\
[DeviceMusic:135](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L135) · [DeviceMusic:180](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L180) · [SqliteTrackDataSource:54](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteTrackDataSource.kt#L54) · [PlaylistDetailViewModel:82](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailViewModel.kt#L82)

Сканер записывает новые и изменённые строки. Исчезнувшие ID не сверяет, детали пропускают их через mapNotNull. Фильтрация и отсутствие файла выглядят одинаково.

**Последствие.** После удаления файла запись остаётся в SQLite и JSON, состав плейлиста визуально уменьшается без объяснения. Нельзя удалять все отсутствующие ID при отзыве разрешения.

**Исправление.** Различать unavailable, excluded и подтверждённое удаление. Предусмотреть обратимое восстановление, проверку идентичности и явную очистку.

**Приёмка.** Снять доступ, отключить SD, изменить фильтр и вернуть файл. При временном отсутствии состав и история сохраняются.

<a id="b4"></a>

## B4 · Потери метаданных при сохранении

**P2 · Факт · M**\
[MusicDatabaseHelper:20](../app/src/main/java/com/shokhrukhyusupov/music/data/db/MusicDatabaseHelper.kt#L20) · [SqliteArtistDataSource:19](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteArtistDataSource.kt#L19) · [SqliteArtistDataSource:61](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteArtistDataSource.kt#L61) · [SqliteTrackDataSource:86](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteTrackDataSource.kt#L86)

У Artist есть avatarUrl, но схема и запись содержат id и name. Родители локального трека создаются INSERT OR IGNORE без обновления названия.

**Последствие.** После чтения из кеша нет аватара, изменившиеся теги родителей устаревают.

**Исправление.** Явно определить свойства кеша. При необходимости мигрировать avatar_url, обновлять поля по ID без удаления родителя.

**Приёмка.** Сохранить, переименовать, перечитать исполнителя с обложкой. Проверить сохранность связей.

<a id="b5"></a>

## B5 · Одна повреждённая JSON-запись ломает цепочку чтения

**P1 · Риск · M**\
[LibraryFolderStore:24](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/LibraryFolderStore.kt#L24) · [DeviceMusic:62](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L62) · [DeviceMusic:81](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L81) · [HomeViewModel:45](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt#L45)

Стандартный Json декодирует строки вкладок и истории без версии. В Home обработан IOException, исключения сериализации имеют другие типы.

**Последствие.** Неподдерживаемое поле или повреждённый JSON могут прервать инициализацию или запись избранного.

**Исправление.** Ввести версию формата, миграцию, обработку SerializationException и изолировать повреждённую запись от остальных данных. Сохранить исходную копию до восстановления.

**Приёмка.** Тесты старого, будущего и битого JSON, повторное чтение после миграции, отсутствие перезаписи здоровых ключей.
