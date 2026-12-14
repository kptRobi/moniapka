# Rejestr ryzyk

Ocena: **P** = prawdopodobieństwo (1 rzadko … 5 prawie pewne), **W** = wpływ (1 drobny … 5 krytyczny), **Wynik = P × W** (1–25). Poziomy: 1–6 niski, 7–12 średni, 13–25 wysoki.

| ID | Ryzyko | P | W | Wynik | Mitygacja | Właściciel |
|---|---|---|---|---|---|---|
| R1 | Przypomnienia o lekach w wersji web nie są niezawodne (przeglądarka usypia stronę) | 4 | 5 | **20** | Decyzja o wersji natywnej podjęta (ADR-0001), alarmy w M4; do tego czasu jasna informacja w aplikacji, że to nie jest budzik | Robert / Claude |
| R15 | Dane z warstwy LLM (BYOK) wyciekają lub trafiają do trenowania modeli (free tier) | 3 | 4 | 12 | Anonimizacja slotów i celów (test C2), zgoda jawna, domyślnie wyłączone, domyślnie darmowy klucz (bez zachęty do płatnego); w UE regulamin Gemini wymaga usług płatnych dla klientów API ([legal/data-sources-and-apis.md](legal/data-sources-and-apis.md)) | Wątek prawny |
| R16 | Onboarding klucza API (założenie, wklejenie, zgoda) jest zbyt trudny i użytkownik rezygnuje lub zostaje na słabszej ścieżce | 4 | 3 | 12 | Krótka instrukcja ([user-guide-llm.md](user-guide-llm.md)), przycisk „Wklej”, test na realnym użytkowniku w M3, działanie bez klucza | Claude |
| R17 | Gemini Nano niedostępny na większości telefonów, a limity darmowego poziomu Gemini zmienią się | 4 | 3 | 12 | Ścieżka 3 zawsze działa; sprawdzanie dostępności w czasie działania; monitorowanie zasad Google | Claude |
| R2 | Kod prototypu nie był uruchomiony ani przetestowany | 4 | 4 | **16** | B1 i B3: uruchomienie, wydzielenie silnika, testy jednostkowe | Claude |
| R3 | Zależność od platformy artefaktów (magazyn, konektory, zmiany zasad) | 3 | 4 | 12 | Eksport/kopia zapasowa (B11), przejście na Room | Claude |
| R4 | Format odpowiedzi konektora Kalendarza zgadnięty, import może nie działać | 4 | 3 | 12 | Zweryfikować na prawdziwym kalendarzu; tryb ręczny i import .ics jako plan B | Claude |
| R5 | Plan zbyt gęsty lub niepasujący do życia, użytkownik się zniechęca | 3 | 4 | 12 | Limit obłożenia dnia, bufory, jawna lista niezmieszczonych rzeczy, przegląd po pierwszym tygodniu | Claude |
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
| R19 | Zakres Kalendarza Google jest wrażliwy: publiczna wersja wymaga weryfikacji OAuth (strona, polityka, film demo, ok. 10 dni i więcej), a w trybie testowym obowiązuje limit użytkowników | 4 | 3 | 12 | Start z systemowym dostawcą kalendarza (bez OAuth), najwęższy zakres, przygotowanie materiałów do weryfikacji | Claude |
| R20 | Odrzucenie deklaracji dokładnych alarmów (`USE_EXACT_ALARM`) lub brak zgody użytkownika na `SCHEDULE_EXACT_ALARM` | 3 | 4 | 12 | `SCHEDULE_EXACT_ALARM` z ekranem wyjaśniającym, awaryjnie alarmy niedokładne z ostrzeżeniem, test na realnym telefonie | Claude |
| R21 | Wymóg 12 testerów przez 14 dni opóźnia pierwszą publikację (konto osobiste) | 4 | 2 | 8 | Zaplanować w M5, zebrać testerów wcześniej | Robert |
| R22 | Błędna ocena roli RODO (administrator vs użytkownik) lub niezgodność polityki prywatności z działaniem aplikacji | 2 | 4 | 8 | Konsultacja prawna, test C2, brak serwera i analityki, polityka zgodna z Data safety | Wątek prawny |
| R23 | Zmiany regulaminów Google (Gemini, Calendar, Play) po wydaniu | 3 | 3 | 9 | Przegląd kwartalny (E4), działanie bez ścieżki LLM | Claude |
| R24 | Dane osób trzecich w wydarzeniach kalendarza (uczestnicy, opisy) | 3 | 3 | 9 | Czytamy tylko czas i zajętość (C3), neutralne tytuły (C5) | Claude |

## Zasady
- Ryzyka o wyniku ≥ 13 sprawdzamy na początku każdego kamienia milowego.
- Wątek prawny zaktualizował R9, R10, R13, R15 i dopisał R18–R24 (przegląd z 2026-12-13, [legal/](legal/README.md)). Kolejny przegląd: przed M5 lub po zmianie regulaminów.
