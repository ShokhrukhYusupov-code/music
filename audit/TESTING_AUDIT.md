# Тестирование

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

Повторный запуск ./gradlew --offline :app:testDebugUnitTest --rerun занял 2 с. Задача тестирования выполнилась заново. По XML прошло 20 из 20, ошибок и пропусков нет. Покрытие строк не измерялось.

| Набор | Тестов | Проверки |
|---|---:|---|
| DeviceMusicTest | 3 | mixesUseListeningHistoryAndIgnoreMissingSongs, sizeDurationAndFolderSelection, voiceAndHiddenFilesAreOptional |
| DevicePlaylistsTest | 3 | categoryShowsOnlyMatchingPlaylists, multipleFiltersCombineOnlyRequestedCategories, hiddenGroupsDoNotLeakIntoUnfilteredLibrary |
| ExampleUnitTest | 1 | addition_isCorrect |
| HomeFiltersTest | 3 | clearingCategoriesRestoresEverything, customFiltersCombineWithCategoriesWithoutDuplicatingTracks, combiningCategoriesKeepsPlaybackOrder |
| LibraryFolderTest | 4 | editKeepsPositionAndOtherTabsWithSharedPlaylists, rejectsBlankNames, rejectsDuplicateNames, opensPreviouslySavedLibraryFolders |
| LoginViewModelTest | 2 | editingPhoneClearsOnlyPhoneError, correctingShortPasswordClearsItsError |
| TabOrderTest | 4 | crossingNeighborCenterChangesDestination, mergeKeepsSavedOrderWhenFoldersChange, moveInBothDirectionsPreservesTheOthers, filtersMoveInSelectionOrderAndReturnToSavedSlots |

## Порядок расширения

1. На каждом изменении гонять JVM с управляемыми ответами репозиториев. Для C2 заблокировать первое чтение, завершить второе, затем отпустить первое. Проверять последнее состояние и содержимое кэша.
2. На изолированной базе API 24, 28 и 37 открыть копию схемы v4 с двумя профилями. Сравнить ключи, порядок и количество связей после обновления и повторного открытия. Проверить отказ записи и отмену.
3. На выделенном устройстве проверить API 29, 32, 33 и 37. Дать и отозвать разрешение, убрать файл, сменить пользователя, восстановить процесс. Проверить, что нет чужих данных и вечного индикатора.
4. На кандидате в выпуск проверить очередь с повторяющимися треками, перетаскивание, очистку, фон, гарнитуру, потерю аудиофокуса, смену языка и крупный шрифт. Сохранять версии ОС и результаты без пользовательских данных.

Инструментальные тесты на личном устройстве в рамках аудита не запускались. Замеры старта приведены отдельно в отчёте о производительности.

<a id="t1"></a>

## T1 · Нет автоматической проверки обновления базы и изоляции профилей

**P1 · Факт · M**\
[MusicDatabaseHelper:122](../app/src/main/java/com/shokhrukhyusupov/music/data/db/MusicDatabaseHelper.kt#L122) · [ExampleInstrumentedTest:22](../app/src/androidTest/java/com/shokhrukhyusupov/music/ExampleInstrumentedTest.kt#L22)

Единственная проверка androidTest сравнивает имя пакета. JVM не открывает Android SQLite.

**Последствие.** Регрессия B1 или S5 не остановит сборку.

**Исправление.** Добавить фикстуры предыдущей схемы и проверки доступа из второго профиля.

**Приёмка.** Проверки воспроизводят исходный дефект и проходят после исправления на старой и новой ОС.

<a id="t2"></a>

## T2 · Нет регрессии жизненного цикла плеера и сканера

**P1 · Факт · M**\
[PlaybackController:397](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L397) · [DeviceMusic:162](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L162) · [ExampleInstrumentedTest:19](../app/src/androidTest/java/com/shokhrukhyusupov/music/ExampleInstrumentedTest.kt#L19)

Тесты моделей обходят MediaStore, контроллер и сервис.

**Последствие.** Даже успешный прогон не выявит потерю команд и ошибки отзыва доступа.

**Исправление.** Добавить управляемые источники и сценарии 1, 3 и 4.

**Приёмка.** Повторные запуски с разным порядком ответов дают одинаковое состояние.

<a id="t3"></a>

## T3 · Успех и отказ при входе не проверяются

**P2 · Факт · S**\
[LoginViewModelTest:11](../app/src/test/java/com/shokhrukhyusupov/music/LoginViewModelTest.kt#L11) · [ExampleUnitTest:15](../app/src/test/java/com/shokhrukhyusupov/music/ExampleUnitTest.kt#L15)

Двойник бросает ошибку при любом вызове. Тесты ограничены редактированием формы. Одна из 20 проверок проверяет арифметику.

**Последствие.** Ошибки состояния загрузки и повторной отправки останутся незамеченными.

**Исправление.** Для сохраняемого сценария входа проверить успех, отказ, отмену и двойное нажатие.

**Приёмка.** Ровно один запрос и один переход при успехе, после отказа доступен повтор.
