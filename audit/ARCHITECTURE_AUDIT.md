# Архитектура и границы ответственности

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Как проходит действие

- Вход ведёт из MainActivity через RootViewModel и SessionManager в AppRoot. Корневой NavHost переключает вход, оболочку, настройки устройства, добавление песен, плеер и очередь. Вложенные графы ведут по разделам и редакторам. NavigationExtensions сохраняет состояние вкладок через saveState и restoreState.
- У Home и Library отдельные ViewModel. Обе используют FilterRow, ScrollingHeader, модель LibraryFolder и разные ключи DataStore. Связи обычных плейлистов живут в SQLite. Избранное проецируется из истории. Подборки вычисляются из каталога MediaStore и истории при отображении.
- Нажатие в TrackRow передаёт TrackUiModel и список в PlaybackController. MediaController отправляет команды сервису. Обратный поток Player.Listener → StateFlow → Compose обновляет мини-плеер и полноэкранный плеер. PlaybackQueue слушает непосредственно ExoPlayer в процессе сервиса.
- Hilt собирает граф в SingletonComponent. DatabaseModule предоставляет helper с ApplicationContext, RepositoryModule связывает интерфейсы, SettingsDataStoreModule создаёт один preferences store, StorageModule даёт хранилище сессии. В коде нет явного удержания Activity этими singleton. Обе сборки прошли генерацию Hilt. Это проверка разрешимости графа для используемых точек входа, а не доказательство отсутствия логических циклов событий.

Применяется MVVM с репозиториями, sealed-состояниями и отдельными событиями. Единого редьюсера MVI и слоя use cases нет. Выделять отдельный модуль ради каждой операции не требуется. Первая полезная граница — самостоятельная модель каталога, которую можно тестировать без Android.

<a id="a1"></a>

## A1 · Экран управляет инфраструктурой сканирования

**P2 · Факт · M**\
[DeviceMusicViewModel:18](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceMusicViewModel.kt#L18) · [DeviceBrowser:42](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceBrowser.kt#L42) · [DeviceSettings:64](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceSettings.kt#L64) · [DeviceMusic:35](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L35)

ViewModel открывает наружу DeviceMusic, а UI вызывает refresh, меняет настройки и обрабатывает разрешения через этот объект. DeviceMusic одновременно читает MediaStore, пишет SQLite, DataStore и историю.

**Последствие.** Ошибка записи истории меняет флаг сбоя сканирования. Экран тяжело тестировать без настоящего провайдера.

**Исправление.** Оставить launcher в UI. Выдать ViewModel команды, разделить наблюдение каталога, историю и настройки, ввести разные состояния ошибок.

**Приёмка.** Отказ записи истории не скрывает доступный каталог в тесте с подменённым источником.

<a id="a2"></a>

## A2 · Список и детали зависят от разных правил представления

**P2 · Факт · M**\
[DevicePlaylists:26](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/DevicePlaylists.kt#L26) · [DeviceBrowser:105](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceBrowser.kt#L105) · [PlaybackController:204](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L204)

Категории и наборы вычисляются в двух функциях представления, а контроллер принимает класс из presentation.model. Выбор по Mix зависит от порядка enum и перевода массива.

**Последствие.** Новая категория требует синхронных правок нескольких веток. Возможно расхождение числа и состава треков.

**Исправление.** Общий селектор по стабильному ID категории, отдельное отображение названий, модель элемента очереди без Compose-зависимостей.

**Приёмка.** Для всех категорий число в строке совпадает с деталями при одинаковом снимке времени и каталога.

<a id="a3"></a>

## A3 · Два канала управления очередью

**P2 · Риск · M**\
[AppNavHost:42](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/AppNavHost.kt#L42) · [PlaybackQueue:37](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackQueue.kt#L37) · [PlaybackController:56](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L56) · [MusicPlaybackService:49](../app/src/main/java/com/shokhrukhyusupov/music/playback/MusicPlaybackService.kt#L49)

UI одновременно зависит от асинхронного MediaController и локального singleton, которому сервис передаёт ExoPlayer. Межпроцессный перенос сервиса нарушит эту связь.

**Последствие.** При переподключении очередь и данные мини-плеера могут расходиться.

**Исправление.** Оставить сервис владельцем timeline. Экспортировать единый снимок и команды через один контракт, сохранить поддержку порядка shuffle.

**Приёмка.** Проверить переподключение, повтор одного ID, ручную перестановку и shuffle на одном наборе ожиданий.
