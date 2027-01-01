# Сеть и контракты источников

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Где действительно работает сеть

Хранилища Remote* — интерфейсы с реализациями Stub. Нет проекта бэкенда, маршрутов сервера, DTO HTTP API, Retrofit или Ktor Client. OkHttp 4.12.0 присутствует транзитивно в releaseRuntimeClasspath. Coil используется для изображений. Kotlin Serialization обслуживает навигацию и локальное состояние. Серверная поддержка авторизации, refresh, HTTP-кодов, прокси, TLS и квот не проверялась, поскольку сервера в репозитории нет. Явный сетевой путь — URL.openStream для обложек при updatePlaylists, вызов этого метода из UI не найден. Целесообразность pinning не установлена.

<a id="n1"></a>

## N1 · Двенадцать заведомо неиграбельных записей

**P1 · Факт · S**\
[StubRemoteTrackDataSource:60](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/StubRemoteTrackDataSource.kt#L60) · [StubRemoteTrackDataSource:159](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/StubRemoteTrackDataSource.kt#L159) · [RepositoryModule:54](../app/src/main/java/com/shokhrukhyusupov/music/core/di/RepositoryModule.kt#L54) · [TrackRepositoryImpl:45](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/TrackRepositoryImpl.kt#L45)

Из 16 демозаписей 12 содержат один отсутствующий ресурс. Проверка на пустой URL их пропускает. Stub входит в основной граф. Гость получает только локальный каталог.

**Последствие.** В демонстрационном аккаунте 75% записей источника указывают на отсутствующее аудио, возможна остановка очереди.

**Исправление.** Вынести отрицательные примеры в тестовый набор. Для офлайн-релиза не подключать демокаталог, проверять источники при импорте.

**Приёмка.** Для всех элементов релизного каталога доступен ресурс или показано состояние недоступности.

<a id="n2"></a>

## N2 · Синхронизация возвращает успех при сбое записи

**P1 · Факт · M**\
[PlaylistRepositoryImpl:67](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt#L67) · [PlaylistRepositoryImpl:105](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt#L105) · [PlaylistRepositoryImpl:121](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt#L121) · [StupRemotePlaylistDataSource:11](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/StupRemotePlaylistDataSource.kt#L11)

updatePlaylists игнорирует Result сохранения. Побочные вызовы remote из onSuccess не меняют Result наружу. Список удалённых плейлистов в памяти процесса.

**Последствие.** После рестарта демосервер пуст. При реальном API пользователь может принять локальный успех за подтверждённую синхронизацию.

**Исправление.** В локальном продукте исключить удалённую ветку. При запуске API определить локальный источник истины, ревизию, идемпотентность и статус ожидающих операций.

**Приёмка.** Отказ после локальной записи, повторный запрос и перезапуск не дают дубликатов или ложной отметки синхронизации.

<a id="n3"></a>

## N3 · Неконтролируемая загрузка и копирование обложек

**P1 · Риск · M**\
[CoverStorageManager:31](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/CoverStorageManager.kt#L31) · [CoverStorageManager:58](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/CoverStorageManager.kt#L58) · [PlaylistRepositoryImpl:94](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt#L94)

URI копируется без ограничения размера. Remote принимает http и https, URL.openStream без явных таймаутов, запись сразу в итоговый файл. При ошибке возможен возврат исходного URL или null.

**Последствие.** Большой файл может заполнить диск, зависший ответ удерживает IO, частичная запись повреждает прежнюю обложку. Фактическая передача по HTTP не установлена.

**Исправление.** Лимитировать поток и разрешение картинки, писать во временный файл и атомарно заменять после проверки. Для удалённого режима HTTPS, допустимые хосты, таймауты и контроль перенаправлений.

**Приёмка.** Проверить обрыв, неподходящий MIME, 404, медленную отдачу и нехватку места. Старая обложка остаётся читаемой.
