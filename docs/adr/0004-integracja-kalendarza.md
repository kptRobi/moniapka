# ADR-0004: Integracja z Kalendarzem Google
**Status:** Zastąpiona (decyzja Roberta, 2026-12-14): integracja z Kalendarzem Google jest **poza zakresem**. Wejściem do planera jest język naturalny (tekst, opcjonalnie głos), zrzuty ekranu z opisem oraz ręczna edycja; wynik to plan zatwierdzany przez użytkownika. Wcześniejszy wybór wariantu A tego samego dnia przestał obowiązywać. Treść poniżej zostaje jako zapis historyczny na wypadek powrotu do tematu. Nowe punkty prawne: [legal/input-screenshots-voice.md](../legal/input-screenshots-voice.md). Osobny ADR o formie wejścia jest do napisania. Prywatność wejścia: [ADR-0006](0006-prywatnosc-anonimizacja.md).

## Kontekst
Użytkownik chce raz w tygodniu wczytać kalendarz, żeby planer znał sztywne rzeczy. Rozważa też prostą drogę: aplikacja jako tylko organizer na Kalendarzu Google.

## Warianty
**A. Źródło prawdy w aplikacji + Kalendarz Google jako dodatek (rekomendowany).** Dane (cele, leki, obowiązki, plan) są w bazie na telefonie. Plan zapisujemy do **osobnego kalendarza „Planer”** w koncie Google, a pozostałe kalendarze czytamy jako zajęte terminy. Zalety: działa offline, leki i elastyczne cele mają własny model danych, nie mieszamy planu z prywatnym kalendarzem, można usunąć cały kalendarz „Planer” jednym ruchem. Wady: dwie kopie planu do synchronizacji, trzeba obsłużyć konflikty (użytkownik przesunął wydarzenie w Google).

**B. Tylko organizer na Kalendarzu Google.** Kalendarz jest jedynym miejscem danych, aplikacja dodaje, zmienia i usuwa wydarzenia. Zalety: najprostszy model, jedna kopia. Wady: kalendarz nie ma pojęć „cel 3× w tygodniu”, „lek o 8:00 w dni parzyste” ani „sesja skracana do 15 min”, więc te reguły trzeba i tak trzymać gdzie indziej. Przypomnienia o lekach zależą od internetu i ustawień Google, nie od alarmów systemu. Brak działania offline. Dane zdrowotne lądują w koncie Google w całości.

**C. Systemowy dostawca kalendarza Androida (dodany po przeglądzie prawnym).** Aplikacja czyta kalendarze zsynchronizowane na telefonie (uprawnienie `READ_CALENDAR`), bez własnego OAuth Google. Zalety: brak weryfikacji aplikacji przez Google (zakresy Kalendarza są wrażliwe, publiczna aplikacja wymaga strony, polityki, filmu demo, kilku dni do kilku tygodni), mniej zależności od regulaminu API, działa offline, mniej danych w Data safety. Wady: zapis do osobnego kalendarza „Planer” w chmurze wymaga dodatkowej pracy lub rezygnacji z niego; uprawnienie kalendarza jest na liście wrażliwych w polityce Play dla aplikacji zdrowotnych (widoczne ujawnienie i zgoda). Szczegóły: [legal/data-sources-and-apis.md](../legal/data-sources-and-apis.md).

## Decyzja (rekomendacja)
**Wybrany wariant A** (decyzja 2026-12-14). Uwaga z przeglądu prawnego: odczyt cudzych kalendarzy można na start zrealizować przez systemowego dostawcę kalendarza (wariant C, bez weryfikacji OAuth), a OAuth włączyć dla zapisu do kalendarza „Planer”. Model danych (źródło prawdy w aplikacji) jest ten sam, więc to szczegół wdrożenia do ustalenia w M4. Poniższy opis dotyczy wariantu A.
Wariant A. Zapis do osobnego kalendarza i odczyt pozostałych (tylko odczyt, zakres uprawnień ograniczony do minimum). Nazwy leków i wizyt **nie** trafiają do kalendarza Google w jawnej postaci, jeśli użytkownik tego nie chce (opcja „neutralne tytuły”). Zapis i odczyt włączane świadomie.

## Konsekwencje
+ Aplikacja działa bez internetu, a kalendarz jest wygodnym podglądem na komputerze. − Własne OAuth Google (weryfikacja aplikacji, zakresy kalendarza są uznawane za wrażliwe). − Synchronizacja dwukierunkowa tylko dla wydarzeń z kalendarza „Planer”. Pominięte: wydarzenia całodniowe i wielodniowe w pierwszej wersji.

## Alternatywy
Import pliku .ics (działa wszędzie, ręcznie); wariant B jako start „po najmniejszej linii oporu” (odrzucony z powodu leków i offline).
