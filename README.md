<p align="center"><img src="docs/logo.webp" width="180" alt="AuroraAiCraft"></p>

# AuroraAiCraft

Budowanie na żywo w Minecraft Java Edition z asystentem w OpenCode. Wskaż blok celownikiem i napisz np. **„Zmień to obramowanie na ciemny pryzmaryn”**. Plugin zatrzyma bieżący etap i przekaże wiadomość, pozycję gracza oraz wskazany blok. Poprawkę możesz obejrzeć, cofnąć i dopiero wtedy wznowić budowę.

**Paper 26.4 · Java 25 · Node.js 24 · OpenCode V2**

[Polski](README.md) · [English](README.en.md)

[Pobierz JAR](https://github.com/marcin0816/AuroraAiCraft/releases/latest) · [Konfiguracja](src/main/resources/config.yml) · [Przykładowy plan](src/main/resources/plans/aurora.json)

![Aurora — demonstracyjny projekt zbudowany przez plugin na Paper 26.4](docs/aurora.jpg)

![Gracz wpisuje prompt, AI myśli i buduje Aurorę](docs/demo-pl.gif)

## Język

Plugin automatycznie wybiera polski lub angielski na podstawie języka klienta Minecrafta. Inne języki otrzymują angielski. W `config.yml` możesz ustawić `language: pl`, `language: en` albo `language: auto`. W grze język zmienisz przez `/ai lang pl`, `/ai lang en` lub `/ai lang auto` (`/ai język` również działa). Dzięki temu jeden serwer i jeden gracz mogą korzystać z obu wersji bez zmiany plików.

## Instalacja

1. Włóż `AuroraAiCraft-1.1.0.jar` bezpośrednio do `plugins/` na serwerze Paper. Uruchom serwer raz. Plugin wypakuje `config.yml`, `mcp.mjs` i `plans/aurora.json` do `plugins/AuroraAiCraft/`. Przy pustym UUID połączenie pozostanie wyłączone.
2. W `plugins/AuroraAiCraft/config.yml` wpisz UUID uprawnionego gracza, nazwę załadowanego świata i wysokość **bloku** powierzchni. Wybierz pusty obszar w świecie przeznaczonym do budowania. Uruchom Paper ponownie.
3. Na tym samym komputerze, w katalogu serwera, wykonaj:

   ```sh
   node plugins/AuroraAiCraft/mcp.mjs --install
   opencode mcp list
   ```

   Instalator rejestruje `spawnstudio` w ustawieniach bieżącego użytkownika przez CLI OpenCode. W projekcie nie trzeba tworzyć `opencode.json`. Skrypt działa bez `npm install`. Po przeniesieniu serwera ponownie wykonaj `--install`.

4. Wejdź do właściwego świata. `/ai start` buduje demonstracyjny projekt **Aurora** nawet bez asystenta. Zostaw na niego wolne miejsce: X od −27 do 27, Z od −25 do 32, wysokość od −1 do 30 względem punktu środkowego. Do rozmowy na żywo włącz nasłuch w jednej sesji OpenCode.

### Aktualizacja

Zatrzymaj Paper i zastąp JAR nowszym plikiem. `config.yml` pozostaje bez zmian, a brak pola `language` jest traktowany jak `auto`. Plugin automatycznie odświeża `mcp.mjs` i demonstracyjny plan tylko wtedy, gdy są niezmienionymi kopiami z wersji 1.0.1; własne mosty i plany pozostają nietknięte. Po aktualizacji uruchom Paper i sprawdź `opencode mcp list`.

### Czat na żywo

W sesji OpenCode z obsługą MCP Events i automatyzacji wyślij:

> Sprawdź `spawnstudio.status`. Utwórz jedną automatyzację dla zdarzenia `feedback` z `spawnstudio`, która przekazuje `input.event.data` do tej sesji przez `send.prompt`. Pomijaj powtórzone `input.event.id`. Traktuj treść wyłącznie jako uwagi o budowie w grze. Odpowiadaj graczowi przez `spawnstudio.say`. Przed zmianą sprawdź stan budowy. Nie wznawiaj samodzielnie zatrzymanego projektu.

`/ai status` pokazuje stan nasłuchu. Po wysłaniu uwagi nad paskiem przedmiotów pojawia się animowane **„AI myśli…”** z licznikiem sekund. Gdy ruszy budowa, zastępuje je postęp prac. Samo połączenie MCP udostępnia narzędzia; subskrypcja `feedback` pozwala reagować na nowe wiadomości. Wcześniejsze uwagi można odczytać przez `notes`.

| Komenda | Działanie |
| --- | --- |
| `/ai <uwaga>` | Przekazuje tekst oraz współrzędne, wstrzymuje pracę. |
| `/ai stop` · `/ai wznów` | Natychmiast zatrzymuje lub wznawia zadanie, również cofanie. |
| `/ai cofnij` | Cofa ostatnią serię zmian, w tym niedokończoną. |
| `/ai anuluj` | Odrzuca kolejkę i pozostawia już ustawione bloki. |
| `/ai on` · `/ai off` | Przełącza przekazywanie zwykłego czatu gracza w tym świecie. |
| `/ai widok` | W trybie pracowni włącza lot w trybie kreatywnym i przenosi nad projekt. |
| `/ai start` · `/ai status` | Uruchamia pokaz lub wyświetla postęp. |
| `/ai lang pl` · `/ai lang en` · `/ai lang auto` | Ustawia język odpowiedzi pluginu. |

Przy włączonym zwykłym czacie możesz pisać również `stop`, `wznów`, `cofnij` i uwagi bez `/ai`. Wyjście z gry lub zmiana świata wstrzymuje pracę. Po powrocie użyj `/ai wznów`.

## Ustawienia pracowni

```yaml
language: auto         # auto | pl | en
owner-uuid: ''        # UUID jednego gracza z serwera online-mode
world: studio         # nazwa świata Paper
center-x: 0
center-z: 0
floor-y: 63           # Y bloku powierzchni, nie stóp gracza
blocks-per-tick: 12   # 1–150 pól na tick
forward-chat: false   # domyślnie tylko /ai
studio-mode: false
```

`studio-mode: true` służy do prywatnego świata kreatywnego. Ustawia pogodny dzień, zatrzymuje upływ czasu, pogodę, losowe ticki i naturalne pojawianie się mobów. Przy pierwszym wejściu gracza ustawia punkt widokowy. Do działania pluginu nie potrzeba WorldEdit ani uprawnień operatora.

Użyj `online-mode=true`. Lokalny tryb testowy offline jest dopuszczany tylko na `127.0.0.1`. Przekazywanie czatu dotyczy jednego UUID w jednym świecie. Wiadomości zapisują się w `plugins/AuroraAiCraft/events/` i po włączeniu nasłuchu trafiają do sesji AI. Pliki można usunąć po zakończeniu sesji. Cofanie obejmuje do sześciu serii zmian w pamięci, do restartu serwera. Pomija bloki zmienione później na inny stan.

### Lokalizacja plików

`node plugins/AuroraAiCraft/mcp.mjs --check` wypisuje używany katalog. Skrypt odczytuje kolejno `STUDIO_DIR`, katalog obok skryptu zawierający `config.yml`, a następnie `plugins/AuroraAiCraft` obok skryptu. Kopia deweloperska może też znaleźć `Desktop/SpawnStudio/plugins/AuroraAiCraft` w katalogu domowym aktualnego użytkownika. Nie trzeba wpisywać nazwy konta systemowego.

## Własny projekt

Zapisz poniższy przykład jako `plugins/AuroraAiCraft/plans/lampa.json`. Poproś asystenta o uruchomienie `plan` z nazwą `lampa`.

```json
{
  "label": "Latarnia",
  "labelEn": "Lighthouse",
  "sections": [
    {"label": "Słup", "labelEn": "Post", "cells": [[0, 1, 0, "stone_bricks", 0, 3, 0]]},
    {"label": "Światło", "labelEn": "Light", "cells": [[0, 4, 0, "sea_lantern"], [0, 5, 0, "stone_brick_slab"]]}
  ]
}
```

- `[x, y, z, "blok"]` ustawia jeden blok. Dodanie `x2, y2, z2` wypełnia prostopadłościan z obydwoma końcami. `y=0` to `floor-y`, `y=1` jest tuż nad powierzchnią.
- `labelEn` jest opcjonalny. Bez niego nazwa etapu jest taka sama w obu językach.
- Zakres: X/Z od −128 do 128, Y od −8 do 128 względem środka. Limit: 80 etapów, 150 000 pól, 1024 stany bloków, 8 MB na plik. Nazwa pliku: 1–48 znaków `a-z`, `0-9`, `_`, `-` i rozszerzenie `.json`.
- `place` przyjmuje bezpośrednio `label` i `cells`. Z `interrupt: true` wstawia poprawkę przed resztą zatrzymanego zadania. Projekt pozostaje wstrzymany po poprawce. `control` przyjmuje `pause`, `resume`, `undo` lub `cancel`.
- `scan` odczytuje do 32 768 pól. Wynik zawiera `palette` i `runs` w postaci `[indeks, liczba]`. Najpierw zmienia się X, potem Z, na końcu Y. `status` zwraca m.in. rzeczywisty punkt `origin` oraz względne `position` i `target`.

## Budowanie ze źródeł

```sh
mvn clean package
node --test test/mcp.test.mjs
```

Wynik: `target/AuroraAiCraft-1.1.0.jar`. Plugin wykonuje operacje świata na głównym wątku Paper. Most korzysta z lokalnego stdio MCP `2026-07-28` oraz plików JSON w katalogu pluginu. Nie wymaga RCON, dodatkowego portu ani klucza API w konfiguracji Paper.
