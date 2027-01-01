# Безопасность и приватность

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Границы доверия

Проверены исходники, имена отслеживаемых файлов, манифесты, правила копирования, локальные хранилища и обработка URI. Содержимое ключей, строки входа и персональные данные не приведены. Проверки выполнялись без подбора паролей, извлечения приватных ключей и попыток доступа к чужим данным. Публичность репозитория, внешние хранилища секретов и статус Play Console неизвестны. WebView, собственного TrustManager, логирования токенов через Log и открытого пользовательского провайдера в просмотренном коде не найдено. Исключения и аналитика требуют отдельной политики редактирования данных.

<a id="s1"></a>

## S1 · Потенциальный ключ подписи в Git

**P0 · Риск · M**\
[.gitignore:1](../.gitignore#L1) · [app/build.gradle.kts:29](../app/build.gradle.kts#L29)

Git отслеживает бинарный music-key.jks с коммита bac107c. Для бинарного файла номера строки нет. Связь с реальной подписью, наличие приватной записи и доступ посторонних не установлены.

**Последствие.** Если ключ действующий и стал доступен третьим лицам, под угрозой цепочка поставки. Выпуск до классификации остановить.

**Исправление.** Владелец сверяет назначение по публичным сертификатам и журналам доступа. Если ключ реальный, определить его роль и применить соответствующую процедуру [Play App Signing](https://developer.android.com/studio/publish/app-signing). Для тестового контейнера исключить его из поставки. Удаление из HEAD не отменяет доступ через историю.

**Приёмка.** Документированы роль ключа, решение по ротации и ответственность. CI блокирует новые контейнеры. Никакие ключи в рамках аудита не менялись.

<a id="s2"></a>

## S2 · Демонстрационная авторизация в основном коде

**P0 · Факт · L**\
[AuthRepositoryImpl:15](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/AuthRepositoryImpl.kt#L15) · [AuthRepositoryImpl:31](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/AuthRepositoryImpl.kt#L31) · [UserRepositoryImpl:19](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/UserRepositoryImpl.kt#L19) · [RepositoryModule:36](../app/src/main/java/com/shokhrukhyusupov/music/core/di/RepositoryModule.kt#L36)

Login использует фиксированную пару, register выдаёт тестовую сессию с одинаковым ID, профили заданы в коде. Регистрация как пользовательский маршрут не реализована.

**Последствие.** Выпуск с обещанием индивидуальных аккаунтов недопустим. Изоляция демопользователей отсутствует. Это не свидетельство взлома действующего сервера.

**Исправление.** Быстрый вариант — поставлять только локальный режим без сбора паролей. Для аккаунтов нужны проверка на сервере, уникальные субъекты, истечение, отзыв и обновление сессии.

**Приёмка.** В release нельзя войти через демопроверку. Либо экран ввода отсутствует, либо два реальных тестовых аккаунта полностью разделены.

<a id="s3"></a>

## S3 · Токены не защищены и не исключены из резервных копий

**P1 · Факт · M**\
[SecureStorageImpl:37](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/SecureStorageImpl.kt#L37) · [SecureStorageImpl:63](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/SecureStorageImpl.kt#L63) · [AndroidManifest.xml:19](../app/src/main/AndroidManifest.xml#L19) · [backup_rules.xml:8](../app/src/main/res/xml/backup_rules.xml#L8) · [data_extraction_rules.xml:8](../app/src/main/res/xml/data_extraction_rules.xml#L8)

encrypt и decrypt возвращают аргумент без преобразования. Токены в Preferences DataStore. allowBackup включён, исключения в комментариях. Сейчас токены демонстрационные.

**Последствие.** При замене тестовых токенов реальными копии файлов могут содержать пригодную сессию. Факт передачи файлов в облако не доказан.

**Исправление.** До подключения аккаунтов минимизировать хранение, защищать долговечный секрет ключом [Android Keystore](https://developer.android.com/privacy-and-security/keystore), исключить сессию из обоих режимов [Auto Backup](https://developer.android.com/identity/data/autobackup), отдельно решить судьбу истории и обложек.

**Приёмка.** Тест восстановления на другом устройстве требует повторного входа, недоступность ключа не стирает плейлисты.

<a id="s4"></a>

## S4 · Политика доступа к медиасессии не задана приложением

**P1 · Риск · M**\
[AndroidManifest.xml:41](../app/src/main/AndroidManifest.xml#L41) · [MusicPlaybackService:51](../app/src/main/java/com/shokhrukhyusupov/music/playback/MusicPlaybackService.kt#L51) · [MusicPlaybackService:54](../app/src/main/java/com/shokhrukhyusupov/music/playback/MusicPlaybackService.kt#L54)

Сервис экспортирован, onGetSession всегда возвращает session, проверка контроллеров и команд оставлена стандартной политике Media3.

**Последствие.** Нужна проверка, какие сведения и команды доступны внешним клиентам. Lint ExportedService сам по себе не доказывает несанкционированный доступ.

**Исправление.** Определить доверенные сценарии системного плеера, гарнитуры и приложения. Ограничить команды в onConnect, сохранить системное управление по [руководству Media3](https://developer.android.com/media/media3/session/background-playback).

**Приёмка.** На контролируемом стенде системное управление работает, постороннему клиенту не предоставляются запрещённые команды и сведения.

<a id="s5"></a>

## S5 · Проверка владельца плейлиста непоследовательна

**P1 · Факт · M**\
[SqlitePlaylistDataSource:21](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt#L21) · [SqlitePlaylistDataSource:150](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt#L150) · [SqlitePlaylistDataSource:194](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt#L194) · [SqlitePlaylistDataSource:225](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt#L225) · [PlaylistRepositoryImpl:74](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt#L74)

Список фильтруется по user_id, операции по ID и связи не проверяют владельца. Репозиторий при чтении может перейти к stub без проверки субъекта.

**Последствие.** Устаревший ID предыдущего профиля на уровне данных может открыть или изменить чужой плейлист. Внешний путь вызова не доказан.

**Исправление.** Проверять пару user_id и playlist_id атомарно на чтении и записи, включая связи, проверять количество затронутых строк перед удалением обложки.

**Приёмка.** Интеграционный тест двух профилей запрещает чтение, добавление, удаление и изменение чужой записи, включая её файл.

<a id="s6"></a>

## S6 · Сессия записывается частями, ошибка выхода подавляется

**P1 · Факт · M**\
[AuthRepositoryImpl:17](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/AuthRepositoryImpl.kt#L17) · [AuthRepositoryImpl:48](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/AuthRepositoryImpl.kt#L48) · [SecureStorageImpl:52](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/SecureStorageImpl.kt#L52) · [SessionManager:27](../app/src/main/java/com/shokhrukhyusupov/music/domain/managers/SessionManager.kt#L27) · [LoginViewModel:75](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginViewModel.kt#L75)

Токены и ID сохраняются отдельными edit. Два потока combine интерпретируют токен до появления ID. Logout глушит Exception, включая отмену. Login ожидает только Result.

**Последствие.** При прерывании записи возможен переход в оболочку без ID. При сбое очистки старая сессия остаётся, UI не знает причины.

**Исправление.** Сохранять единый снимок профиля одной транзакцией, наблюдать его одним потоком. Отмену перебрасывать, сбой выхода показывать, при смене профиля отсоединять старую очередь.

**Приёмка.** Сбой записи и выхода имитируется в тестах. Не возникает Authenticated с пустым ID, гостю не показываются данные прошлой сессии.
