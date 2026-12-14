# Polityki Google Play

Stan na 2026-12-13. Nie jest to porada prawna. Strony pomocy Google zmieniają się często, więc przed wydaniem otwórz je ponownie.

## 1. Data safety (sekcja bezpieczeństwa danych)
Źródło: [Data safety section](https://support.google.com/googleplay/android-developer/answer/10787469).
- Wymagana dla każdej opublikowanej aplikacji, razem z **linkiem do polityki prywatności**.
- „Zbieranie” = wysłanie danych poza urządzenie (także przez biblioteki). Dane przetwarzane tylko na telefonie zwykle nie wymagają deklaracji.
- Typy danych na liście: **Informacje o zdrowiu** oraz **Wydarzenia w kalendarzu**.
- Trzeba zadeklarować: czy dane są szyfrowane w tranzycie, czy użytkownik może zażądać usunięcia.

**Nasza propozycja deklaracji (do zweryfikowania po zbudowaniu aplikacji):**
| Dane | Opuszczają telefon? | Deklaracja |
|---|---|---|
| Leki, suplementy, wizyty | Nie (tylko lokalnie) | Brak zbierania |
| Zanonimizowane sloty i cele do Gemini (po zgodzie, na życzenie użytkownika, kluczem użytkownika) | Tak, do Google | Ostrożnie: zadeklarować jako udostępnianie z opisem celu „funkcje aplikacji”, opcjonalne. Ostateczny wybór po konsultacji, bo jest to inicjowane przez użytkownika |
| Zrzuty ekranu i głos wysyłane do Gemini / usługi STT (po zgodzie) | Tak, do Google | Zadeklarować odpowiednie typy danych (np. zdjęcia, nagrania głosu) i cel „funkcje aplikacji”; szczegóły: [input-screenshots-voice.md](input-screenshots-voice.md) |
Jeśli Planer wysyła cokolwiek zawierającego dane zdrowotne, deklaracja musi być zgodna z polityką prywatności: niezgodność to częsty powód odrzucenia.

## 2. Aplikacje zdrowotne
Źródło: [Health apps policy](https://support.google.com/googleplay/android-developer/answer/13996367) i [przegląd zasad](https://support.google.com/googleplay/android-developer/answer/13996823).
- Aplikacje „health and fitness” (śledzenie danych zdrowotnych, odżywianie, sen, samopoczucie) muszą wypełnić **Health apps declaration** w Play Console (Treść aplikacji).
- Uprawnienia z listy wrażliwych (m.in. **mikrofon**) wymagają widocznego ujawnienia i wyraźnej zgody użytkownika.
- Twierdzenia zdrowotne: opisać cel, przeznaczenie, ryzyka i zastrzeżenia („skonsultuj się z lekarzem”).
- **Rekomendacja:** w opisie sklepu unikać słów „leczenie”, „terapia”, „dawkowanie”; pozycjonować jako **planer i przypomnienia** wpisane przez użytkownika. Nie zgłaszać jako aplikacji medycznej (symptom checker itp.), bo nią nie jest.

## 3. Dokładne alarmy (leki!)
Źródła: [Android: schedule exact alarms](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms), [polityka Play – Exact Alarm Permission](https://support.google.com/googleplay/android-developer/answer/16558241).
- `USE_EXACT_ALARM` (od Androida 13) to uprawnienie **ograniczone**: wolno je deklarować tylko, gdy główna funkcja aplikacji wymaga precyzyjnego czasu; przykłady Google: aplikacje budzików/timerów i kalendarze z powiadomieniami o wydarzeniach. Aplikacje niespełniające kryteriów mogą zostać odrzucone.
- `SCHEDULE_EXACT_ALARM` daje te same możliwości, ale **użytkownik musi je przyznać** w ustawieniach. Od Androida 14 nowe aplikacje nie mają go domyślnie.
- Wymagana jest **deklaracja w Play Console**.
- **Rekomendacja (ADR-0001, M4):** użyć `SCHEDULE_EXACT_ALARM` z ekranem wyjaśniającym i skrótem do ustawień, sprawdzać `canScheduleExactAlarms()`, a przy braku zgody używać niedokładnych alarmów z jasnym ostrzeżeniem w aplikacji. O `USE_EXACT_ALARM` można się starać, jeśli uznamy, że przypomnienia są główną funkcją (zbliżone do kalendarza/alarmu), ale to ryzyko odrzucenia, więc nie jest wymagane na start. Dodatkowo: odbiornik po restarcie (`RECEIVE_BOOT_COMPLETED`), uprawnienie powiadomień `POST_NOTIFICATIONS` (Android 13+), instrukcja o oszczędzaniu baterii.

## 4. Treści generowane przez AI
Źródło: [AI-Generated Content policy](https://support.google.com/googleplay/android-developer/answer/14094294).
- Polityka dotyczy m.in. chatbotów jako głównej funkcji oraz aplikacji generujących obrazy, głos, wideo. Zakazane: deepfake, treści zachęcające do samookaleczeń, szkodliwe itd.
- Aplikacje, które używają AI do ulepszenia istniejącej funkcji (np. sugestie), **nie są obecnie objęte** tą polityką.
- Planer układa plan z liczb i celów, a nie prowadzi rozmowy, więc **prawdopodobnie poza zakresem**. Jeśli dodamy pole „napisz do AI”, wtedy obowiązuje m.in. możliwość zgłaszania szkodliwych odpowiedzi.
- Zasady Play dotyczące treści szkodliwych i tak obowiązują wszystkie aplikacje.

## 5. Konto deweloperskie i test
Źródło: [Wymagania testów dla nowych kont osobistych](https://support.google.com/googleplay/android-developer/answer/14151465).
- Nowe konto osobiste: **min. 12 testerów w teście zamkniętym, nieprzerwanie 14 dni**, potem wniosek o dostęp produkcyjny (przegląd zwykle do 7 dni).
- To wydłuża pierwszą publikację o minimum 2–3 tygodnie. Uwzględnić w roadmapie przed M5.
- Weryfikacja tożsamości/urządzenia nowych kont i opłata rejestracyjna: sprawdzić aktualne zasady w Play Console (nie zweryfikowane w tym przeglądzie).

## 6. Inne punkty
- Polityka prywatności musi być pod stałym adresem URL; można ją hostować jako stronę z repozytorium.
- Grupa docelowa 18+ (spójnie z Gemini).
- Aplikacja bez kont użytkowników: wymóg usuwania konta nie dotyczy, ale i tak zapewniamy usuwanie danych.
- Przed wydaniem sprawdzić aktualny wymagany **target API level**.
