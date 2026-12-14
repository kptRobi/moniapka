# Funkcje: priorytety MoSCoW i ocena RICE

**MoSCoW:** Must (konieczne), Should (powinno być), Could (miło mieć), Won't (nie teraz).
**RICE = Reach × Impact × Confidence ÷ Effort.**
- Reach: jak często funkcja jest używana, 1–10.
- Impact: wpływ na cel (0,25 minimalny, 0,5 mały, 1 średni, 2 duży, 3 ogromny).
- Confidence: pewność oceny (0–100%).
- Effort: nakład w tygodniach pracy jednej osoby.

Oceny są szacunkowe i do poprawy po M1.

| ID | Funkcja | MoSCoW | R | I | C | E | RICE |
|---|---|---|---|---|---|---|---|
| F1 | Sztywne wydarzenia (praca, wizyty, zajęcia stałe) | Must | 10 | 3 | 100% | 1 | **30,0** |
| F6 | Kategorie (zawodowe, prywatne, zdrowie, leki, sport, hobby, rozwój, przyjemności) | Must | 10 | 1 | 100% | 0,5 | **20,0** |
| F7 | Widok „Dziś” z odhaczaniem | Must | 10 | 2 | 100% | 1 | **20,0** |
| F3 | Skracanie sesji do wolnego czasu | Must | 10 | 2 | 80% | 1 | **16,0** |
| F8 | Widok tygodnia | Must | 8 | 2 | 100% | 1 | **16,0** |
| F5 | Leki i suplementy według dni i godzin | Must | 10 | 3 | 80% | 2 | **12,0** |
| F4 | Obowiązki cykliczne (zakupy co 2–4 dni, gotowanie, sprzątanie 20 min) | Must | 10 | 2 | 80% | 1,5 | **10,7** |
| F19 | Stabilny plan: zamrożony dzień, kara za przesunięcia, każda zmiana planu do zatwierdzenia | Must | 10 | 2 | 80% | 1,5 | **10,7** |
| F9 | Kreator „Zaplanuj tydzień” (niedzielne wskazanie dni gotowania i zakupów) | Should | 8 | 2 | 80% | 1,5 | **8,5** |
| F2 | Cele tygodniowe z automatycznym rozmieszczeniem | Must | 10 | 3 | 80% | 3 | **8,0** |
| F12 | Przypomnienia natywne (alarmy) | Must (w wersji natywnej) | 10 | 3 | 80% | 3 | **8,0** |
| F18 | Reguły preferencji (pora dnia, „nie po pracy”, dni, limit dzienny) z formularza | Must | 8 | 2 | 80% | 2 | **6,4** |
| F20 | „Dlaczego tu?” przy bloku i „To mi nie pasuje” → nowa reguła | Should | 8 | 1 | 80% | 1 | **6,4** |
| F11 | Kopia zapasowa i eksport | Should | 3 | 1 | 100% | 0,5 | **6,0** |
| F21 | Rozkład tygodnia: równomiernie albo jak najwcześniej | Could | 5 | 0,5 | 80% | 0,5 | **4,0** |
| F10 | Import Kalendarza Google (tylko odczyt) | Should | 6 | 2 | 50% | 2 | **3,0** |
| F16 | Warstwa LLM: tłumaczenie życzeń na reguły (Gemini Nano lub własny klucz Gemini), patrz [ADR-0003](adr/0003-algorytm-planowania.md) | Should | 6 | 2 | 50% | 2 | **3,0** |
| F14 | Statystyki i serie motywacyjne | Should | 5 | 1 | 50% | 1,5 | **1,7** |
| F13 | Widżet na ekran główny | Could | 5 | 1 | 50% | 2 | **1,3** |
| F15 | Zapis planu do Kalendarza Google | Won't (teraz) | 3 | 1 | 50% | 2 | **0,8** |
| F17 | Konta i synchronizacja między urządzeniami | Won't (teraz) | 2 | 2 | 50% | 5 | **0,4** |

## Uwagi
- F2 ma niższy wynik z powodu nakładu, ale bez niej aplikacja traci sens, stąd Must.
- F10 ma niską pewność, bo format konektora jest niezweryfikowany (R4).
- F16 przeniesiono z Won't do Should na prośbę użytkownika. Od 2026-12-14 LLM tylko tłumaczy życzenia na reguły, a plan zawsze układa solver (ADR-0003), więc aplikacja działa w pełni bez klucza.
- F18–F21 pochodzą z researchu podobnych aplikacji (Reclaim, Motion, FlowSavvy, MeetMate). F19 realizuje zasadę Roberta: każda zmiana planu wymaga zatwierdzenia.
- Skracanie sesji (F3): jeśli cel to np. 45 minut włoskiego, a danego dnia wolne okno ma 20 minut, planer wstawia krótszą sesję (min. ustawione przy celu, np. 15 min) zamiast pomijać dzień.
- Won't oznacza „nie w tym planie”, nie „nigdy”.
