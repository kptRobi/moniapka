# Rejestr ryzyk

Ocena: **P** = prawdopodobieństwo (1 rzadko … 5 prawie pewne), **W** = wpływ (1 drobny … 5 krytyczny), **Wynik = P × W** (1–25). Poziomy: 1–6 niski, 7–12 średni, 13–25 wysoki.

| ID | Ryzyko | P | W | Wynik | Mitygacja | Właściciel |
|---|---|---|---|---|---|---|
| R1 | Przypomnienia o lekach w wersji web nie są niezawodne (przeglądarka usypia stronę) | 4 | 5 | **20** | Decyzja o wersji natywnej podjęta (ADR-0001), alarmy w M4; do tego czasu jasna informacja w aplikacji, że to nie jest budzik | Robert / Claude |
| R2 | Kod prototypu nie był uruchomiony ani przetestowany | 4 | 4 | **16** | B1 i B3: uruchomienie, wydzielenie silnika, testy jednostkowe | Claude |
| R3 | Zależność od platformy artefaktów (magazyn, konektory, zmiany zasad) | 3 | 4 | 12 | Eksport/kopia zapasowa (B11), przejście na Room | Claude |
| R4 | ~~Format odpowiedzi konektora Kalendarza zgadnięty~~ (zamknięte: kalendarz poza zakresem od 2026-12-14) | 1 | 1 | 1 | Nie dotyczy | Claude |
| R5 | Plan zbyt gęsty lub niepasujący do życia, użytkownik się zniechęca | 3 | 4 | 12 | Reguły preferencji (F18), limit obłożenia dnia, bufory, jawna lista niezmieszczonych rzeczy, „to mi nie pasuje” → reguła (F20) | Claude |
| R15 | Dane z warstwy LLM (BYOK) wyciekają lub trafiają do trenowania modeli (free tier) | 2 | 4 | 8 | LLM dostaje tylko tekst życzenia ze znacznikami, bez slotów, godzin wizyt i nazw leków (ADR-0003, ADR-0006); zgoda jawna, domyślnie wyłączone; w UE regulamin Gemini wymaga usług płatnych dla klientów API ([legal/data-sources-and-apis.md](legal/data-sources-and-apis.md)) | Wątek prawny |
| R16 | Klucz API zbyt trudny: założenie, wklejenie, zgoda, a w UE prawdopodobnie też podpięcie rozliczeń (karty) w Google Cloud | 5 | 2 | 10 | Klucz tylko jako „tryb zaawansowany”; domyślnie formularz reguł i Gemini Nano, więc aplikacja działa w pełni bez klucza; test darmowego klucza z Polski | Claude |
| R17 | Gemini Nano niedostępny na większości telefonów, a limity darmowego poziomu Gemini zmienią się | 4 | 2 | 8 | Formularz reguł zawsze działa; LLM potrzebny tylko przy zmianie życzeń, nie przy planowaniu; sprawdzanie dostępności w czasie działania | Claude |
| R6 | Porzucenie aplikacji po kilku tygodniach | 3 | 4 | 12 | Krótkie sesje, widok „Dziś”, lekkie nagrody; M1 jako test na realnym tygodniu | Robert |
| R7 | Utrata danych (brak kopii, czyszczenie przeglądarki) | 3 | 4 | 12 | Kopia w koncie, eksport do pliku, testy migracji | Claude |
| R8 | Rozrost zakresu (zbyt wiele funkcji naraz) | 4 | 3 | 12 | MoSCoW, przegląd roadmapy na końcu każdego M | Robert |
| R9 | Dane o lekach i wizytach to dane o zdrowiu (RODO, wyciek) | 2 | 5 | 10 | Dane tylko lokalnie, bez analityki, zgoda wyraźna (art. 9), eksport i usunięcie danych; przegląd wykonany: [legal/gdpr.md](legal/gdpr.md). Zostaje 10, wzrośnie przy własnym serwerze | Wątek prawny |
| R10 | Wymagania Google Play dla danych zdrowotnych i Data safety | 3 | 3 | 9 | Lista działań D1–D9 w [legal/action-list.md](legal/action-list.md), polityka prywatności pod URL, deklaracje przed M5 | Wątek prawny |
| R11 | Błędy stref czasowych i zmiany czasu (letni/zimowy) | 3 | 3 | 9 | Testy silnika na dniach zmiany czasu | Claude |
| R12 | Czas jednej osoby nie wystarcza na wersję natywną | 3 | 3 | 9 | Mały MVP (M3), reszta po zwalidowaniu | Robert |
| R13 | Aplikacja odebrana jako porada medyczna lub wyrób medyczny | 2 | 4 | 8 | Wyłącznie przypomnienia wpisane przez użytkownika, brak zaleceń dawkowania, **godziny leków nigdy z LLM** (C1), zastrzeżenie w aplikacji; regulamin Gemini zakazuje porad medycznych ([legal/copyright-and-regulation.md](legal/copyright-and-regulation.md)) | Wątek prawny |
| R14 | Emulator w CI wolny lub niestabilny | 3 | 2 | 6 | Testy UI tylko na krytycznych ścieżkach, ponawianie, cache AVD | Claude |
| R18 | Model BYOK z darmowym kluczem Gemini może kolidować z regulaminem (UE: tylko usługi płatne dla klientów API; „użytek zawodowy”; 18+; zakaz porad medycznych) | 3 | 4 | 12 | Konsultacja prawna, przed publikacją publiczną wyjaśnić darmowy klucz (domyślna ścieżka), potwierdzenie wieku, LLM bez danych zdrowotnych; ścieżki 2 i 3 działają bez klucza | Wątek prawny |
| R19 | Zrzuty ekranu zawierają dane zdrowotne i dane osób trzecich, których nie da się w pełni zanonimizować, a trafiają do Gemini (zwłaszcza przy darmowym kluczu) | 4 | 4 | 16 | Osobna zgoda na obrazy, podgląd z zamazaniem, ostrzeżenie przed każdą wysyłką, OCR i ukrywanie nazw lokalnie, brak zapisu zrzutów ([legal/input-screenshots-voice.md](legal/input-screenshots-voice.md)) | Wątek prawny |
| R20 | Odrzucenie deklaracji dokładnych alarmów (`USE_EXACT_ALARM`) lub brak zgody użytkownika na `SCHEDULE_EXACT_ALARM` | 3 | 4 | 12 | `SCHEDULE_EXACT_ALARM` z ekranem wyjaśniającym, awaryjnie alarmy niedokładne z ostrzeżeniem, test na realnym telefonie | Claude |
| R21 | Wymóg 12 testerów przez 14 dni opóźnia pierwszą publikację (konto osobiste) | 4 | 2 | 8 | Zaplanować w M5, zebrać testerów wcześniej | Robert |
| R22 | Błędna ocena roli RODO (administrator vs użytkownik) lub niezgodność polityki prywatności z działaniem aplikacji | 2 | 4 | 8 | Konsultacja prawna, test C2, brak serwera i analityki, polityka zgodna z Data safety | Wątek prawny |
| R23 | Zmiany regulaminów Google (Gemini, ML Kit, Play) po wydaniu | 3 | 3 | 9 | Przegląd kwartalny (E4), działanie bez ścieżki LLM | Claude |
| R24 | Mikrofon i STT: dźwięk może trafiać do usługi chmurowej bez wiedzy użytkownika; niespójność z Data safety | 3 | 3 | 9 | Preferować STT na urządzeniu, uczciwa informacja i zgoda, brak nagrań, weryfikacja mechanizmu (G3, G4) | Claude |
| R25 | Plan przestawia się przy każdej zmianie i użytkownik przestaje mu ufać (doświadczenie z aplikacji Motion) | 3 | 4 | 12 | Zamrożony dzień, kara za przesunięcia, każda zmiana planu do zatwierdzenia (F19) | Claude |
| R26 | Rynek narzędzi AI zmienia się szybko: nasz moduł staje się zbędny albo dostawca zmienia zasady | 4 | 2 | 8 | Porty i wymienne adaptery (ADR-0008), przegląd rynku na początku każdego kamienia milowego | Robert / Claude |
| R27 | Producenci telefonów (Xiaomi, Samsung) zabijają aplikację w tle i alarm o leku nie dzwoni | 4 | 5 | **20** | `setAlarmClock`, odtwarzanie alarmów, strażnik pominiętych dawek, ekran ustawień baterii (ADR-0007) | Claude |

## Zasady
- Ryzyka o wyniku ≥ 13 sprawdzamy na początku każdego kamienia milowego.
- Wątek prawny zaktualizował R9, R10, R13, R15 i dopisał R18–R24 (przegląd z 2026-12-13, [legal/](legal/README.md)). Kolejny przegląd: przed M5 lub po zmianie regulaminów.
