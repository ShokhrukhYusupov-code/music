# Производительность

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Что измерено

Два запуска установленного debug-приложения на Samsung SM-A566E командой am start -W. В обоих случаях LaunchState COLD. TotalTime 1276 и 1254 мс. После первого старта через 5 секунд dumpsys meminfo показал PSS 180295 КиБ (176,1 МиБ), RSS 292168 КиБ (285,3 МиБ). При втором запуске top дал 178%, 4%, 0% с интервалом около секунды. Сумма по ядрам может превышать 100%. Два снимка gfxinfo содержали всего по 6 кадров и по 4 отмеченных janky. Для оценки скролла и p95 выборка непригодна. Не измерены время до появления треков, энергопотребление, длительное воспроизведение и рост retained heap. Утечка и ANR не установлены.

| Артефакт | МиБ | MP3 внутри, МиБ | DEX внутри, МиБ |
|---|---:|---:|---:|
| Debug APK | 51,77 | 26,57 | 22,72 |
| Release unsigned APK | 43,65 | 26,57 | 15,48 |
| Release AAB | 42,54 | 26,06 | 15,48 |
| Отслеживаемый старый APK | 12,39 | 0 | 11,52 |

Размеры по ZIP compressed_size, AAB не равен загрузке конкретного устройства. Тесты выполнялись параллельно с локальной сборкой на компьютере. Телефон не подвергался очистке, установке другой сборки или нагрузке через пользовательские плейлисты.

<a id="p01"></a>

## P01 · Тестовое аудио составляет около 61% APK

**P1 · Факт · S**\
[StubRemoteTrackDataSource:24](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/StubRemoteTrackDataSource.kt#L24) · [app/build.gradle.kts:29](../app/build.gradle.kts#L29)

Четыре файла в res/raw включены в Release, поскольку основной код ссылается на них. Наличие разрешения на распространение из репозитория не установлено.

**Последствие.** Лишние 26,57 МиБ и неопределённость перед публикацией.

**Исправление.** Вынести демонстрационное аудио вместе со stub в debug или закрытый тестовый вариант. Для поставляемого контента документировать происхождение.

**Приёмка.** Просмотреть release ZIP и проверить отсутствие тестовых файлов, убедиться в работе локального плеера.

<a id="p02"></a>

## P02 · Тяжёлая группировка в композиции

**P2 · Риск · M**\
[LibraryContent:93](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryContent.kt#L93) · [DevicePlaylists:38](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/DevicePlaylists.kt#L38) · [DeviceLibrary:28](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/DeviceLibrary.kt#L28) · [HomeScreen:315](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeScreen.kt#L315)

При новом снимке истории UI заново группирует и сортирует списки для подборок. remember помогает только при неизменных ключах. Ввод поискового текста фильтрует список синхронно.

**Последствие.** На тысячах записей возможны пропуски кадров при отметке сердечка или смене песни.

**Исправление.** Отделить индекс от истории, вычислять на Default с отменой старого расчёта. Сохранять стабильные ключи, измерить до введения пагинации.

**Приёмка.** Сравнить trace изменения избранного и ввода на 100, 1000 и 10000 синтетических записях, наблюдать p95 кадра на одном устройстве.

<a id="p03"></a>

## P03 · История заново сериализуется целиком

**P2 · Риск · M**\
[DeviceMusic:62](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L62) · [DeviceMusic:81](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L81) · [MusicPlaybackService:44](../app/src/main/java/com/shokhrukhyusupov/music/playback/MusicPlaybackService.kt#L44)

Каждый старт или переключение избранного декодирует и кодирует Map целиком в одном preferences-файле. Общие настройки и история разделяют поток.

**Последствие.** Растут объём записи и время ожидания других изменений. Ранний пропуск учитывается как прослушивание.

**Исправление.** Измерить стоимость, при росте перейти на строку по (профиль, трек) с миграцией. Согласовать порог прослушивания отдельно от старта.

**Приёмка.** Сравнить 100 последовательных обновлений истории на 10000 записей, проверить неизменность других профилей.

<a id="p04"></a>

## P04 · Линейная работа с очередью на основном потоке

**P2 · Риск · M**\
[PlaybackController:218](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L218) · [PlaybackController:253](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L253) · [PlaybackQueue:54](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackQueue.kt#L54) · [PlaybackQueue:101](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackQueue.kt#L101)

Для запуска формируется полный набор MediaItem. Обновление timeline обходит остаток очереди, очистка shuffle может породить несколько последовательных изменений. Кеш tracksById очищается только при замене набора.

**Последствие.** В больших очередях растут аллокации и задержки. При многократном enqueue и удалении могут удерживаться уже удалённые метаданные.

**Исправление.** Измерить события и heap, готовить неизменяемые метаданные вне main, сохранить вызовы ExoPlayer на его application looper, очищать кеш по актуальным ID.

**Приёмка.** 100 циклов добавить и убрать без роста удерживаемого кеша. Проверить порядок, дубликаты и сохранение текущей позиции.

<a id="p05"></a>

## P05 · Частые события прогресса доходят до оболочки

**P3 · Риск · S**\
[PlaybackController:34](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L34) · [AppNavHost:45](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/AppNavHost.kt#L45) · [HomeViewModel:123](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt#L123) · [TrackCover:26](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/track/TrackCover.kt#L26)

Тик каждые 500 мс, верхний NavHost подписан на PlayerUiState. Для обложек в ленивых списках используется SubcomposeAsyncImage. Равные StateFlow-состояния могут подавляться.

**Последствие.** Риск лишней работы на кадр, фактическое число рекомпозиций не измерено.

**Исправление.** Измерить Layout Inspector и Perfetto. Если подтверждено, подписывать на прогресс только шкалу и мини-плеер, сравнить обычный AsyncImage с fallback.

**Приёмка.** Сравнить число композиций неизменённых строк за минуту проигрывания и прокрутку с холодным кешем.
