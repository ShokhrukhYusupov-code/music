# Ревью Kotlin

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Стиль и типы

По всем production-файлам статический подсчёт дал 0 операторов двойного восклицания, два lateinit для инъекций сервиса, 29 вхождений runCatching. В Activity делегат by viewModels привязан к владельцу. Data classes и sealed interface удачно применены к состоянию сессии и медиатеки. List и Set представляют доступ только для чтения, но не гарантируют неизменность источника. Не стоит добавлять @Stable или @Immutable к изменяемым коллекциям без проверки. В DataStoreSettingsDataSource:90 inline reified ограничен Enum и даёт осмысленную типизацию. Расширения accepts, mix и orderedTabs имеют чистые входы и проверяются отдельно. Массовое применение inline, generics или новых абстракций здесь не окупится.

Большие файлы по числу физических строк — PlaybackController 457, PlaylistDetailScreen 378, HomeScreen 329, LibraryScreen 316. Это повод проверить ответственность, а не метрика дефектов. Компилятор Release отметил избыточный else в DeviceBrowser:145.

<a id="k1"></a>

## K1 · Неправильная семантика отсутствующего аудио

**P2 · Факт · S**\
[TrackRepositoryImpl:47](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/TrackRepositoryImpl.kt#L47) · [TrackRepositoryImpl:100](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/TrackRepositoryImpl.kt#L100) · [PlaybackController:417](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt#L417)

Функция defaultRawAudioUrlFor для незнакомого ID возвращает первый тестовый ресурс. Пустой URL может превратиться в другую запись.

**Последствие.** При неполных метаданных пользователь услышит другой трек.

**Исправление.** Отделить недоступность источника от отсутствующей обложки. Не генерировать URI чужой записи, показывать причину недоступности.

**Приёмка.** Проверить неизвестный ID с пустым URI и отсутствие вызова play для него.

<a id="k2"></a>

## K2 · Дублирование логики редактирования вкладок

**P2 · Факт · M**\
[HomeViewModel:55](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt#L55) · [LibraryViewModel:45](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryViewModel.kt#L45) · [LibraryFolderStore:16](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/LibraryFolderStore.kt#L16)

Два ViewModel повторяют update, оптимистичный перенос и восстановление. При ошибке один читает сохранённый порядок, другой берёт предыдущее значение памяти.

**Последствие.** При двух быстрых переносах после ошибки состояние может расходиться с диском.

**Исправление.** Выделить сохранение и возврат фактического порядка в общий контракт с явной областью профиля и экрана.

**Приёмка.** Два быстрых переноса с ошибкой второго сохраняют первый после перезапуска в каждом разделе.

<a id="k3"></a>

## K3 · Пустые и неиспользуемые контракты

**P3 · Факт · S**\
[AlbumRepository:5](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/AlbumRepository.kt#L5) · [RegisterViewModel:1](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterViewModel.kt#L1) · [RecoveryRoute:1](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryRoute.kt#L1) · [DeviceBrowser:145](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceBrowser.kt#L145)

После удаления альбомов интерфейс AlbumRepository не используется. В register и recovery восемь файлов по две строки. В исчерпывающем when есть лишний else.

**Последствие.** Структура обещает отсутствующие возможности и скрывает добавление вариантов enum.

**Исправление.** После выбора объёма продукта убрать пустые заготовки отдельным изменением и включить проверку предупреждений для нового кода.

**Приёмка.** Поиск вызовов подтверждает отсутствие внешних клиентов, обе сборки проходят без REDUNDANT_ELSE_IN_WHEN.

## Индекс исходников

Пути относительно app/src. Строки включают комментарии и пустые строки.

| Файл | Строк |
|---|---:|
| [androidTest/java/com/shokhrukhyusupov/music/ExampleInstrumentedTest.kt](../app/src/androidTest/java/com/shokhrukhyusupov/music/ExampleInstrumentedTest.kt) | 24 |
| [main/java/com/shokhrukhyusupov/music/MainActivity.kt](../app/src/main/java/com/shokhrukhyusupov/music/MainActivity.kt) | 43 |
| [main/java/com/shokhrukhyusupov/music/MusicApplication.kt](../app/src/main/java/com/shokhrukhyusupov/music/MusicApplication.kt) | 7 |
| [main/java/com/shokhrukhyusupov/music/core/di/DatabaseModule.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/di/DatabaseModule.kt) | 28 |
| [main/java/com/shokhrukhyusupov/music/core/di/PlaylistDataModule.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/di/PlaylistDataModule.kt) | 33 |
| [main/java/com/shokhrukhyusupov/music/core/di/RepositoryModule.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/di/RepositoryModule.kt) | 100 |
| [main/java/com/shokhrukhyusupov/music/core/di/SettingsDataStoreModule.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/di/SettingsDataStoreModule.kt) | 29 |
| [main/java/com/shokhrukhyusupov/music/core/di/StorageModule.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/di/StorageModule.kt) | 20 |
| [main/java/com/shokhrukhyusupov/music/core/locale/AppLanguageManager.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/locale/AppLanguageManager.kt) | 73 |
| [main/java/com/shokhrukhyusupov/music/core/navigation/AppNavHost.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/AppNavHost.kt) | 112 |
| [main/java/com/shokhrukhyusupov/music/core/navigation/AppRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/AppRoute.kt) | 47 |
| [main/java/com/shokhrukhyusupov/music/core/navigation/MainNavGraph.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/MainNavGraph.kt) | 52 |
| [main/java/com/shokhrukhyusupov/music/core/navigation/MusicNavHost.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/MusicNavHost.kt) | 52 |
| [main/java/com/shokhrukhyusupov/music/core/navigation/NavigationExtensions.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/navigation/NavigationExtensions.kt) | 62 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/AppBottomBar.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/AppBottomBar.kt) | 90 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/AppDrawer.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/AppDrawer.kt) | 228 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/AppScaffold.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/AppScaffold.kt) | 27 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/AppSideBar.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/AppSideBar.kt) | 79 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/ArtistAvatar.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/ArtistAvatar.kt) | 47 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/EmptyState.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/EmptyState.kt) | 35 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/FilterRow.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/FilterRow.kt) | 161 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/MixCover.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/MixCover.kt) | 31 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/PlaylistRow.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/PlaylistRow.kt) | 307 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/ReorderableTabs.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/ReorderableTabs.kt) | 201 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/ScrollingHeader.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/ScrollingHeader.kt) | 48 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryInfo.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryInfo.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryItem.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryItem.kt) | 59 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryList.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryList.kt) | 27 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryPicker.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountryPicker.kt) | 185 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountrySearchField.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/CountrySearchField.kt) | 90 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneMasks.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneMasks.kt) | 129 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneNumberTextField.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneNumberTextField.kt) | 252 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneNumberUtils.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneNumberUtils.kt) | 56 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneNumberVisualTransformation.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/phoneNumberField/PhoneNumberVisualTransformation.kt) | 141 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/player/MiniPlayerBar.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/player/MiniPlayerBar.kt) | 136 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/player/PlayerComponents.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/player/PlayerComponents.kt) | 247 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/player/PlayerModels.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/player/PlayerModels.kt) | 19 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/track/TrackCover.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/track/TrackCover.kt) | 57 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/track/TrackRow.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/track/TrackRow.kt) | 112 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/trackactions/TrackActionsBottomSheet.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/trackactions/TrackActionsBottomSheet.kt) | 89 |
| [main/java/com/shokhrukhyusupov/music/core/ui/component/trackactions/TrackActionsSheetContent.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/component/trackactions/TrackActionsSheetContent.kt) | 216 |
| [main/java/com/shokhrukhyusupov/music/core/ui/theme/AppDimensions.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/theme/AppDimensions.kt) | 53 |
| [main/java/com/shokhrukhyusupov/music/core/ui/theme/AppShapes.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/theme/AppShapes.kt) | 13 |
| [main/java/com/shokhrukhyusupov/music/core/ui/theme/AppTheme.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/theme/AppTheme.kt) | 52 |
| [main/java/com/shokhrukhyusupov/music/core/ui/theme/AppTypography.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/theme/AppTypography.kt) | 99 |
| [main/java/com/shokhrukhyusupov/music/core/ui/theme/ColorSchemes.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/theme/ColorSchemes.kt) | 53 |
| [main/java/com/shokhrukhyusupov/music/core/ui/theme/SystemBarsEffect.kt](../app/src/main/java/com/shokhrukhyusupov/music/core/ui/theme/SystemBarsEffect.kt) | 46 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/DataStoreSettingsDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DataStoreSettingsDataSource.kt) | 118 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/DeviceMusic.kt) | 198 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/LocalArtistDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/LocalArtistDataSource.kt) | 9 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/LocalSettingsDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/LocalSettingsDataSource.kt) | 13 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/LocalTrackDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/LocalTrackDataSource.kt) | 9 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteArtistDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteArtistDataSource.kt) | 93 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqlitePlaylistDataSource.kt) | 243 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteTrackDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/local/SqliteTrackDataSource.kt) | 120 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/remote/RemoteArtistDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/RemoteArtistDataSource.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/remote/RemotePlaylistDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/RemotePlaylistDataSource.kt) | 17 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/remote/RemoteTrackDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/RemoteTrackDataSource.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/remote/StubRemoteArtistDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/StubRemoteArtistDataSource.kt) | 23 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/remote/StubRemoteTrackDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/StubRemoteTrackDataSource.kt) | 177 |
| [main/java/com/shokhrukhyusupov/music/data/datasource/remote/StupRemotePlaylistDataSource.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/datasource/remote/StupRemotePlaylistDataSource.kt) | 67 |
| [main/java/com/shokhrukhyusupov/music/data/db/MusicDatabaseHelper.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/db/MusicDatabaseHelper.kt) | 130 |
| [main/java/com/shokhrukhyusupov/music/data/repository/ArtistRepositoryImpl.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/ArtistRepositoryImpl.kt) | 53 |
| [main/java/com/shokhrukhyusupov/music/data/repository/AuthRepositoryImpl.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/AuthRepositoryImpl.kt) | 56 |
| [main/java/com/shokhrukhyusupov/music/data/repository/LibraryFolderStore.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/LibraryFolderStore.kt) | 47 |
| [main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/PlaylistRepositoryImpl.kt) | 146 |
| [main/java/com/shokhrukhyusupov/music/data/repository/SettingsRepositoryImpl.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/SettingsRepositoryImpl.kt) | 21 |
| [main/java/com/shokhrukhyusupov/music/data/repository/TrackRepositoryImpl.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/TrackRepositoryImpl.kt) | 118 |
| [main/java/com/shokhrukhyusupov/music/data/repository/UserRepositoryImpl.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/repository/UserRepositoryImpl.kt) | 48 |
| [main/java/com/shokhrukhyusupov/music/data/storage/CoverStorageManager.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/CoverStorageManager.kt) | 87 |
| [main/java/com/shokhrukhyusupov/music/data/storage/SecureStorageImpl.kt](../app/src/main/java/com/shokhrukhyusupov/music/data/storage/SecureStorageImpl.kt) | 65 |
| [main/java/com/shokhrukhyusupov/music/domain/managers/SessionManager.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/managers/SessionManager.kt) | 40 |
| [main/java/com/shokhrukhyusupov/music/domain/model/Account.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/Account.kt) | 11 |
| [main/java/com/shokhrukhyusupov/music/domain/model/Album.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/Album.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/domain/model/AppSettings.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/AppSettings.kt) | 40 |
| [main/java/com/shokhrukhyusupov/music/domain/model/Artist.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/Artist.kt) | 7 |
| [main/java/com/shokhrukhyusupov/music/domain/model/AuthTokens.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/AuthTokens.kt) | 6 |
| [main/java/com/shokhrukhyusupov/music/domain/model/DeviceLibrary.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/DeviceLibrary.kt) | 35 |
| [main/java/com/shokhrukhyusupov/music/domain/model/LibraryFolder.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/LibraryFolder.kt) | 18 |
| [main/java/com/shokhrukhyusupov/music/domain/model/Playlist.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/Playlist.kt) | 12 |
| [main/java/com/shokhrukhyusupov/music/domain/model/SubscriptionPlan.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/SubscriptionPlan.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/domain/model/Track.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/Track.kt) | 18 |
| [main/java/com/shokhrukhyusupov/music/domain/model/User.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/model/User.kt) | 7 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/AccountRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/AccountRepository.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/AlbumRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/AlbumRepository.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/ArtistRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/ArtistRepository.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/AuthRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/AuthRepository.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/PlaylistRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/PlaylistRepository.kt) | 16 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/SecureStorage.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/SecureStorage.kt) | 12 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/SettingsRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/SettingsRepository.kt) | 13 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/TrackRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/TrackRepository.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/domain/repository/UserRepository.kt](../app/src/main/java/com/shokhrukhyusupov/music/domain/repository/UserRepository.kt) | 10 |
| [main/java/com/shokhrukhyusupov/music/playback/MusicPlaybackService.kt](../app/src/main/java/com/shokhrukhyusupov/music/playback/MusicPlaybackService.kt) | 75 |
| [main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackController.kt) | 457 |
| [main/java/com/shokhrukhyusupov/music/playback/PlaybackErrorBanner.kt](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackErrorBanner.kt) | 56 |
| [main/java/com/shokhrukhyusupov/music/playback/PlaybackQueue.kt](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackQueue.kt) | 141 |
| [main/java/com/shokhrukhyusupov/music/playback/PlaybackUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/playback/PlaybackUiState.kt) | 15 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginRoute.kt) | 21 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginScreen.kt) | 193 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginUiState.kt) | 13 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/login/LoginViewModel.kt) | 87 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryRoute.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryScreen.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryUiState.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/recovery/RecoveryViewModel.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterRoute.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterScreen.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterUiState.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/auth/register/RegisterViewModel.kt) | 2 |
| [main/java/com/shokhrukhyusupov/music/presentation/device/DeviceBrowser.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceBrowser.kt) | 251 |
| [main/java/com/shokhrukhyusupov/music/presentation/device/DeviceMusicViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceMusicViewModel.kt) | 37 |
| [main/java/com/shokhrukhyusupov/music/presentation/device/DeviceSettings.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/device/DeviceSettings.kt) | 239 |
| [main/java/com/shokhrukhyusupov/music/presentation/home/HomeRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeRoute.kt) | 94 |
| [main/java/com/shokhrukhyusupov/music/presentation/home/HomeScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeScreen.kt) | 329 |
| [main/java/com/shokhrukhyusupov/music/presentation/home/HomeUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeUiState.kt) | 15 |
| [main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/home/HomeViewModel.kt) | 141 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/DevicePlaylists.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/DevicePlaylists.kt) | 49 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/FolderSettingsScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/FolderSettingsScreen.kt) | 157 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/LibraryContent.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryContent.kt) | 179 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/LibraryHeader.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryHeader.kt) | 251 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/LibraryRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryRoute.kt) | 17 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/LibraryScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryScreen.kt) | 316 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/LibraryTab.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryTab.kt) | 13 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/LibraryUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryUiState.kt) | 18 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/LibraryViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/LibraryViewModel.kt) | 92 |
| [main/java/com/shokhrukhyusupov/music/presentation/library/component/CreatePlaylistDialog.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/library/component/CreatePlaylistDialog.kt) | 116 |
| [main/java/com/shokhrukhyusupov/music/presentation/main/MainRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/main/MainRoute.kt) | 51 |
| [main/java/com/shokhrukhyusupov/music/presentation/main/MainShell.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/main/MainShell.kt) | 94 |
| [main/java/com/shokhrukhyusupov/music/presentation/main/MainShellState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/main/MainShellState.kt) | 104 |
| [main/java/com/shokhrukhyusupov/music/presentation/model/TrackUiModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/model/TrackUiModel.kt) | 8 |
| [main/java/com/shokhrukhyusupov/music/presentation/player/PlayerRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/player/PlayerRoute.kt) | 37 |
| [main/java/com/shokhrukhyusupov/music/presentation/player/PlayerScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/player/PlayerScreen.kt) | 126 |
| [main/java/com/shokhrukhyusupov/music/presentation/player/QueueScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/player/QueueScreen.kt) | 235 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailErrorScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailErrorScreen.kt) | 96 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailLoadingScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailLoadingScreen.kt) | 116 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailRoute.kt) | 69 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailScreen.kt) | 378 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailUiState.kt) | 20 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/PlaylistDetailViewModel.kt) | 157 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistRoute.kt) | 50 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistScreen.kt) | 186 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistUiState.kt) | 13 |
| [main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/playlist/addtracks/AddTracksToPlaylistViewModel.kt) | 134 |
| [main/java/com/shokhrukhyusupov/music/presentation/premium/PremiumRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/premium/PremiumRoute.kt) | 9 |
| [main/java/com/shokhrukhyusupov/music/presentation/premium/PremiumScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/premium/PremiumScreen.kt) | 186 |
| [main/java/com/shokhrukhyusupov/music/presentation/root/AppRoot.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/root/AppRoot.kt) | 30 |
| [main/java/com/shokhrukhyusupov/music/presentation/root/RootUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/root/RootUiState.kt) | 16 |
| [main/java/com/shokhrukhyusupov/music/presentation/root/RootViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/root/RootViewModel.kt) | 37 |
| [main/java/com/shokhrukhyusupov/music/presentation/search/SearchRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/search/SearchRoute.kt) | 9 |
| [main/java/com/shokhrukhyusupov/music/presentation/search/SearchScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/search/SearchScreen.kt) | 11 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsDivider.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsDivider.kt) | 21 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsItem.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsItem.kt) | 62 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsRoute.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsRoute.kt) | 21 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsScreen.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsScreen.kt) | 275 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsSection.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsSection.kt) | 32 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsSelectionDialogs.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsSelectionDialogs.kt) | 136 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsUiState.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsUiState.kt) | 15 |
| [main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsViewModel.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/settings/SettingsViewModel.kt) | 163 |
| [main/java/com/shokhrukhyusupov/music/presentation/track/TrackMenu.kt](../app/src/main/java/com/shokhrukhyusupov/music/presentation/track/TrackMenu.kt) | 118 |
| [test/java/com/shokhrukhyusupov/music/DeviceMusicTest.kt](../app/src/test/java/com/shokhrukhyusupov/music/DeviceMusicTest.kt) | 38 |
| [test/java/com/shokhrukhyusupov/music/DevicePlaylistsTest.kt](../app/src/test/java/com/shokhrukhyusupov/music/DevicePlaylistsTest.kt) | 39 |
| [test/java/com/shokhrukhyusupov/music/ExampleUnitTest.kt](../app/src/test/java/com/shokhrukhyusupov/music/ExampleUnitTest.kt) | 17 |
| [test/java/com/shokhrukhyusupov/music/HomeFiltersTest.kt](../app/src/test/java/com/shokhrukhyusupov/music/HomeFiltersTest.kt) | 34 |
| [test/java/com/shokhrukhyusupov/music/LibraryFolderTest.kt](../app/src/test/java/com/shokhrukhyusupov/music/LibraryFolderTest.kt) | 37 |
| [test/java/com/shokhrukhyusupov/music/LoginViewModelTest.kt](../app/src/test/java/com/shokhrukhyusupov/music/LoginViewModelTest.kt) | 35 |
| [test/java/com/shokhrukhyusupov/music/TabOrderTest.kt](../app/src/test/java/com/shokhrukhyusupov/music/TabOrderTest.kt) | 47 |
