# Instrukcja: klucz Gemini w Planerze życia

**Wersja robocza.** Aplikacja jeszcze nie istnieje, a ekrany i nazwy przycisków w Google AI Studio mogą się zmienić. Sprawdź je przy pierwszej konfiguracji.

## Po co klucz?
Planer sam układa tydzień. Najlepiej robi to z pomocą modelu sztucznej inteligencji Google (Gemini). Żeby korzystać z niego **na Twoim koncie Google**, a nie przez nasz serwer (którego nie mamy), aplikacja potrzebuje Twojego **klucza API**. Klucz to długi ciąg znaków, coś jak hasło, które pozwala aplikacji wysyłać zapytania w Twoim imieniu.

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
| Wolne przedziały czasu, np. „poniedziałek 17:00–20:00” | Nazwy leków i suplementów |
| Cele z długością i liczbą powtórzeń, np. „cel A, 3× w tygodniu, 20–45 min” | Nazwy i terminy wizyt u specjalistów |
| | Tytuły wydarzeń z kalendarza |
| | Twój klucz (trzymany w Keystore) |

Nazwy są podstawiane z powrotem dopiero na telefonie, po otrzymaniu odpowiedzi.

**Uwaga o darmowym poziomie:** w darmowym poziomie Gemini API Google może wykorzystywać wysłane dane do ulepszania swoich usług (sprawdź aktualne zasady Google). Dlatego wysyłamy tylko zanonimizowane dane. W UE regulamin Gemini API przewiduje dla aplikacji zasady danych jak w płatnym poziomie, ale **zalecamy klucz z włączonym rozliczeniem** (płatny poziom, w którym Google nie używa danych do ulepszania produktów). Z Gemini mogą korzystać tylko osoby pełnoletnie. Jeśli to Ci przeszkadza, nie włączaj tej opcji: aplikacja działa bez niej. Szczegóły: [przegląd prawny](legal/data-sources-and-apis.md).

## Co się dzieje bez klucza (albo gdy zabraknie limitu)
Aplikacja **zawsze działa**. Wybiera najlepszą dostępną ścieżkę i pokazuje, której użyła:
1. Gemini z Twoim kluczem (najlepszy efekt).
2. Gemini Nano, mały model na telefonie, bez internetu i bez wysyłania danych (tylko na wybranych telefonach).
3. Wbudowany prosty algorytm, który działa zawsze i offline.

Plan z każdej ścieżki jest sprawdzany przez aplikację: nie nałoży wydarzeń na siebie ani na Twoją pracę czy wizyty.

## Jak wycofać zgodę
Ustawienia, Planowanie z AI, **Usuń klucz i wyłącz**. Aplikacja kasuje klucz z telefonu i przechodzi na ścieżki 2 i 3. Klucz warto też usunąć w Google AI Studio.
