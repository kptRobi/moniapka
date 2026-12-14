# Planer życia – dokumentacja planistyczna

**Planer życia** to osobisty planer tygodnia: łączy sztywne wydarzenia (praca, wizyty, zajęcia) z elastycznymi celami (np. włoski 3× w tygodniu), cyklicznymi obowiązkami (zakupy co 2–4 dni, sprzątanie 20 min dziennie) oraz lekami i suplementami, a wolne okienka wypełnia automatycznie.

- **Stack dziś:** aplikacja webowa w jednym pliku HTML/JS (bez frameworka), zapis lokalny + synchronizacja przez konto Claude, import z Kalendarza Google.
- **Decyzja:** natywna aplikacja Android (Kotlin), prototyp web to tylko makieta ([ADR-0001](adr/0001-platforma.md)). Docelowo Google Play.
- **Zasady architektury:** LLM tylko tłumaczy życzenia na reguły, a plan zawsze układa solver na telefonie ([ADR-0003](adr/0003-algorytm-planowania.md)); każda zmiana planu wymaga zatwierdzenia; integracje to wymienne moduły ([ADR-0008](adr/0008-architektura-modulowa.md)); przypomnienia o lekach według [ADR-0007](adr/0007-przypomnienia.md).
- **Repozytorium:** może być prywatne. Pliki w `docs/` nie wymagają publicznego repo. Przy prywatnym repo minuty GitHub Actions są limitowane planem (testy na emulatorze zużywają ich dużo), w publicznym są bezpłatne. Aktualny limit sprawdź w cenniku GitHub.
- **Gdzie publikujemy dziś (prototyp):** jako strona (artefakt) pod linkiem claude.ai, otwierana na Androidzie w przeglądarce. Wersja natywna (Kotlin) to decyzja otwarta, patrz [ADR-0001](adr/0001-platforma.md).
- **Status:** prototyp. Kod jest napisany, ale **nie był jeszcze uruchomiony ani przetestowany** i nie jest opublikowany.

## Spis treści
| Dokument | Po co |
|---|---|
| [architecture/c4.md](architecture/c4.md) | Architektura w modelu C4 (Mermaid) |
| [adr/](adr/) | Decyzje architektoniczne, jedna na plik |
| [adr/0006](adr/0006-prywatnosc-anonimizacja.md) | Prywatność: znaczniki zamiast nazw, zaszyfrowany magazyn |
| [roadmap.md](roadmap.md) | Kamienie milowe M0–M5 i backlog z kryteriami ukończenia |
| [swot.md](swot.md) | Analiza SWOT |
| [risks.md](risks.md) | Rejestr ryzyk (skala 1–25) |
| [features.md](features.md) | Funkcje: MoSCoW + RICE |
| [user-guide-llm.md](user-guide-llm.md) | Instrukcja dla użytkownika: klucz Gemini i prywatność |
| [legal/](legal/README.md) | Przegląd prawny (regulaminy API, RODO, prawo autorskie, Google Play) i lista działań przed publikacją |

## Słowniczek pojęć
- **C4** – sposób rysowania architektury na czterech poziomach „przybliżenia”: Context (system i jego otoczenie), Containers (osobne uruchamiane części), Components (klocki wewnątrz części), Code (kod; pomijamy).
- **ADR** (Architecture Decision Record) – krótka notatka: jaką decyzję podjęto, dlaczego i co z niej wynika. Dzięki temu za pół roku wiesz, czemu coś jest tak, a nie inaczej.
- **MoSCoW** – podział funkcji na Must (konieczne), Should (powinno być), Could (miło mieć), Won't (nie teraz).
- **RICE** – wynik priorytetu: Reach × Impact × Confidence ÷ Effort. Im wyższy, tym bardziej opłaca się to zrobić wcześnie.
- **SWOT** – mocne i słabe strony projektu oraz szanse i zagrożenia z zewnątrz.
- **Rejestr ryzyk** – lista rzeczy, które mogą pójść źle, z oceną prawdopodobieństwa (1–5) i wpływu (1–5); iloczyn to wynik 1–25.
- **PWA** – strona, którą można „zainstalować” na ekranie głównym telefonu i która działa jak apka.
- **Kamień milowy** – punkt w planie, w którym coś konkretnego działa i można to sprawdzić.
