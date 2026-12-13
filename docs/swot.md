# Analiza SWOT

SWOT to cztery pola: **S**trengths (mocne strony) i **W**eaknesses (słabe) dotyczą projektu od środka, **O**pportunities (szanse) i **T**hreats (zagrożenia) pochodzą z otoczenia.

| | Pomagają | Przeszkadzają |
|---|---|---|
| **Od środka** | **Mocne strony**<br>• Jasny, konkretny użytkownik i jego realne potrzeby<br>• Łączy sztywne wydarzenia, cele, obowiązki i leki w jednym planie<br>• Heurystyka przewidywalna i łatwa do testów (ADR-0003)<br>• Brak własnego serwera: niski koszt, dane przy użytkowniku<br>• Skracanie sesji do wolnego czasu: odróżnia planer od zwykłego kalendarza | **Słabe strony**<br>• Prototyp nieuruchomiony i bez testów<br>• Jedna osoba rozwija i utrzymuje<br>• Web nie zapewni niezawodnych przypomnień o lekach<br>• Heurystyka nie szuka optimum globalnego<br>• Zależność od aplikacji Claude (magazyn, konektor) |
| **Z zewnątrz** | **Szanse**<br>• Natywny Android (wybrany): alarmy, widżety, praca offline<br>• Rosnące zainteresowanie planowaniem opartym na energii i nawykach<br>• Możliwość późniejszego udostępnienia innym osobom z podobnymi potrzebami (np. planowanie z chorobami przewlekłymi)<br>• Import .ics działa z każdym kalendarzem | **Zagrożenia**<br>• Gotowe apki (Google Calendar, Todoist, Sunsama, Motion) pokrywają część potrzeb<br>• Zmiany w API i regulaminach Google<br>• Polityki Google Play dla danych zdrowotnych<br>• RODO przy danych o lekach i wizytach<br>• Porzucenie nawyku po kilku tygodniach |

## Wnioski
1. Największa przewaga to połączenie leków, obowiązków i celów w jednym automatycznym planie. Warto ją chronić: nie dokładać funkcji z listy „Could”, zanim zadziała rdzeń.
2. Największa słabość (przypomnienia) jest powodem rekomendacji przejścia na natywnego Androida po M1.
3. Zagrożenia prawne obsługuje osobny przegląd w `docs/legal/` (jeszcze niezaczęty).
