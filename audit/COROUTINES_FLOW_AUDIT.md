# Корутины, Flow и конкурентный доступ

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Модель выполнения

В production обнаружены 21 viewModelScope.launch, 4 stateIn, 35 collectAsStateWithLifecycle, 17 LaunchedEffect, без runBlocking и GlobalScope. RootViewModel использует Eagerly для splash, SessionManager — WhileSubscribed(5000), аватары запускаются Lazily. Вкладки и настройки используют эффекты с ключами. Канал Saved для добавления треков отделяет событие навигации от длительного состояния. У сканера процессный SupervisorJob + IO и Mutex, у плеера Main.immediate, у сессии Default. Явного цикла захвата блокировок не обнаружено. Общий CoroutineExceptionHandler не заменит обработку ошибок конкретной операции.

<a id="c1"></a>

## C1 · Параллельные подключения и потеря команд плеера

**P1 · Риск · M**\
[PlaybackController:141](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L141) · [PlaybackController:407](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L407) · [AppNavHost:42](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/AppNavHost.kt#L42) · [HomeViewModel:38](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt#L38) · [PlaylistDetailViewModel:43](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailViewModel.kt#L43)

connect проверяет только готовый controller. До завершения buildAsync повторные обращения создают новые future. pendingAction имеет один слот. release не отменяет предыдущую попытку.

**Последствие.** При быстром старте теряются enqueue, возможны лишние слушатели и устаревшее подключение после release.

**Исправление.** Хранить одну попытку с состоянием Connecting. Упорядочить команды, освобождать устаревшие результаты, обработать disconnect. Не останавливать фоновое воспроизведение при повороте.

**Приёмка.** С задержанным connect два enqueue и play проходят ровно один раз. При release до callback нет привязки старого контроллера.

<a id="c2"></a>

## C2 · Поздний ответ может вернуть устаревший каталог

**P1 · Риск · M**\
[HomeViewModel:51](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt#L51) · [HomeViewModel:75](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt#L75) · [TrackRepositoryImpl:22](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/TrackRepositoryImpl.kt#L22)

Коллектор при изменении tracks вызывает loadTracks, создающий новую независимую задачу. Более ранний результат обновляет тот же StateFlow.

**Последствие.** После отзыва разрешения или повторного сканирования старый результат может перезаписать новый.

**Исправление.** Перенести suspend-загрузку в collectLatest с проверкой поколения перед публикацией и без запуска вложенной независимой задачи.

**Приёмка.** Завершить два запроса в обратном порядке. На экране остаётся только актуальный каталог.

<a id="c3"></a>

## C3 · Отмена сканирования отмечается как поломка каталога

**P1 · Факт · M**\
[DeviceMusic:54](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L54) · [DeviceMusic:140](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L140) · [DeviceMusic:166](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt#L166)

Observer отменяет предыдущую pending-задачу. CancellationException ставит failed даже при штатной отмене. Блокирующий query без CancellationSignal и цикл Cursor не проверяют активность.

**Последствие.** Повторные изменения файлов или уход с экрана могут вызвать ложную ошибку и длительное ожидание Mutex.

**Исправление.** Разделить отмену debounce и фактического сканирования, передавать CancellationSignal, проверять ensureActive и сохранять последний успешный снимок.

**Приёмка.** Серия из 50 уведомлений и отмена потребителя не переводят каталог в failed, последний результат актуален.

<a id="c4"></a>

## C4 · Обновление плейлиста можно пропустить

**P2 · Риск · M**\
[PlaylistRepositoryImpl:30](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt#L30) · [PlaylistDetailViewModel:53](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailViewModel.kt#L53) · [PlaylistRepositoryImpl:118](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt#L118)

SharedFlow без replay использует onSubscription для первоначального чтения. При отсутствии слушателей сигнал теряется. При подписке повторная загрузка исправляет часть случаев, но коллекция не наблюдает SQLite напрямую.

**Последствие.** При двух экземплярах источника или записи в обход репозитория открытый список устареет.

**Исправление.** Привязать поток к изменениям локального хранилища или централизовать все записи и хранить ревизию на плейлист.

**Приёмка.** Проверить два подписчика, паузу подписки и повторный вход. Успешная запись всегда видна после возобновления.
