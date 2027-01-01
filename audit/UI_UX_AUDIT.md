# Интерфейс и доступность

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Compose и сценарии

Material 3, светлая, тёмная и системная темы, размерности через CompositionLocal. Фильтры, выбор обложек, TrackRow и плейлист переиспользуются. В LazyColumn треков есть ключи, очередь сохраняет положение по индексу для перетаскивания, действия перемещения предусмотрены для accessibility. Для экранов обоснован state hoisting, локальные состояния меню и перетаскивания не требуют переноса во ViewModel. Вставки rememberSaveable найдены 26 раз. Состояния перетаскивания разумно сбрасывать при пересоздании. LifecycleResumeEffect и LaunchedEffect связывают события с UI. Проверять нужно результат каждого эффекта, а не наличие SideEffect или DisposableEffect само по себе.

Проверены XML EN/RU/UZ, тема и навигация по коду. Это не screenshot-тест всех локалей. Пустой каталог, отказ в доступе, пустой плейлист и ошибка чтения различаются в DeviceBrowser. В деталях удалённый файл может исчезнуть молча, см. B3.

<a id="u1"></a>

## U1 · Интерактивные заглушки и фиктивные показатели

**P1 · Факт · S**\
[SettingsScreen:159](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsScreen.kt#L159) · [SettingsScreen:197](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsScreen.kt#L197) · [SettingsScreen:204](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsScreen.kt#L204) · [PremiumScreen:176](../app/src/main/java/com/shokhrukhyusupov/music/presentation/premium/PremiumScreen.kt#L176) · [LibraryScreen:268](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryScreen.kt#L268)

В SettingsScreen 13 пустых обработчиков onClick. Объём хранилища и кеша задан литералами. Подписка и редактирование плейлиста не исполняют действие.

**Последствие.** Пользователь может рассчитывать на выполненную операцию или на неверные данные о памяти.

**Исправление.** В первой версии скрыть неподдерживаемые действия, убрать фиктивные размеры. Включать каждую возможность после реализации и обратной связи.

**Приёмка.** Пройти все видимые действия гостя и аккаунта. Каждое меняет состояние, выполняет переход или явно объясняет недоступность.

<a id="u2"></a>

## U2 · Тексты частично обходят локализацию

**P2 · Факт · S**\
[CreatePlaylistDialog:107](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/component/CreatePlaylistDialog.kt#L107) · [PremiumScreen:48](../app/src/main/java/com/shokhrukhyusupov/music/presentation/premium/PremiumScreen.kt#L48) · [PlaybackController:455](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L455) · [app/src/main/res/values/strings.xml:82](../app/src/main/res/values/strings.xml#L82) · [app/src/main/res/values-ru/strings.xml:84](../app/src/main/res/values-ru/strings.xml#L84)

Есть русские строки непосредственно в UI и ошибках. В базовой строке хранилища второй знак процента экранирован. Lint дважды сообщает StringFormatCount.

**Последствие.** В английском и узбекском режиме возможны русские подписи. Ошибка форматирования во время выполнения не подтверждена.

**Исправление.** Вынести текст и типизированные ошибки в ресурсы. Проверить контракт двух аргументов и plural для каждой локали.

**Приёмка.** Тест подстановки двух разных значений в EN, RU и UZ, проверка экрана при увеличенном шрифте.

<a id="u3"></a>

## U3 · Компактные цели и доступность перетаскивания

**P2 · Риск · M**\
[FilterRow:65](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/FilterRow.kt#L65) · [ReorderableTabs:126](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/ReorderableTabs.kt#L126) · [PlaylistRow:104](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/PlaylistRow.kt#L104) · [PlayerComponents:223](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/player/PlayerComponents.kt#L223)

Плюс визуально 32 dp, меню 40 dp, часть порядка меняется только жестом. Повтор имеет одну подпись при нескольких режимах.

**Последствие.** Расширение зоны касания Compose частично компенсирует размер. Соседние зоны, порядок TalkBack после смещения и состояние повтора требуют проверки.

**Исправление.** Расширить области до 48 dp, сохранить визуальный размер, добавить действия перемещения и stateDescription для повтора.

**Приёмка.** TalkBack и Switch Access позволяют убрать фильтр, изменить порядок и определить режим без цвета и drag.

<a id="u4"></a>

## U4 · Полноэкранный плеер не учитывает дефицит высоты

**P2 · Риск · M**\
[PlayerScreen:93](../app/src/main/java/com/shokhrukhyusupov/music/presentation/player/PlayerScreen.kt#L93) · [PlaylistDetailScreen:279](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailScreen.kt#L279)

Плеер размещает обложку, информацию, шкалу и кнопки в Column без прокрутки. Вторая шапка использует фиксированную обложку рядом с текстом.

**Последствие.** В landscape, split-screen или при 200% шрифте часть управления может быть недоступна.

**Исправление.** Ограничить обложку свободной высотой, предусмотреть горизонтальную компоновку или прокрутку, проверить системные отступы.

**Приёмка.** На 320 dp, планшете и в альбомном режиме видны кнопки управления и читаем заголовок.

<a id="u5"></a>

## U5 · Сохранение настроек закрывает экран до результата

**P2 · Факт · S**\
[DeviceSettings:64](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceSettings.kt#L64) · [DeviceMusic:111](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L111) · [DeviceMusic:145](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L145)

Запуск refresh асинхронный, back вызывается сразу, а ошибки записи и индексации объединены.

**Последствие.** Пользователь не знает, сохранились ли изменения, и не может повторить запись с тем же черновиком.

**Исправление.** Подтверждать запись до закрытия экрана. Индексацию показывать отдельно с повтором и без блокировки UI.

**Приёмка.** Смоделировать ошибку DataStore, сохранённый черновик остаётся доступен. Ошибка последующего сканирования различима.
