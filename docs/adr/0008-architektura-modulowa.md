# ADR-0008: Architektura modułowa (wymienne moduły)
**Status:** Zaakceptowana kierunkowo (Robert, 2026-12-14)

## Kontekst
Rynek narzędzi AI zmienia się co kilka miesięcy. Przykłady z samego 2026: Google wycofał stary Google AI client SDK, wprowadził eksperymentalne hybrydowe wnioskowanie (Nano + chmura) w Firebase, zapowiada AppFunctions (asystent Gemini wywołuje funkcje aplikacji), zmienia limity darmowego poziomu Gemini. Robert chce, żeby dało się łatwo wyrzucić, wymienić albo dodać moduł, gdy pojawi się gotowe narzędzie albo zmienią się zasady, bez przepisywania reszty.

## Decyzja
Układ „porty i adaptery” (architektura heksagonalna): rdzeń zna tylko interfejsy (porty), a każda integracja z zewnętrznym światem to wymienny adapter.

```mermaid
flowchart LR
  subgraph Rdzeń [":engine (czysty Kotlin, bez Androida)"]
    M[Model + reguły] --> S[Solver]
    P[Propozycje i zatwierdzanie] --> S
    S --> V[Walidator]
    R[Redactor]
  end
  T1[Formularz] --> RT((RuleTranslator))
  T2[Gemini Nano] --> RT
  T3[Gemini BYOK] --> RT
  RT --> P
  O[OCR na telefonie] --> RT
  RS((ReminderScheduler)) --- A[Alarmy Androida]
  CS((CalendarSource)) --- K[Kalendarz systemowy]
  ST((Store)) --- DB[(Room + SQLCipher)]
  SS((SecretStore)) --- KS[Keystore]
```

### Porty (interfejsy w rdzeniu)
| Port | Co robi | Adaptery dziś / później |
|---|---|---|
| `RuleTranslator` | tekst użytkownika → `List<Change>` (propozycja) | formularz, Gemini Nano, Gemini BYOK; później inny dostawca (np. przez Koog), asystent systemowy |
| `TextExtractor` | zrzut ekranu → tekst | OCR ML Kit na telefonie |
| `ReminderScheduler` | zaplanuj / odwołaj przypomnienie | AlarmManager (ADR-0007) |
| `CalendarSource` | zajęte terminy z zewnątrz | brak (ADR-0004 zastąpiona); później systemowy CalendarContract |
| `Store` | odczyt i zapis stanu, propozycji, historii | Room (+ SQLCipher, ADR-0006) |
| `SecretStore` | klucz API | Android Keystore |
| `PlannerActions` (wejście) | akcje planera: dodaj cel, przeplanuj tydzień, pokaż dziś | UI Compose; później AppFunctions dla asystenta Gemini |

### Zasady
1. **Rdzeń (`:engine`) nie zależy od niczego zewnętrznego**: bez Androida, sieci i bibliotek dostawców. To już jest (PR #2).
2. **Wspólny kontrakt danych:** propozycja zmian (`Change`, zapis JSON przez `ProposalCodec`) z numerem wersji schematu. Każde źródło zmian mówi tym samym językiem, więc wymiana źródła nie rusza solvera ani UI.
3. **Adapter wybierany w czasie działania** z rejestru według dostępności (jest klucz? jest Nano? jest sieć?) i ustawień, z automatycznym przejściem do następnego. Brak adaptera nigdy nie blokuje planowania.
4. **Testy kontraktu dla każdego portu:** jeden zestaw testów, który musi przejść każdy adapter (także atrapa w testach). Nowy adapter jest gotowy, gdy przechodzi ten zestaw.
5. **Osobny moduł Gradle dopiero wtedy, gdy się opłaca:** na start adaptery to osobne pakiety w `:app` z granicą pilnowaną przez porty; wydzielamy moduł (np. `:llm-gemini`), gdy adapter ma własne zależności albo drugą implementację. Unikamy pustych modułów na zapas.
6. **Biblioteki dostawców tylko w adapterach**, nigdy w rdzeniu ani w UI.

### Przegląd rynku
Na początku każdego kamienia milowego krótki przegląd: czy pojawiło się gotowe narzędzie, które zastępuje któryś adapter lub nasz kod (np. hybrydowe wnioskowanie z obsługą klucza użytkownika, AppFunctions dostępne publicznie, zmiany zasad Gemini). Wynik: zostaw, wymień adapter albo usuń. Wpis w rejestrze ryzyk (R19).

## Konsekwencje
+ Zmiana na rynku = nowy lub usunięty adapter, bez przepisywania solvera, UI i danych. Testy kontraktu pokazują od razu, czy nowa wersja działa jak stara.
+ Łatwiej testować: rdzeń na zwykłym JVM, adaptery z atrapami.
− Trochę więcej kodu na interfejsy i rejestr adapterów. Ryzyko „architektury na zapas”, ograniczone zasadą 5.

## Alternatywy
Jeden moduł aplikacji bez granic (szybciej na start, ale każda zmiana dostawcy dotyka wielu miejsc); osobny moduł Gradle dla każdego adaptera od razu (czysto, ale dużo konfiguracji bez potrzeby).
