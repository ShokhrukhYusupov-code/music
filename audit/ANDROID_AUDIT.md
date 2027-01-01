# Android и жизненный цикл

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Жизненный цикл

Одна ComponentActivity, Hilt Application, SplashScreen, edge-to-edge и Compose. Фрагментов, собственных BroadcastReceiver, ContentProvider, WorkManager и пользовательских deep links не найдено. В merged release есть закрытый InitializationProvider, экспортированные ProfileInstallReceiver с DUMP и BluetoothValidationActivity с BLUETOOTH_PRIVILEGED. Отдельно проверять MediaSessionService по S4.

Manifest:7–15 разделяет READ_MEDIA_AUDIO и READ_EXTERNAL_STORAGE до 32, декларирует foreground media playback и POST_NOTIFICATIONS. DeviceBrowser запрашивает доступ по действию, при отказе предлагает настройки и перечитывает разрешение на resume. Уведомление воспроизведения обслуживает Media3. Отдельного запроса POST_NOTIFICATIONS в коде не найдено. Это само по себе не доказывает поломку медиасессии. Проверить управление с заблокированного экрана, Bluetooth, звонок и отсоединение наушников. Сервис включает audio focus и becoming noisy, отсоединяет очередь и освобождает ресурсы в onDestroy.

<a id="d1"></a>

## D1 · Путь API 26 доступен при minSdk 24

**P1 · Риск · S**\
[app/build.gradle.kts:21](../app/build.gradle.kts#L21) · [UserRepositoryImpl:33](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/UserRepositoryImpl.kt#L33) · [SettingsViewModel:71](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsViewModel.kt#L71) · [Account:9](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/Account.kt#L9)

В авторизованной ветке при чтении аккаунта вызывается LocalDate.of. Аннотация RequiresApi стоит на реализации, интерфейс не защищает вызывающий код. Настройки core library desugaring в модуле отсутствуют.

**Последствие.** На Android 7 при открытии настроек возможна ошибка загрузки java.time. На Samsung это не воспроизводилось.

**Исправление.** Использовать совместимое представление даты либо проверить совместимую с AGP конфигурацию desugaring. См. [LocalDate](https://developer.android.com/reference/java/time/LocalDate).

**Приёмка.** Запустить настройки гостя и аккаунта на API 24, 25 и 26 и проверить итоговый DEX.

<a id="d2"></a>

## D2 · Сбой чтения сессии не имеет пути восстановления

**P1 · Риск · M**\
[MainActivity:29](../app/src/main/java/com/shokhrukhyusupov/music/MainActivity.kt#L29) · [RootViewModel:21](../app/src/main/java/com/shokhrukhyusupov/music/presentation/root/RootViewModel.kt#L21) · [SessionManager:27](../app/src/main/java/com/shokhrukhyusupov/music/domain/managers/SessionManager.kt#L27) · [SecureStorageImpl:30](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/SecureStorageImpl.kt#L30)

Заставка ожидает выход из Loading. Чтение токена и guestFlow не переводит исключение в явное состояние ошибки. SupervisorJob сам по себе не обрабатывает исключение.

**Последствие.** Повреждённое хранилище способно сорвать запуск или оставить экран без Ready.

**Исправление.** Обработать IOException и повреждение раздельно, добавить состояние восстановления, повтор и безопасный гостевой вход без удаления медиатеки.

**Приёмка.** Инъекция сбоя чтения при старте приводит к доступному экрану восстановления, повтор успешно завершает старт.

<a id="d3"></a>

## D3 · Черновик плейлиста теряется при пересоздании

**P2 · Факт · S**\
[CreatePlaylistDialog:26](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/component/CreatePlaylistDialog.kt#L26) · [LibraryViewModel:71](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryViewModel.kt#L71)

Название, описание и URI в remember. Нет признака saving, кнопка активна до завершения операции.

**Последствие.** При повороте ввод теряется. Два нажатия могут создать две копии с разными UUID.

**Исправление.** Сохранять текст и ID черновика, учитывать срок доступа к URI, блокировать повтор до результата.

**Приёмка.** Поворот, восстановление процесса и двойное нажатие сохраняют одну запись с правильной обложкой.

<a id="d4"></a>

## D4 · Локаль может не совпасть с установленными переводами

**P2 · Риск · M**\
[AppLanguageManager:24](../app/src/main/java/com/shokhrukhyusupov/music/core/locale/AppLanguageManager.kt#L24) · [AppLanguageManager:70](../app/src/main/java/com/shokhrukhyusupov/music/core/locale/AppLanguageManager.kt#L70) · [DataStoreSettingsDataSource:44](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DataStoreSettingsDataSource.kt#L44) · [SettingsScreen:76](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsScreen.kt#L76)

Настройка хранится одновременно в SharedPreferences и DataStore, на API 33+ есть системная локаль. Lint AppBundleLocaleChanges предупреждает про языковые splits.

**Последствие.** После установки AAB или смены языка вне приложения меню может показывать другой язык.

**Исправление.** Определить приоритет системной локали, синхронизировать после resume. Для трёх небольших переводов оценить упаковку всех языков.

**Приёмка.** Смена EN → RU → UZ и обратно после установки split APK, перезапуска и офлайн на API 32 и 33+.
