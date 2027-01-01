# Сборка и зависимости

[Обзор](PROJECT_OVERVIEW.md) · [Реестр](TECHNICAL_DEBT.md) · 7eb27cb

## Конфигурация

Один модуль :app, settings.gradle.kts:26. Android application plugin 9.5.3, Kotlin Compose и Serialization 2.4.20, KSP 2.3.12, Hilt 2.60.1. В модуле нет отдельного kotlin-android. Wrapper Gradle 9.9.3, daemon JVM 25 по gradle-daemon-jvm.properties, source и target Java 11. Foojay resolver 1.0.0. compileSdk 37.2, targetSdk 37, minSdk 24. Конфигурационный кеш включён, heap Gradle 2048 MiB. Репозитории Google и Maven Central, плагины также Gradle Plugin Portal, FAIL_ON_PROJECT_REPOS.

## Прямые зависимости releaseRuntimeClasspath

Фактический вывод локального Gradle после разрешения версий, включая стандартную библиотеку. Стрелки показывают выбор версии. В графе также есть coroutines-core-jvm 1.9.0 и OkHttp 4.12.0.

- `org.jetbrains.kotlin:kotlin-stdlib:2.4.20`
- `androidx.compose:compose-bom:2025.02.00`
- `androidx.activity:activity-compose:1.13.0`
- `androidx.compose.foundation:foundation -> 1.10.5`
- `androidx.compose.material3:material3 -> 1.3.1`
- `androidx.compose.ui:ui -> 1.11.2`
- `androidx.compose.ui:ui-graphics -> 1.11.2`
- `androidx.compose.ui:ui-tooling-preview -> 1.11.2`
- `androidx.core:core-ktx:1.19.0`
- `androidx.datastore:datastore-core:1.2.1`
- `androidx.lifecycle:lifecycle-runtime-ktx:2.11.0`
- `androidx.navigation:navigation-compose:2.10.1`
- `org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0`
- `androidx.compose.material:material-icons-extended -> 1.7.8`
- `com.googlecode.libphonenumber:libphonenumber:9.0.38`
- `androidx.datastore:datastore-preferences:1.2.1`
- `com.google.dagger:hilt-android:2.60.1`
- `androidx.hilt:hilt-navigation-compose:1.4.0`
- `androidx.core:core-splashscreen:1.2.0`
- `io.coil-kt:coil-compose:2.7.0`
- `androidx.appcompat:appcompat:1.7.1`
- `androidx.media3:media3-exoplayer:1.11.1`
- `androidx.media3:media3-session:1.11.1`
- `androidx.media3:media3-common:1.11.1`

KSP использует hilt-compiler 2.60.1. Debug включает ui-tooling и ui-test-manifest. Unit — JUnit 4.13.2. AndroidTest — Compose BOM, ui-test-junit4, Espresso Core 3.7.0, AndroidX JUnit 1.3.0. Неразрешённых узлов FAILED в отчёте runtime нет. Прямые datastore-core и preferences, media3-common и exoplayer не означают две загруженные копии пакета. Перед удалением проверять использование API и dependencyInsight.

Локальный Lint предлагает проверить патчи Gradle 9.9.4, Lifecycle 2.11.1, Activity 1.13.1, Navigation 2.10.2, Media3 1.11.2 и libphonenumber 9.0.46. Это подсказки из локальной базы, без вывода об актуальности или обязательности обновления. Сначала проверить варианты отдельно, затем совместимость Kotlin, Compose plugin, KSP и Hilt на чистой сборке. Перед сменой BOM сравнить граф и скриншоты. Для DataStore 1.3, Core 1.20, AppCompat 1.8 и Serialization 1.13 проверить API, minSdk и чтение старых файлов. Сканирование CVE по внешней базе не выполнялось.

<a id="g1"></a>

## G1 · Заявленная и разрешённая версии Compose расходятся

**P2 · Факт · M**\
[libs.versions.toml:11](../gradle/libs.versions.toml#L11) · [libs.versions.toml:22](../gradle/libs.versions.toml#L22) · [app/build.gradle.kts:12](../app/build.gradle.kts#L12)

Версия foundation 1.13.1 задана отдельной строкой каталога без привязки к alias. Реальный runtime выбрал foundation 1.10.5, ui 1.11.2, Material3 1.3.1. Комментарий в Gradle указывает другое основание выбора SDK.

**Последствие.** Трудно воспроизводить совместимость. Наличие разных номеров не доказывает конфликт.

**Исправление.** Снять dependencyInsight по этим трём артефактам, убрать неиспользуемую запись, фиксировать согласованный граф. Воспроизвести предупреждение Configuration.setVisible со стеком до миграции Gradle 11.

**Приёмка.** Debug, Release, UI-тесты и отчёт графа в CI на зафиксированном toolchain.

<a id="g2"></a>

## G2 · Неполное описание воспроизводимой сборки

**P2 · Факт · S**\
[README.md:35](../README.md#L35) · [gradle/gradle-daemon-jvm.properties:1](../gradle/gradle-daemon-jvm.properties#L1) · [gradle/wrapper/gradle-wrapper.properties:3](../gradle/wrapper/gradle-wrapper.properties#L3)

README говорит о JDK 17+, критерий daemon указывает 25. В wrapper нет distributionSha256Sum, не найдены verification-metadata и lockfiles.

**Последствие.** Офлайн-сборка на рабочем компьютере не гарантирует старт чистого агента и проверку происхождения артефактов.

**Исправление.** Описать bootstrap и daemon отдельно, проверить на чистом агенте, получить контрольную сумму из доверенного канала и зафиксировать проверенные зависимости.

**Приёмка.** Сборка повторяется с пустым кешем, при неожиданном изменении артефакта проверка останавливает выпуск.

## Приложение. Узлы графа releaseRuntimeClasspath

Координаты из отчёта Gradle с учётом замены версии, включая платформы и ограничения. Число узлов не равно числу библиотек в APK.

- `androidx.activity:activity-compose:1.13.0`
- `androidx.activity:activity-ktx:1.13.0`
- `androidx.activity:activity:1.13.0`
- `androidx.annotation:annotation-experimental:1.4.1`
- `androidx.annotation:annotation-jvm:1.10.0`
- `androidx.annotation:annotation:1.10.0`
- `androidx.appcompat:appcompat-resources:1.7.1`
- `androidx.appcompat:appcompat:1.7.1`
- `androidx.arch.core:core-common:2.2.0`
- `androidx.arch.core:core-runtime:2.2.0`
- `androidx.autofill:autofill:1.0.0`
- `androidx.collection:collection-jvm:1.5.0`
- `androidx.collection:collection-ktx:1.5.0`
- `androidx.collection:collection:1.5.0`
- `androidx.compose.animation:animation-android:1.10.5`
- `androidx.compose.animation:animation-core-android:1.10.5`
- `androidx.compose.animation:animation-core:1.10.5`
- `androidx.compose.animation:animation:1.10.5`
- `androidx.compose.foundation:foundation-android:1.10.5`
- `androidx.compose.foundation:foundation-layout-android:1.10.5`
- `androidx.compose.foundation:foundation-layout:1.10.5`
- `androidx.compose.foundation:foundation:1.10.5`
- `androidx.compose.material3:material3-android:1.3.1`
- `androidx.compose.material3:material3:1.3.1`
- `androidx.compose.material:material-icons-core-android:1.7.8`
- `androidx.compose.material:material-icons-core:1.7.8`
- `androidx.compose.material:material-icons-extended-android:1.7.8`
- `androidx.compose.material:material-icons-extended:1.7.8`
- `androidx.compose.material:material-ripple-android:1.7.8`
- `androidx.compose.material:material-ripple:1.7.8`
- `androidx.compose.runtime:runtime-android:1.11.2`
- `androidx.compose.runtime:runtime-annotation-android:1.11.2`
- `androidx.compose.runtime:runtime-annotation:1.11.2`
- `androidx.compose.runtime:runtime-retain-android:1.11.2`
- `androidx.compose.runtime:runtime-retain:1.11.2`
- `androidx.compose.runtime:runtime-saveable-android:1.11.2`
- `androidx.compose.runtime:runtime-saveable:1.11.2`
- `androidx.compose.runtime:runtime:1.11.2`
- `androidx.compose.ui:ui-android:1.11.2`
- `androidx.compose.ui:ui-geometry-android:1.11.2`
- `androidx.compose.ui:ui-geometry:1.11.2`
- `androidx.compose.ui:ui-graphics-android:1.11.2`
- `androidx.compose.ui:ui-graphics:1.11.2`
- `androidx.compose.ui:ui-text-android:1.11.2`
- `androidx.compose.ui:ui-text:1.11.2`
- `androidx.compose.ui:ui-tooling-preview-android:1.11.2`
- `androidx.compose.ui:ui-tooling-preview:1.11.2`
- `androidx.compose.ui:ui-unit-android:1.11.2`
- `androidx.compose.ui:ui-unit:1.11.2`
- `androidx.compose.ui:ui-util-android:1.11.2`
- `androidx.compose.ui:ui-util:1.11.2`
- `androidx.compose.ui:ui:1.11.2`
- `androidx.compose:compose-bom:2025.02.00`
- `androidx.concurrent:concurrent-futures:1.2.0`
- `androidx.core:core-ktx:1.19.0`
- `androidx.core:core-splashscreen:1.2.0`
- `androidx.core:core-viewtree:1.0.0`
- `androidx.core:core:1.19.0`
- `androidx.cursoradapter:cursoradapter:1.0.0`
- `androidx.customview:customview-poolingcontainer:1.0.0`
- `androidx.customview:customview:1.0.0`
- `androidx.datastore:datastore-android:1.2.1`
- `androidx.datastore:datastore-core-android:1.2.1`
- `androidx.datastore:datastore-core-okio-jvm:1.2.1`
- `androidx.datastore:datastore-core-okio:1.2.1`
- `androidx.datastore:datastore-core:1.2.1`
- `androidx.datastore:datastore-preferences-android:1.2.1`
- `androidx.datastore:datastore-preferences-core-android:1.2.1`
- `androidx.datastore:datastore-preferences-core:1.2.1`
- `androidx.datastore:datastore-preferences-external-protobuf:1.2.1`
- `androidx.datastore:datastore-preferences-proto:1.2.1`
- `androidx.datastore:datastore-preferences:1.2.1`
- `androidx.datastore:datastore:1.2.1`
- `androidx.documentfile:documentfile:1.0.0`
- `androidx.drawerlayout:drawerlayout:1.0.0`
- `androidx.dynamicanimation:dynamicanimation:1.0.0`
- `androidx.emoji2:emoji2-views-helper:1.4.0`
- `androidx.emoji2:emoji2:1.4.0`
- `androidx.exifinterface:exifinterface:1.3.7`
- `androidx.fragment:fragment:1.5.4`
- `androidx.graphics:graphics-path:1.0.1`
- `androidx.hilt:hilt-lifecycle-viewmodel-compose:1.4.0`
- `androidx.hilt:hilt-lifecycle-viewmodel:1.4.0`
- `androidx.hilt:hilt-navigation-compose:1.4.0`
- `androidx.interpolator:interpolator:1.0.0`
- `androidx.legacy:legacy-support-core-utils:1.0.0`
- `androidx.lifecycle:lifecycle-common-java8:2.11.0`
- `androidx.lifecycle:lifecycle-common-jvm:2.11.0`
- `androidx.lifecycle:lifecycle-common:2.11.0`
- `androidx.lifecycle:lifecycle-livedata-core-ktx:2.11.0`
- `androidx.lifecycle:lifecycle-livedata-core:2.11.0`
- `androidx.lifecycle:lifecycle-livedata:2.11.0`
- `androidx.lifecycle:lifecycle-process:2.11.0`
- `androidx.lifecycle:lifecycle-runtime-android:2.11.0`
- `androidx.lifecycle:lifecycle-runtime-compose-android:2.11.0`
- `androidx.lifecycle:lifecycle-runtime-compose:2.11.0`
- `androidx.lifecycle:lifecycle-runtime-ktx-android:2.11.0`
- `androidx.lifecycle:lifecycle-runtime-ktx:2.11.0`
- `androidx.lifecycle:lifecycle-runtime:2.11.0`
- `androidx.lifecycle:lifecycle-service:2.11.0`
- `androidx.lifecycle:lifecycle-viewmodel-android:2.11.0`
- `androidx.lifecycle:lifecycle-viewmodel-compose-android:2.11.0`
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0`
- `androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.0`
- `androidx.lifecycle:lifecycle-viewmodel-savedstate-android:2.11.0`
- `androidx.lifecycle:lifecycle-viewmodel-savedstate:2.11.0`
- `androidx.lifecycle:lifecycle-viewmodel:2.11.0`
- `androidx.loader:loader:1.0.0`
- `androidx.localbroadcastmanager:localbroadcastmanager:1.0.0`
- `androidx.media3:media3-common:1.11.1`
- `androidx.media3:media3-container:1.11.1`
- `androidx.media3:media3-database:1.11.1`
- `androidx.media3:media3-datasource:1.11.1`
- `androidx.media3:media3-decoder:1.11.1`
- `androidx.media3:media3-exoplayer:1.11.1`
- `androidx.media3:media3-extractor:1.11.1`
- `androidx.media3:media3-session:1.11.1`
- `androidx.media:media:1.7.0`
- `androidx.navigation:navigation-common-android:2.10.1`
- `androidx.navigation:navigation-common:2.10.1`
- `androidx.navigation:navigation-compose-android:2.10.1`
- `androidx.navigation:navigation-compose:2.10.1`
- `androidx.navigation:navigation-runtime-android:2.10.1`
- `androidx.navigation:navigation-runtime:2.10.1`
- `androidx.navigationevent:navigationevent-android:1.1.2`
- `androidx.navigationevent:navigationevent-compose-android:1.1.2`
- `androidx.navigationevent:navigationevent-compose:1.1.2`
- `androidx.navigationevent:navigationevent:1.1.2`
- `androidx.print:print:1.0.0`
- `androidx.profileinstaller:profileinstaller:1.4.0`
- `androidx.resourceinspection:resourceinspection-annotation:1.0.1`
- `androidx.savedstate:savedstate-android:1.5.0`
- `androidx.savedstate:savedstate-compose-android:1.5.0`
- `androidx.savedstate:savedstate-compose:1.5.0`
- `androidx.savedstate:savedstate-ktx:1.5.0`
- `androidx.savedstate:savedstate:1.5.0`
- `androidx.startup:startup-runtime:1.1.1`
- `androidx.tracing:tracing:1.2.0`
- `androidx.transition:transition:1.6.0`
- `androidx.vectordrawable:vectordrawable-animated:1.1.0`
- `androidx.vectordrawable:vectordrawable:1.1.0`
- `androidx.versionedparcelable:versionedparcelable:1.1.1`
- `androidx.viewpager:viewpager:1.0.0`
- `androidx.window:window-core-android:1.5.0`
- `androidx.window:window-core:1.5.0`
- `androidx.window:window:1.5.0`
- `com.google.accompanist:accompanist-drawablepainter:0.32.0`
- `com.google.code.findbugs:jsr305:3.0.2`
- `com.google.dagger:dagger-lint-aar:2.60.1`
- `com.google.dagger:dagger:2.60.1`
- `com.google.dagger:hilt-android:2.60.1`
- `com.google.dagger:hilt-core:2.60.1`
- `com.google.guava:failureaccess:1.0.2`
- `com.google.guava:guava:33.3.1-android`
- `com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava`
- `com.googlecode.libphonenumber:libphonenumber:9.0.38`
- `com.squareup.okhttp3:okhttp:4.12.0`
- `com.squareup.okio:okio-jvm:3.9.1`
- `com.squareup.okio:okio:3.9.1`
- `io.coil-kt:coil-base:2.7.0`
- `io.coil-kt:coil-compose-base:2.7.0`
- `io.coil-kt:coil-compose:2.7.0`
- `io.coil-kt:coil:2.7.0`
- `jakarta.inject:jakarta.inject-api:2.0.1`
- `javax.inject:javax.inject:1`
- `org.jetbrains.kotlin:kotlin-stdlib-common:2.4.20`
- `org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.9.0`
- `org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.9.0`
- `org.jetbrains.kotlin:kotlin-stdlib:2.4.20`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-bom:1.9.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.9.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0`
- `org.jetbrains.kotlinx:kotlinx-serialization-bom:1.11.0`
- `org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.11.0`
- `org.jetbrains.kotlinx:kotlinx-serialization-core:1.11.0`
- `org.jetbrains.kotlinx:kotlinx-serialization-json-jvm:1.11.0`
- `org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0`
- `org.jetbrains:annotations:23.0.0`
- `org.jspecify:jspecify:1.0.0`
