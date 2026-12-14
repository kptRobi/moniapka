# Rejestr ryzyk

Ocena: **P** = prawdopodobieństwo (1 rzadko … 5 prawie pewne), **W** = wpływ (1 drobny … 5 krytyczny), **Wynik = P × W** (1–25). Poziomy: 1–6 niski, 7–12 średni, 13–25 wysoki.

| ID | Ryzyko | P | W | Wynik | Mitygacja | Właściciel |
|---|---|---|---|---|---|---|
| R1 | Przypomnienia o lekach w wersji web nie są niezawodne (przeglądarka usypia stronę) | 4 | 5 | **20** | Decyzja o wersji natywnej podjęta (ADR-0001), alarmy w M4; do tego czasu jasna informacja w aplikacji, że to nie jest budzik | Robert / Claude |
| R15 | Dane z warstwy LLM (BYOK) wyciekają lub trafiają do trenowania modeli (free tier) | 2 | 4 | 8 | LLM dostaje tylko tekst życzenia ze znacznikami, bez slotów, godzin wizyt i nazw leków (ADR-0003, ADR-0006); zgoda jawna, domyślnie wyłączone | Wątek prawny |
| R16 | Klucz API zbyt trudny: założenie, wklejenie, zgoda, a w UE prawdopodobnie też podpięcie rozliczeń (karty) w Google Cloud | 5 | 2 | 10 | Klucz tylko jako „tryb zaawansowany”; domyślnie formularz reguł i Gemini Nano, więc aplikacja działa w pełni bez klucza; test darmowego klucza z Polski | Claude |
| R17 | Gemini Nano niedostępny na większości telefonów, a limity darmowego poziomu Gemini zmienią się | 4 | 2 | 8 | Formularz reguł zawsze działa; LLM potrzebny tylko przy zmianie życzeń, nie przy planowaniu; sprawdzanie dostępności w czasie działania | Claude |
| R2 | Kod prototypu nie był uruchomiony ani przetestowany | 4 | 4 | **16** | B1 i B3: uruchomienie, wydzielenie silnika, testy jednostkowe | Claude |
| R3 | Zależność od platformy artefaktów (magazyn, konektory, zmiany zasad) | 3 | 4 | 12 | Eksport/kopia zapasowa (B11), przejście na Room | Claude |
| R4 | Format odpowiedzi konektora Kalendarza zgadnięty, import może nie działać | 4 | 3 | 12 | Zweryfikować na prawdziwym kalendarzu; tryb ręczny i import .ics jako plan B | Claude |
| R5 | Plan zbyt gęsty lub niepasujący do życia, użytkownik się zniechęca | 3 | 4 | 12 | Reguły preferencji (F18), limit obłożenia dnia, bufory, jawna lista niezmieszczonych rzeczy, „to mi nie pasuje” → reguła (F20) | Claude |
| R6 | Porzucenie aplikacji po kilku tygodniach | 3 | 4 | 12 | Krótkie sesje, widok „Dziś”, lekkie nagrody; M1 jako test na realnym tygodniu | Robert |
| R7 | Utrata danych (brak kopii, czyszczenie przeglądarki) | 3 | 4 | 12 | Kopia w koncie, eksport do pliku, testy migracji | Claude |
| R8 | Rozrost zakresu (zbyt wiele funkcji naraz) | 4 | 3 | 12 | MoSCoW, przegląd roadmapy na końcu każdego M | Robert |
| R9 | Dane o lekach i wizytach to dane o zdrowiu (RODO, wyciek) | 2 | 5 | 10 | Dane tylko lokalnie, bez analityki, przegląd prawny w `docs/legal/` | Wątek prawny |
| R10 | Wymagania Google Play dla danych zdrowotnych i Data safety | 3 | 3 | 9 | Przegląd prawny przed M5 | Wątek prawny |
| R11 | Błędy stref czasowych i zmiany czasu (letni/zimowy) | 3 | 3 | 9 | Testy silnika na dniach zmiany czasu | Claude |
| R12 | Czas jednej osoby nie wystarcza na wersję natywną | 3 | 3 | 9 | Mały MVP (M3), reszta po zwalidowaniu | Robert |
| R13 | Aplikacja odebrana jako porada medyczna lub wyrób medyczny | 2 | 4 | 8 | Wyłącznie przypomnienia wpisane przez użytkownika, brak zaleceń dawkowania, zastrzeżenie w aplikacji | Wątek prawny |
| R14 | Emulator w CI wolny lub niestabilny | 3 | 2 | 6 | Testy UI tylko na krytycznych ścieżkach, ponawianie, cache AVD | Claude |
| R18 | Plan przestawia się przy każdej zmianie i użytkownik przestaje mu ufać (doświadczenie z aplikacji Motion) | 3 | 4 | 12 | Zamrożony dzień, kara za przesunięcia, każda zmiana planu do zatwierdzenia (F19) | Claude |
| R19 | Rynek narzędzi AI zmienia się szybko: nasz moduł staje się zbędny albo dostawca zmienia zasady | 4 | 2 | 8 | Porty i wymienne adaptery (ADR-0008), przegląd rynku na początku każdego kamienia milowego | Robert / Claude |
| R20 | Producenci telefonów (Xiaomi, Samsung) zabijają aplikację w tle i alarm o leku nie dzwoni | 4 | 5 | **20** | `setAlarmClock`, odtwarzanie alarmów, strażnik pominiętych dawek, ekran ustawień baterii (ADR-0007) | Claude |

## Zasady
- Ryzyka o wyniku ≥ 13 sprawdzamy na początku każdego kamienia milowego.
- Wątek prawny aktualizuje R9, R10, R13 i dopisuje nowe pozycje.
