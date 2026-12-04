# Баги и предложения

Собрано по метке `#b` из всех чатов Telegram (`Чат МЭШ expressive` `-1004379014136`, директ канала `МЭШ expressive Messages` `-2072651553118`, `емэш тестеры` `-1005695865347` и личные сообщения) с контекстом в радиусе +-10 сообщений **после последнего релиза/хотфикса (`v2.9.5`, `03.12.2026 00:29 МСК`)**.

---

## Баги

1. **[ИСПРАВЛЕНО] Чрезмерная прозрачность bottom sheet**
   - **Источник:** `емэш тестеры` (`#647` `@warthunderplayer2`, `03.12.2026 01:12 МСК`, реплай `#648` и `#650` `@Ametist1337` `#b`, `03.12.2026 12:43 МСК`, скриншот).
   - **Контекст:** Тестер указал на слишком прозрачный фон шторки, автор подтвердил, что забыл поправить прозрачность для этого bottom sheet (`#648`).
   - **Причина:** В `Theme.kt:117-127` при `translucentCards = true` все токены `surfaceContainer*` перезаписываются с `.copy(alpha = clampedAlpha)` (до `0.35f`). У двух `ModalBottomSheet` отсутствует `.copy(alpha = 1f)`: `WorkbookScreen.kt:338-346` и `CirclesScreen.kt:796-801` (`CircleDetailBottomSheet`). Также `.copy(alpha = 1f)` отсутствует у новых попапов/диалогов: `DashboardEditorComponents.kt:834`, `AppearanceCustomizationSheets.kt:1695-1720` и `AlertDialog` в `SettingsScreen.kt:1173, 1271, 1370`.
   - **Статус:** Добавлен `.copy(alpha = 1f)` в `WorkbookScreen.kt`, `CirclesScreen.kt`, `DashboardEditorComponents.kt` и `AppearanceCustomizationSheets.kt` (`AlertDialog` в `SettingsScreen.kt` уже имели `.copy(alpha = 1f)`).

2. **[ИСПРАВЛЕНО] Вылеты приложения (`2.9.5 (41)`) и вечная загрузка QR «Москвёнка»**
   - **Источник:** `Чат МЭШ expressive` (`#7559` `@usuwin`, `#b`, `03.12.2026 07:59 МСК`, диагностика `2.9.5 (41)`, `rgn=77`).
   - **Контекст:** Продолжение жалобы на вылеты (`#7397` / `#7412`), пользователь приложил диагностику `App: 2.9.5 (41)` на `Xiaomi 2510EPC8BG` (`Logs (0)`) и добавил, что карта «Москвёнок» для входа по QR вечно грузится. По фиксу QR тестировался `preview-25.apk` от `@DB0918` (`#7606`, `#7611`) и открыт PR #9 (`#7788`).
   - **Причина:**
     - **Краши:** В `WidgetUpdateManager.updateAllWidgets` (`WidgetActions.kt:98-107`, вызывается из `MeshMainViewModel.kt:2154` на `Dispatchers.IO`) вызов `scheduleNextTick(context)` (`WidgetActions.kt:106`) и `WidgetTickReceiver.onReceive` (`WidgetActions.kt:81-92`) не обёрнуты в `try/catch`/`runCatching`. `scheduleNextTick` вызывает `WidgetStateReader.read()` (`WidgetStateReader.kt:195-325`), который без защиты читает Gson-кэш (`cachedSubjectSummaries`, `cachedHomeworkList`, `cachedAttendance`, `cachedScheduleToday`) — при `null` в Kotlin non-null полях старого кэша возникает неперехваченный `NPE`, роняющий процесс. Дополнительно `updateAllWidgets` выполняется безусловно, даже если виджеты не добавлены на рабочий стол.
     - **Вечная загрузка QR:** В `MoskvenokRepository.load()` (`MoskvenokRepository.kt:71-116`) после 8 попыток поллинга по `1.5с` при `refresh != 0` / пустом `barcodePayload` возвращается `processing = true`, и `MoskvenokProcessingCard` (`MoskvenokScreen.kt:104-109, 255-289`) показывает бесконечный `CircularProgressIndicator` без авто-повтора. До этого `obtainSession()` (`MoskvenokApi.kt:204-258`) + `withSessionRetry` могут блокировать UI на 40–60с. После PR #9 (`df1831d`, `hasQrCookieSession` = `jar.isNotEmpty()`) пользователи со старым/неполным `authCookies` также сразу попадают в этот поток.
   - **Статус:** В `WidgetActions.kt` добавлен пропуск при отсутствии виджетов и `runCatching` вокруг `WidgetTickReceiver`/`scheduleNextTick`; в `WidgetStateReader.kt` чтения кэша обёрнуты в `runCatching`; в `MoskvenokScreen.kt` добавлен авто-ретрай через `5s` и кнопка «Переподключить QR-сессию».

3. **[ИСПРАВЛЕНО] Виджет расписания показывает вчерашний день**
   - **Источник:** `Чат МЭШ expressive` (`#7561–7562` `@cerweb`, `#b`, `03.12.2026 08:05 МСК`, скриншоты) и ЛС (`@ondhu`, `8880546221`, `#324741–324748`, реплай `#324752` `@Ametist1337` `#b`, `03.12.2026 08:33 МСК`, скриншоты и логи).
   - **Контекст:** В четверг виджет показывал среду, в пятницу — четверг (о том же писал `@Barsickkkkk` в `#7763`). У `@slowdiwe` с VPN отображалось корректно (`#7563–7565`), у `@cerweb` — сбоило и с VPN, и без (`#7566–7570`). `@ondhu` также попросил автообновление минут на виджете без ручной перезагрузки (`#324759–324761`).
   - **Причина:**
     - **Вчерашний день:** `WidgetStateReader.read()` (`WidgetStateReader.kt:195-213`) читает только плоский `session.cachedScheduleToday` (без проверки `lesson.date == todayStr`) и полностью игнорирует `session.cachedWeekSchedule[todayStr]`. После полуночи виджет показывает вчерашние уроки до открытия приложения или ручного нажатия кнопки обновления.
     - **Не обновляются минуты:** `WidgetActions.kt:149` использует неточный `alarmManager.set(AlarmManager.RTC, ...)` без `AllowWhileIdle` (Android откладывает/глушит тики в Doze); при отсутствии текущего урока/перемены ставится интервал `15` минут (`WidgetActions.kt:138-142`); тики не запускаются в `ScheduleWidgetReceiver.onEnabled`/`onUpdate` (`ScheduleWidget.kt:54-56`), `MeshApplication.onCreate()` (`MeshApplication.kt:14-22`) и не восстанавливаются по `BOOT_COMPLETED`/`DATE_CHANGED` в `AndroidManifest.xml:128-130`.
   - **Статус:** `WidgetStateReader.kt` берёт расписание из `cachedWeekSchedule[todayStr]` / `[tomorrowStr]` с проверкой `lesson.date`; `WidgetActions.kt` переведён на `setExactAndAllowWhileIdle` / `setAndAllowWhileIdle` и расчёт времени до следующего урока; добавлены `ScheduleWidgetReceiver.onEnabled`/`onUpdate`, запуск в `MeshApplication.kt` и фильтры `DATE_CHANGED`/`TIME_SET`/`TIMEZONE_CHANGED`/`MY_PACKAGE_REPLACED` в `AndroidManifest.xml`.

4. **[ИСПРАВЛЕНО] Не отображаются заказанные обеды**
   - **Источник:** ЛС (`@diser_12315`, `2080150662`, `#324811–324814`, реплай `#324825` `@Ametist1337` `#b заказы`, `03.12.2026 11:30 МСК`, скриншоты).
   - **Контекст:** Выборочно заказанный в школе обед не отображается в приложении. Автор пообещал добавить поддержку заказов (`#324823`, `#324826–324827`).
   - **Причина:** По схеме официального клиента (`mesh_reverse/dnevnik_3.93.3_decompiled.js:3023800-3023915`, `2089330-2089741`) предзаказы запрашиваются через `GET /api/food/meals/v3/orders` с `from = today`, `to = today + 14 дней`, `orderType = [3]` (предзаказ), `status = [0, 3]` и `/api/food/meals/v3/orders/preorder/summary`. В `MeshRepository.kt:3442-3444` передаётся `to = todayStr` (отсекает заказы на будущие дни), не передаются `orderType`, `status`, `limit` (дефолт 10); в `OrderItemDTO`/`ComplexDTO` (`MeshApiService.kt:202-238`) отсутствуют `onDate`, `status`, `complexItems` (выборочные блюда), а в `MealsBalance` (`MeshModels.kt:1091-1106`) и `MealsScreen.kt:70-310` нет секции заказанных обедов.
   - **Статус:** Расширены `OrderItemDTO`/`ComplexDTO` (`onDate`, `status`, `complexItems`) и `MeshMealsApi.getOrders`, добавлена загрузка предзаказов на 14 дней вперёд (`orderType = [3]`) в `MeshRepository.kt`, модель `MealPreorderItem` в `MeshModels.kt` и секция «Заказанные обеды» в `MealsScreen.kt`.

5. **[ИСПРАВЛЕНО] Приходят уведомления о старых / «липовых» оценках**
   - **Источник:** `Чат МЭШ expressive` (`#7607` и `#7613` `@Bef41k`, `#b`, `03.12.2026 12:19` и `13:22 МСК`, скриншоты).
   - **Контекст:** Пользователь повторно пожаловался на поток уведомлений о старых оценках; автор рекомендовал обновиться (`#7610`, `#7617`).
   - **Причина:**
     - В `SessionManager.kt:841` `marksNotifySeenIds` жёстко обрезается до `takeLast(600)`, из-за чего старые ID оценок вытесняются и срабатывают повторно (`logout()` на `927-928` также не очищает `marks_notify_seen_ids_ordered`).
     - `refreshMarksOnly()` (`MeshRepository.kt:1818-1898`) грузит только `getSubjectMarksShort`, а `fetchRemoteData()` (`2960-3157`) объединяет `/marks` + `getSubjectMarksShort` (где есть детальные `pointDate`/`createdAt`). Из-за расхождения полей при переключении срабатывает ветка `oldMark != null` в `MarksNotificationManager.processDiffAndNotify` (`MarksNotificationManager.kt:481-495`), в которой **нет проверки давности `isOlderThanDays`** (шлёт пуш «Оценка изменена» на месячные оценки).
     - `isOlderThanDays` (`MarksNotificationManager.kt:129-138`) возвращает `false` при пустой/не-ISO дате, пропуская старые оценки, а `processDiffAndNotify` (`404-508`) не синхронизирован через `pollLock` и перезаписывает `seen` в гонке с `pollNotificationsSearch` (`242`, `508`).
   - **Статус:** Лимит `marksNotifySeenIds` увеличен до `3000` (и добавлена очистка в `logout()`), `isOlderThanDays` переведён в fail-closed (`true` при невалидной дате), `processDiffAndNotify` синхронизирован через `pollLock`, а в ветке `oldMark != null` добавлена отсечка по давности (14 дней для мета-флагов, 30 дней для изменений).

6. **[ИСПРАВЛЕНО] Вместо копирования фото заданий ЦДЗ сохраняется аватарка и интерфейс**
   - **Источник:** `Чат МЭШ expressive` (`#7647` `@GoogleSSI`, `#b`, `03.12.2026 17:18 МСК`, 3 скриншота `#7648–7650`).
   - **Контекст:** При нажатии кнопки «сохранить в галерею фото + буфер» сверху в тесте (`#7653`) сохранялись элементы интерфейса и аватарка вместо картинок заданий.
   - **Причина:** В `TestExecutionWebViewDialog.kt:2033-2085` (`dom` fallback в `buildCdzExtractionJs`) поиск идёт только по главному `document` (игнорируя `iframe`, где часто рендерится тест), из-за чего скрипт падает в глобальный `document.querySelectorAll('img')` (`2077-2083`) оболочки сайта. При этом не исключаются `header`/`nav`/`aside`/аватарки/иконки, стоят заниженные пороги размеров (`>= 32px` в селекторах на `2064` и `>= 64px` в fallback на `2081`), а в `registerImage` (`1521-1533`) и `prepareCdzImagesForClipboard` (`1013-1093`) нет фильтрации по URL/классам/формату (`.svg` в `mimeToExt:1104` сохраняется как `.png`).
   - **Статус:** В `TestExecutionWebViewDialog.kt` добавлена фильтрация URL (`avatar`, `favicon`, `logo`, `sprite`, `.svg`), обход `candidateWindows` (`iframe`), исключение элементов навигации/шапки/аватарок в `isUiChromeImage` и повышение порогов размеров до `64x48` / `100x80`.

7. **[ИСПРАВЛЕНО] Ошибки в виджете «Звонки и каникулы» и неочевидное открытие сценария урока**
   - **Источник:** `Чат МЭШ expressive` (`#7766` `@maksc1`, реплай `#7768` `@Ametist1337` `#b`, `04.12.2026 09:27 МСК`).
   - **Контекст:** В виджете «Звонки и каникулы» отображался срок до третьих каникул вместо вторых (январских), а в сценарии урока непонятно, как его открыть. Автор подтвердил проблемы с виджетами (`#7767`).
   - **Причина:**
     - **Виджет каникул:** `CountdownWidget` (`CountdownWidget.kt:45`) берёт `upcomingVacation` из `WidgetStateReader.computeUpcomingVacation` (`WidgetStateReader.kt:449-495`), который фильтрует строго `it.type.equals("vacation", ignoreCase = true)` (`465`), в отличие от `MeshRepository.calculateVacationPeriods` (`MeshRepository.kt:5818`), проверяющего также `title.contains("каникул")`. Январские каникулы приходят с `type = "holiday"` и отбрасываются, из-за чего виджет выбирает следующие (третьи) каникулы.
     - **Сценарий урока:** Типы сценариев (`LESSON_SCENARIO_MATERIAL_TYPES`, `MeshRepository.kt:8582-8596`) исключены из `testMaterials` (`MeshRepository.kt:97`) и попадают в `fileMaterials`, которые отображаются в секции `«ФАЙЛЫ ОТ УЧИТЕЛЯ»` (`TeacherAttachmentsSection.kt:57`) с иконкой скрепки и кнопкой «Скачать» (`188-205`, `openAfterDownload = false`). Чтобы открыть сценарий, нужно тапнуть по самой строке, и `openAttachment` (`MeshMainViewModel.kt:2609-2619`) открывает его внешним `Intent` вместо встроенного авторизованного WebView (`TestExecutionWebViewDialog`).
   - **Статус:** В `WidgetStateReader.kt` добавлена фильтрация по `title.contains("каникул")` и допуск `gap <= 2`; в `TeacherAttachmentsSection.kt` веб-сценарии и интерактивные материалы сразу открываются во встроенном WebView по кнопке «Открыть» и по клику на строку.

8. **[ИСПРАВЛЕНО] Нечитаемый текст на светлой теме в нескольких разделах**
   - **Источник:** `Чат МЭШ expressive` (`#7771` `@ari_linnk`, реплай `#7772` `@Ametist1337` `#b`, `04.12.2026 11:07 МСК`, скриншот).
   - **Контекст:** На тёмной теме текст читается нормально, на светлой — проблемы с контрастностью. Автор подтвердил и пообещал исправить (`#7772`).
   - **Причина:**
     - `Theme.kt:68` не передаёт вычисленный `darkTheme` через `CompositionLocal`: 9 файлов (`MarksScreen.kt`, `DashboardScreen.kt`, `ScheduleScreen.kt`, `PortfolioScreen.kt`, `ExamsScreen.kt`, `SoftSkillsScreen.kt`, `ExpressiveMarkPlaque.kt`, `LessonDetailBottomSheet.kt`, `M3ConnectedButtonGroup.kt`) вызывают `isSystemInDarkTheme()` напрямую — при тёмной системе и светлой теме приложения (`themeMode == "LIGHT"`) рисуются светлые/пастельные цвета текста на светлом фоне.
     - В `Theme.kt:131-138` при обоях (`hasWallpaper == true`) задаётся `surface = Color.Transparent` (`luminance() == 0f < 0.5f`), из-за чего проверки `surface.luminance() < 0.5f` в `MarkCalculatorScreen.kt:93, 833`, `WorkbookScreen.kt:670, 1461, 1751` и `SnowfallOverlay.kt:100` всегда считают тему тёмной.
     - Прямые хардкоды `Color.White` на светлых/жёлтых фонах в `MarkCalculatorScreen.kt:703`, `RatingScreen.kt:369, 680` и `PortfolioScreen.kt:998, 1065`.
   - **Статус:** В `Theme.kt` добавлен `LocalIsDarkTheme`, все 12 файлов переведены на `LocalIsDarkTheme.current`, исправлены `Color.White` на светлых/жёлтых плашках в `MarkCalculatorScreen.kt`, `RatingScreen.kt` и `PortfolioScreen.kt`.

9. **[ИСПРАВЛЕНО] На карточке урока пишется «колледж» вместо номера кабинета**
   - **Источник:** ЛС (`@mobzi4ek`, `1350647025`, `#325363`, `#b`, `04.12.2026 15:54 МСК`, скриншоты).
   - **Контекст:** При включении/просмотре кабинета в расписании у пользователя из колледжа вместо номера аудитории выводится слово «колледж».
   - **Причина:** В колледж-ветке `MeshRepository.kt:2506` при маппинге ответа `/api/profeducation/family/mobile/v1/schedule/short` (который по схеме `mesh_reverse/dnevnik_3.90.16_decompiled.js:2078371-2078471` не возвращает кабинет) захардкожено `room = "Колледж"`. Следующий за ним запрос `eventCalendarApi.getEvents` (`MeshRepository.kt:2547-2590`) получает `roomName`/`roomNumber` (`EventCalendarItemDTO`, `MeshModels.kt:428-429`), но копирует только `homework` и `materialsCount`, не обновляя `room`; `enrichSchoolScheduleFromWeb` для колледжа не вызывается. В результате `ScheduleScreen.kt:843-848, 986-991` и `DashboardScreen.kt:1419-1421, 1556-1558` выводят `• Колледж` (а `CollegeScheduleUtils.kt:158` возвращает его же как fallback).
   - **Статус:** Убран хардкод `"Колледж"` в `MeshRepository.kt` и fallback в `CollegeScheduleUtils.kt`; номер/название кабинета подтягивается из `eventCalendarApi.getEvents` (`roomNumber` / `roomName`).

---

## Предложения

1. **[ИСПРАВЛЕНО] Возможность прикреплять файлы к ДЗ (не к уроку)**
   - **Источник:** `Чат МЭШ expressive` (`#7784` `@ari_linnk`, реплай `#7785` `@Ametist1337` `#b`, `04.12.2026 12:24 МСК`, скриншот).
   - **Статус:** В `HomeworkDetailBottomSheet.kt` добавлена карточка «Мои файлы к ДЗ» с выбором любого документа (`OpenDocument`), загрузкой через `uploadHomeworkAttachment` и удалением через `deleteHomeworkAttachment`.

2. **[ИСПРАВЛЕНО] Показывать в главном меню средний балл за текущий триместр/четверть вместо среднего за год**
   - **Источник:** ЛС (`@Yaroslav_Welkov`, `5170472618`, `#325291–325295`, реплай `#325299` `@Ametist1337` `#b`, `04.12.2026 12:43 МСК`).
   - **Контекст:** Одобрено автором (`#325296–325297`).
   - **Статус:** В `SessionManager`, `MeshMainViewModel` (`activeGpa` + `dashboardGpaScope`), `SettingsScreen` и `DashboardScreen` добавлен выбор «Текущий период» / «За год» (по умолчанию «Текущий период» даже при `studyPeriodMode = "AUTO"`).

3. **[ИСПРАВЛЕНО] Показывать номер кабинета на карточке урока в расписании и на виджетах**
   - **Источник:** ЛС (`@mobzi4ek`, `1350647025`, `#325328`, `#b`, `04.12.2026 15:40 МСК`).
   - **Контекст:** Чтобы не открывать карточку каждого урока для просмотра кабинета; пользователь также попросил вывести кабинет на виджеты (`#325344`). Автор уточнил, что настройка будет в той же группе настроек расписания, что и замена (`#325341`).
   - **Статус:** Добавлена M3 Expressive шторка `ScheduleDisplaySettingsSheet` (`AppearanceCustomizationSheets.kt`) с тумблерами кабинетов в расписании и виджетах, замен и отмен, иконок колледжей, компактного вида, пустых дней и внеурочки; добавлена миникнопка на `ScheduleScreen` и кнопка в `SettingsScreen`, а также вывод кабинета в списке уроков `ScheduleWidget`.
