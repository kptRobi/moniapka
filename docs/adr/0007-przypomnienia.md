# ADR-0007: Niezawodne przypomnienia o lekach
**Status:** Proponowana (2026-12-14, z researchu podobnych rozwiązań)

## Kontekst
Przypomnienie o leku, które się nie odezwie, to najgorszy błąd aplikacji. Od Androida 14 dokładne alarmy są domyślnie zablokowane dla nowych instalacji ([Android Developers](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms)), tryb uśpienia (Doze) opóźnia zwykłe alarmy, a producenci (Xiaomi, Samsung, Oppo, Vivo) dodatkowo zabijają aplikacje w tle ([dontkillmyapp.com](https://dontkillmyapp.com/)). PR #5 ma już `AlarmScheduler` z `setExactAndAllowWhileIdle`, odbiornik po restarcie i zmianie strefy.

## Decyzja
1. **Leki planujemy przez `AlarmManager.setAlarmClock()`.** To najsilniejszy typ alarmu: działa w Doze, system pokazuje ikonę budzika. Zwykłe przypomnienia o planie (cele, obowiązki) mogą zostać na `setExactAndAllowWhileIdle` lub alarmach przybliżonych.
2. **Alarmy jednorazowe:** po każdym odpaleniu planujemy następną dawkę (już tak jest w PR #5). Alarmy powtarzalne nie są dokładne.
3. **Odtwarzanie alarmów** po: restarcie (także przed pierwszym odblokowaniem, tryb Direct Boot: `LOCKED_BOOT_COMPLETED` i odczyt danych potrzebnych do alarmu z magazynu dostępnego przed odblokowaniem), aktualizacji aplikacji (`MY_PACKAGE_REPLACED`), zmianie strefy (`TIMEZONE_CHANGED`) i ręcznej zmianie godziny (`TIME_SET`), zmianie zgody na dokładne alarmy.
4. **Zgoda na dokładne alarmy:** sprawdzamy `canScheduleExactAlarms()`, kierujemy do ustawień i sprawdzamy ponownie po powrocie. Bez zgody: alarm przybliżony i widoczne ostrzeżenie (jest w PR #5). Uprawnienie: `SCHEDULE_EXACT_ALARM`; `USE_EXACT_ALARM` dopiero, gdy rozstrzygniemy publikację w Google Play (tam tylko dla budzików i kalendarzy).
5. **Strażnik zgubionych alarmów:** okresowe zadanie WorkManager porównuje historię dawek z planem; pominięte przypomnienie pokazuje od razu i prosi o sprawdzenie ustawień.
6. **Ekran „żeby alarmy działały”** w onboardingu: wyłączenie optymalizacji baterii z uzasadnieniem i instrukcja dla marki telefonu według dontkillmyapp.com.
7. **Przypomnienie w trybie cichym** jako opcja dla leków (kanał powiadomień o wysokim priorytecie; pełnoekranowe tylko jeśli polityka na to pozwoli).
8. **Wzorzec do przeglądu:** [MedTimer](https://github.com/Futsch1/medTimer) (Android, licencja MIT): dojrzała aplikacja o lekach. Przeglądamy jej rozwiązania i zgłoszenia użytkowników (problemy konkretnych telefonów). Fragmenty kodu można przenieść z podaniem źródła i licencji.

## Konsekwencje
+ Przypomnienia działają po restarcie, w Doze i przy zmianach czasu; pominięcia są wykrywane, a nie ciche.
− Więcej odbiorników i testów (testy Robolectric dla każdego zdarzenia, ręczny test na 2 telefonach różnych marek, kryterium B9).
− `setAlarmClock` pokazuje ikonę budzika na pasku stanu, co niektórzy uznają za mylące; opisujemy to w aplikacji.

## Alternatywy
Stała usługa na pierwszym planie (pewna, ale drenuje baterię i wymaga uzasadnienia w Play); tylko WorkManager (minimum 15 minut, niedokładny); tylko `setExactAndAllowWhileIdle` (obecny stan, słabszy w Doze i bez strażnika).
