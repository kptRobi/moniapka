# Lista działań przed publikacją

Stan na 2026-12-13. Priorytet: **P1** = blokuje publikację, **P2** = przed pierwszym wydaniem zalecane, **P3** = później. „Kto”: R = Robert, C = Claude (kod/dokumenty), L = prawnik. Podstawy i linki w pozostałych plikach folderu `legal/`. Nie jest to porada prawna.

## A. Decyzje do podjęcia (czekają na Roberta)
| # | Decyzja | Rekomendacja |
|---|---|---|
| A1 | Dla kogo jest aplikacja: tylko dla nas (scenariusz 1) czy publicznie (2)? | Zacząć od 1, publiczne wydanie dopiero po M3 i teście 14 dni |
| A2 | Co z darmowym kluczem Gemini w UE? | Decyzja Roberta (2026-12-14): domyślna ścieżka darmowa, bez zachęcania do płatnego rozliczenia i bez straszenia kosztami; płatny model tylko jako wzmianka dla zaawansowanych. Dla użytku własnego i znajomych nie blokuje. Przed publiczną publikacją wyjaśnić z prawnikiem/Google, czy regulamin Gemini w EOG (usługi płatne dla klientów API) pozwala na darmowy klucz **[DO KONSULTACJI]** |
| A3 | ~~Kalendarz Google~~ **poza zakresem** (decyzja Roberta, 2026-12-14); wejście: tekst/głos, zrzuty ekranu, ręczna edycja | Zob. sekcja G |
| A4 | Czy będzie konto deweloperskie osobiste czy firmowe? | Osobiste wystarczy, ale wymusza test 12 testerów × 14 dni |

## B. Dokumenty do przygotowania
| # | Działanie | P | Kto |
|---|---|---|---|
| B1 | Polityka prywatności (PL, po angielsku też), pod publicznym adresem URL (np. GitHub Pages), zgodna z faktycznym działaniem | P1 | C napisze, L zweryfikuje |
| B2 | Ekran zgody na warstwę LLM z listą wysyłanych danych, osobne zgody na wysyłanie obrazów i na mikrofon (wyraźna zgoda, art. 9 ust. 2 lit. a) | P1 | C |
| B3 | Zastrzeżenie w aplikacji: „Planer nie jest wyrobem medycznym, nie zastępuje porady lekarza ani farmaceuty; godziny leków wpisuje użytkownik” | P1 | C |
| B4 | Regulamin / informacja dla użytkownika (wiek 18+, własny klucz, odpowiedzialność) | P2 | C + L |
| B5 | Wybór licencji repozytorium i spis licencji bibliotek (ekran „Licencje”) | P2 | R + C |

## C. Zmiany w projekcie technicznym
| # | Działanie | P | Kto |
|---|---|---|---|
| C1 | **Godziny leków i suplementów nigdy nie powstają z LLM**; LLM dostaje tylko wolne sloty i cele zanonimizowane | P1 | C |
| C2 | Test automatyczny: ładunek wysyłany do LLM nie zawiera nazw własnych, tytułów wydarzeń, uczestników | P1 | C |
| C3 | Zrzuty ekranu: podgląd, przycięcie/zamazanie, ostrzeżenie przed każdą wysyłką, brak zapisu po przetworzeniu, usunięcie EXIF | P1 | C |
| C4 | Klucz API w Android Keystore, wyłączone `allowBackup` dla danych wrażliwych, brak logowania treści zapytań | P1 | C |
| C5 | Plan jako propozycja wymagająca zatwierdzenia; model nie zapisuje nic sam; treść ze zrzutu traktowana jako dane (ochrona przed prompt injection) | P1 | C |
| C6 | Eksport i usunięcie wszystkich danych w ustawieniach (prawa użytkownika, wymóg Data safety o usuwaniu) | P2 | C |
| C7 | Oznaczenie w UI „Plan zaproponowany przez AI” z możliwością ręcznej zmiany | P2 | C |
| C8 | Brak analityki i reklam; jeśli kiedyś Crashlytics, przegląd Data safety | P2 | C |

## D. Google Play (publikacja publiczna)
| # | Działanie | P | Kto |
|---|---|---|---|
| D1 | Konto deweloperskie, weryfikacja tożsamości (sprawdzić aktualne wymagania w Play Console) | P1 | R |
| D2 | Test zamknięty: min. 12 testerów, nieprzerwanie 14 dni, potem wniosek o dostęp produkcyjny | P1 | R |
| D3 | Formularz Data safety zgodny z polityką prywatności | P1 | C + R |
| D4 | Deklaracja aplikacji zdrowotnych (Health apps declaration) | P1 | R |
| D5 | Deklaracja dokładnych alarmów; domyślnie `SCHEDULE_EXACT_ALARM` z ekranem prośby, `USE_EXACT_ALARM` tylko jeśli deklaracja przejdzie | P1 | C + R |
| D6 | Docelowa grupa wiekowa 18+; kwestionariusz oceny treści | P1 | R |
| D7 | Uprawnienia: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO` (tylko dla głosu), każde z uzasadnieniem w UI | P2 | C |
| D8 | Sprawdzić aktualny wymagany poziom docelowego API (target SDK) przed wydaniem | P2 | C |
| D9 | Treści AI: ocenić zakres polityki AI-Generated Content, dodać zgłaszanie problematycznych odpowiedzi, jeśli pojawi się pole tekstowe dla promptów | P3 | C |

## E. Google (API)
| # | Działanie | P | Kto |
|---|---|---|---|
| E3 | Nazwa i ikona bez „Google”, „Gemini” | P2 | C |
| E4 | Przegląd regulaminów raz na kwartał (Gemini, ML Kit, Play) i przed każdym wydaniem | stałe | C |

## G. Wejście: zrzuty ekranu, głos ([szczegóły](input-screenshots-voice.md))
| # | Działanie | P | Kto |
|---|---|---|---|
| G1 | Osobna, wyraźna zgoda na wysyłanie obrazów do Google, wycofywalna; ostrzeżenie o danych zdrowotnych i osób trzecich | P1 | C |
| G2 | OCR i ukrywanie znanych nazw na telefonie przed wysyłką tekstu; komunikat bez obietnicy „pełnej anonimowości” | P2 | C |
| G3 | Mikrofon: prośba o `RECORD_AUDIO` z wyjaśnieniem, rozpoznawanie na urządzeniu jeśli dostępne, brak nagrań i nasłuchu w tle, tekst do poprawy przed planowaniem | P1 | C |
| G4 | Sprawdzić w dokumentacji, czy użyte STT wysyła dźwięk poza telefon, i opisać to w zgodzie, polityce i Data safety | P1 | C |
| G5 | Przycisk „Zgłoś problem z propozycją”, filtr odpowiedzi poza tematem (polityka AI Play) | P2 | C |
| G6 | Sprawdzić, czy Gemini Nano obsługuje wejście obrazowe (do ścieżki lokalnej) | P3 | C |

## F. Konsultacja z prawnikiem **[DO KONSULTACJI]**
1. Czy w BYOK twórca aplikacji jest administratorem danych, a Google podmiotem odrębnym, czy mamy wspólną odpowiedzialność? Czy nasz wpływ na to, co jest wysyłane, zmienia ocenę?
2. Zgodność BYOK z regulaminem Gemini API w UE (wymóg usług płatnych, „użytek zawodowy, nie konsumencki”, zakaz porad medycznych).
3. Czy deklaracja „nie jesteśmy wyrobem medycznym” wytrzyma przy funkcji „przypomnienia o lekach”.
4. Treść polityki prywatności i zgód.
5. Wysyłanie zrzutów ekranu z danymi osób trzecich i danymi zdrowotnymi do Gemini: czy wystarczy zgoda i ostrzeżenie, czy potrzebne dodatkowe środki; zgodność z regulaminem przy darmowym kluczu.
6. Czy konieczna DPIA, jeśli kiedyś pojawi się synchronizacja przez nasz serwer (dziś: nie ma serwera).
