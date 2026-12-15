# ADR-0006: Prywatność przez anonimizację i minimum danych
**Status:** Proponowana (decyzja kierunkowa Roberta z 2026-12-14, szczegóły do potwierdzenia)

## Kontekst
Planer zna dane zdrowotne (leki, wizyty, lekarze) i życiowe (osoby, miejsca). Chcemy wejścia w języku naturalnym i ze zrzutów ekranu, przetwarzanego przez zewnętrzny model (Gemini na własnym kluczu, [ADR-0003](0003-algorytm-planowania.md)). Założenie: jak najwięcej anonimizacji, jak najmniej przechowywanych danych, najlepiej jeden lokalny plik, w którym dopiero tuż przed pokazaniem w interfejsie znaczniki wracają do prawdziwych treści.

## Decyzja
1. **Znaczniki zamiast nazw.** Do modelu nie trafia żadna wrażliwa nazwa: tylko znaczniki typu `LEK_1`, `WIZYTA_2`, `OSOBA_3`, `MIEJSCE_4` oraz dane strukturalne (dzień, godzina, czas trwania, kategoria). Odpowiedź modelu wraca ze znacznikami i jest rozwiązywana lokalnie.
2. **Mapa znacznik → treść** leży tylko lokalnie, w zaszyfrowanym magazynie. Jedno miejsce w kodzie (`Redactor`) zamienia treść na znaczniki przed wysyłką, a drugie (`reveal`) znaczniki na treść tuż przed wyświetleniem. Reszta aplikacji (silnik, solver, walidator) pracuje na znacznikach i nie zna prawdziwych nazw.
3. **Odpowiedź modelu jest walidowana:** dopuszczamy tylko znaczniki, które istnieją w mapie, i tylko strukturalne reguły (nie dowolny tekst). Nieznany znacznik oznacza odrzucenie propozycji.
4. **Magazyn: jedna baza Room zaszyfrowana SQLCipher** (`planer.db`), klucz losowy, owinięty kluczem z Android Keystore. To spełnia „jeden plik” i zachowuje Room z [PR #5]. Odrzucone: (a) szyfrowanie samych pól przez Keystore, bo struktura i godziny zostają jawne, a nowych bibliotek też nie oszczędzamy dużo; (b) własny jeden zaszyfrowany plik JSON w pamięci, bo traci zapytania i testy Room. Koszt SQLCipher: około kilku MB w APK i testy szyfrowania na prawdziwym urządzeniu lub emulatorze (testy JVM używają bazy bez szyfrowania). Wyłączony backup (`allowBackup=false`, już jest) i wykluczenie bazy z transferu danych.
5. *(Uzupełnione przez [ADR-0011](0011-zrzuty-ekranu.md).)* **Zrzuty ekranu nie są zapisywane.** Obraz żyje tylko w pamięci. Najpierw lokalny OCR na urządzeniu, potem podmiana znanych nazw na znaczniki, podgląd zanonimizowanego tekstu dla użytkownika i dopiero za zgodą wysyłka. Domyślnie do modelu idzie wyłącznie tekst, nie obraz. Wysłanie samego obrazu to osobna, jawna zgoda.
6. **Brak logów z treścią** zapytań i odpowiedzi; brak analityki; klucz API tylko w Keystore.
7. *(Zmienione przez [ADR-0010](0010-leki-i-chmura.md).)* **Godziny i nazwy leków nigdy nie pochodzą z modelu** (przegląd prawny); model może tylko proponować układ w czasie.

## Czego to NIE obejmuje (uczciwie)
- **Zrzuty ekranu nie dają się w pełni zanonimizować.** OCR zna tylko nazwy, które mamy w mapie. Nowe nazwisko, nazwa lekarza czy przychodni, której jeszcze nie ma w mapie, przejdzie niezmienione, jeśli użytkownik jej nie zaznaczy w podglądzie. Dlatego podgląd i ręczne zaczernienie są obowiązkowe przed wysyłką, a mimo to zostaje ryzyko pominięcia.
- **Kontekst też zdradza.** Kategoria („leki”), godziny i rytm tygodnia mogą coś mówić o użytkowniku mimo znaczników. Opcja ogólnej kategorii dla modelu zmniejsza to, ale nie usuwa.
- Dostawca modelu widzi zanonimizowany tekst i adres IP użytkownika. Warunki klucza (darmowy vs płatny) opisuje przegląd prawny.
- Telefon z rootem lub odblokowany i oddany komuś nadal ujawnia dane po stronie UI; szyfrowanie chroni dane w spoczynku, nie przed użytkownikiem urządzenia.
- Anonimizacja to ograniczenie ryzyka, nie gwarancja zgodności z RODO.

## Konsekwencje
+ Wrażliwe nazwy nie opuszczają telefonu; model dostaje tylko to, co potrzebne do układu. − Dodatkowa warstwa (mapowanie, walidacja, podgląd) i zależność SQLCipher; funkcje „zrozum screena” będą wolniejsze i mniej wygodne przez krok zatwierdzania.

## Alternatywy
Wszystko w chmurze (wygodne, ale wbrew założeniu); lokalny model tylko (Gemini Nano, ograniczona jakość, zostaje jako druga ścieżka z ADR-0003); brak anonimizacji, tylko zgoda użytkownika (najprostsze, najsłabsze).
