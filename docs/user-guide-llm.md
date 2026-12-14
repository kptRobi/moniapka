# Instrukcja: klucz Gemini w Planerze życia

**Wersja robocza.** Aplikacja jeszcze nie istnieje, a ekrany i nazwy przycisków w Google AI Studio mogą się zmienić. Sprawdź je przy pierwszej konfiguracji.

## Czy klucz jest potrzebny?
**Nie.** Planer sam układa tydzień wbudowanym algorytmem i działa w pełni bez klucza. Swoje życzenia („włoski rano”, „trening nie po pracy”) ustawiasz w prostym formularzu, a na telefonach z Gemini Nano możesz je też wpisać zdaniem, za darmo i bez internetu.

Klucz Gemini to **tryb zaawansowany**: pozwala wpisywać życzenia dowolnym tekstem także na telefonach bez Gemini Nano. Model tylko tłumaczy Twoje zdanie na regułę; plan i tak układa aplikacja, a każdą zmianę zatwierdzasz sam.

Żeby korzystać z Gemini **na Twoim koncie Google**, a nie przez nasz serwer (którego nie mamy), aplikacja potrzebuje Twojego **klucza API**. Klucz to długi ciąg znaków, coś jak hasło, które pozwala aplikacji wysyłać zapytania w Twoim imieniu.

**Uwaga dla użytkowników z Polski i UE:** według regulaminu Gemini API w UE dostępne są tylko usługi płatne. Prawdopodobnie trzeba więc włączyć rozliczenia (podpiąć kartę) w Google Cloud. Przy kilku zapytaniach w tygodniu koszt jest bardzo mały; warto ustawić limit wydatków. Do potwierdzenia przed pierwszym wydaniem.

## Jak zdobyć klucz
1. Otwórz stronę Google AI Studio (aistudio.google.com) i zaloguj się kontem Google.
2. Znajdź opcję tworzenia klucza API (zwykle „Get API key” / „Create API key”).
3. Skopiuj klucz (przytrzymaj tekst i wybierz „Kopiuj”).

## Jak wkleić klucz
1. W aplikacji: Ustawienia, Planowanie z AI, **Wklej klucz**.
2. Przeczytaj ekran zgody i zatwierdź go, jeśli się zgadzasz.
3. Klucz zapisuje się w zaszyfrowanym magazynie telefonu (Android Keystore). Nie jest wysyłany do nas.

**Nie udostępniaj klucza nikomu.** Jeśli podejrzewasz, że wyciekł, usuń go w Google AI Studio i utwórz nowy.

## Co trafia do Google, a co nie
| Trafia do Google (zanonimizowane) | Zostaje tylko na telefonie |
|---|---|
| Twoje życzenie, np. „trening nie po pracy” (nazwy leków, wizyt i osób zamienione na znaczniki typu LEK_1) | Nazwy leków i suplementów |
| Nazwy Twoich celów i kategorie (bez leków i wizyt) | Nazwy i terminy wizyt u specjalistów |
| | Godziny Twojego tygodnia i wolne okna |
| | Tytuły wydarzeń z kalendarza |
| | Twój klucz (trzymany w Keystore) |

Nazwy są podstawiane z powrotem dopiero na telefonie, po otrzymaniu odpowiedzi.

**Koszty:** korzystanie z aplikacji i z klucza w darmowym planie Google nie wymaga żadnych opłat, a aplikacja niczego sama nie płaci ani nie pobiera. Dlatego wysyłamy tylko zanonimizowane dane (bez nazw leków, wizyt i tytułów). Z Gemini mogą korzystać tylko osoby pełnoletnie. Jeśli wolisz, nie włączaj tej opcji: aplikacja działa bez niej. Osoby zaawansowane mogą podpiąć własny, lepszy model w ustawieniach (opcjonalnie, na własnych warunkach Google). Szczegóły prywatności: [przegląd prawny](legal/data-sources-and-apis.md).

## Co się dzieje bez klucza (albo gdy zabraknie limitu)
Aplikacja **zawsze działa**, bo plan zawsze układa wbudowany algorytm, offline. Zmienia się tylko sposób wpisywania życzeń:
1. Gemini z Twoim kluczem: dowolny tekst.
2. Gemini Nano, mały model na telefonie, bez internetu i bez wysyłania danych (tylko na wybranych telefonach).
3. Formularz z gotowymi regułami, zawsze dostępny.

Plan nie nałoży wydarzeń na siebie ani na Twoją pracę czy wizyty, a każdą jego zmianę zatwierdzasz przed zapisaniem.

## Jak wycofać zgodę
Ustawienia, Planowanie z AI, **Usuń klucz i wyłącz**. Aplikacja kasuje klucz z telefonu i przechodzi na ścieżki 2 i 3. Klucz warto też usunąć w Google AI Studio.
