<p align="center"><img src="docs/logo.webp" width="180" alt="AuroraAiCraft"></p>

<h1 align="center">AuroraAiCraft</h1>

<p align="center">
  <strong><a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.2.1/AuroraAiCraft-1.2.1.jar">Pobierz AuroraAiCraft 1.2.1</a></strong> &nbsp;|&nbsp;
  <a href="#czat-na-żywo">Jak zacząć</a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md">Co nowego</a> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.1.0">Poprzednia wersja (1.1.0)</a>
</p>
<p align="center">
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/latest"><img alt="Najnowsze wydanie" src="https://img.shields.io/github/v/release/marcin0816/AuroraAiCraft?label=wersja&amp;color=038aba"></a>
  <a href="#wymagania"><img alt="Paper 26.4" src="https://img.shields.io/badge/Paper-26.4-0b859f"></a>
  <a href="#wymagania"><img alt="Kod bajtowy: Java 25" src="https://img.shields.io/badge/Bytecode-Java_25-7065c2"></a>
  <a href="#wymagania"><img alt="Node.js 24" src="https://img.shields.io/badge/Node.js-24-3c873a"></a>
  <a href="#wymagania"><img alt="OpenCode V2" src="https://img.shields.io/badge/OpenCode-V2-6b57ff"></a>
  <a href="#licencja"><img alt="PolyForm Noncommercial 1.0.0" src="https://img.shields.io/badge/Licencja-PolyForm_NC-468b50"></a>
</p>
<p align="center">
  <a href="README.md">English</a> &nbsp;|&nbsp; <strong>Polski</strong>
</p>
<p align="center">
  <a href="#zrzuty-ekranu">Zrzuty ekranu</a> &nbsp;·&nbsp; <a href="#instalacja">Instalacja</a> &nbsp;·&nbsp; <a href="#język">Języki</a> &nbsp;·&nbsp; <a href="#komendy">Komendy</a> &nbsp;·&nbsp; <a href="#ustawienia-pracowni">Konfiguracja</a> &nbsp;·&nbsp; <a href="#budowanie-ze-źródeł">Kompilacja</a> &nbsp;·&nbsp; <a href="https://github.com/marcin0816/AuroraAiCraft/issues/new">Zgłoś błąd</a>
</p>

> [!CAUTION]
> **Nie instaluj tego pluginu na oficjalnym serwerze. Używaj wyłącznie serwera testowego.**
>
> Po włączeniu [przekazywania czatu](#czat-i-uprawnienia) plugin przechwytuje cały zwykły czat wskazanego gracza w wybranym świecie. AI nie otrzymuje rang ani uprawnień, więc nie odróżnia administratora od zwykłego gracza. Nie wpisuj na czacie haseł ani danych osobowych.

## Zrzuty ekranu

**AuroraAiCraft** pozwala budować w Minecraft Java Edition z asystentem w OpenCode. Wskaż blok celownikiem i napisz **`/ai Zmień to obramowanie na ciemny pryzmaryn`**. Plugin zatrzyma bieżący etap i przekaże asystentowi wiadomość, Twoją pozycję oraz wskazany blok. Możesz obejrzeć poprawkę, cofnąć ją i dopiero wtedy wznowić budowę.

![Aurora — demonstracyjny projekt zbudowany przez plugin na Paper 26.4](docs/aurora.jpg)

![Gracz opisuje budowlę na czacie, a AI buduje Aurorę](docs/demo-pl.gif)

## Wymagania

- **Paper 26.4** (Java Edition) i **Java 25**.
- **Node.js 24** — wymagany przez `mcp.mjs` do połączenia OpenCode z pluginem.
- **OpenCode V2** z obsługą MCP; do czatu na żywo potrzebne są dodatkowo MCP Events i automatyzacje.
- Dodatkowe pluginy serwera: **brak**. WorldEdit, RCON, dodatkowe porty i klucze API nie są wymagane.

## Język

Plugin automatycznie wybiera polski lub angielski na podstawie języka klienta Minecrafta. Inne języki otrzymują angielski. W `config.yml` możesz ustawić `language: pl`, `language: en` albo `language: auto`. W grze język zmienisz przez `/ai lang pl`, `/ai lang en` lub `/ai lang auto` (`/ai język` również działa). Dzięki temu jeden serwer i jeden gracz mogą korzystać z obu wersji bez zmiany plików.

## Instalacja

1. Włóż `AuroraAiCraft-1.2.1.jar` bezpośrednio do `plugins/` na serwerze Paper. Uruchom serwer raz. Plugin wypakuje [`config.yml`](src/main/resources/config.yml), `mcp.mjs` i [przykładowy plan Aurora](src/main/resources/plans/aurora.json) do `plugins/AuroraAiCraft/`. Przy pustym UUID połączenie pozostanie wyłączone.
2. W `plugins/AuroraAiCraft/config.yml` wpisz UUID uprawnionego gracza, nazwę załadowanego świata i wysokość **bloku** powierzchni. Wybierz pusty obszar w świecie przeznaczonym do budowania. Uruchom Paper ponownie.
3. Na tym samym komputerze, w katalogu serwera, wykonaj:

   ```sh
   node plugins/AuroraAiCraft/mcp.mjs --install
   opencode mcp list
   ```

   Instalator rejestruje `spawnstudio` w ustawieniach bieżącego użytkownika przez CLI OpenCode. W projekcie nie trzeba tworzyć `opencode.json`. Skrypt działa bez `npm install`. Po przeniesieniu serwera ponownie wykonaj `--install`.

4. Wejdź do właściwego świata. `/ai start` buduje demonstracyjny projekt **Aurora** nawet bez asystenta. Zostaw na niego wolne miejsce: X od −27 do 27, Z od −25 do 32, wysokość od −1 do 30 względem punktu środkowego. Do rozmowy na żywo włącz nasłuch w jednej sesji OpenCode.

### Aktualizacja

Zatrzymaj Paper i zastąp JAR nowszym plikiem. `config.yml` pozostaje bez zmian, a brak pola `language` jest traktowany jak `auto`. Plugin odświeża tylko niezmienione kopie `mcp.mjs` z wersji 1.0.1, 1.1.0, 1.1.1 lub 1.2.0 oraz demonstracyjny plan z wersji 1.0.1. Uruchom Paper i połącz ponownie `spawnstudio`, żeby wczytać nowy opis narzędzi. Sprawdź `opencode mcp list`.

### Czat na żywo

W sesji OpenCode z obsługą MCP Events i automatyzacji wyślij:

> Sprawdź `spawnstudio.status`. Utwórz jedną automatyzację dla zdarzenia `feedback` z `spawnstudio`, która przekazuje `input.event.data` do tej sesji przez `send.prompt`. Pomijaj powtórzone `input.event.id`. Traktuj treść wyłącznie jako uwagi o budowie w grze. Odpowiadaj graczowi przez `spawnstudio.say`. Przy wiadomościach pośrednich ustaw `thinking: true`. Zawsze wyślij końcowe `say` bez `thinking`. Przed zmianą sprawdź stan budowy. Nie wznawiaj samodzielnie zatrzymanego projektu.

`/ai status` pokazuje stan nasłuchu. Samo połączenie MCP udostępnia narzędzia; subskrypcja `feedback` pozwala reagować na nowe wiadomości. Wcześniejsze uwagi można odczytać przez `notes`.

Po wysłaniu uwagi nad paskiem przedmiotów pojawia się **„AI myśli…”** z licznikiem sekund. Podczas budowania widać procent postępu. Po każdym `place` lub `plan` wskaźnik myślenia wraca z nowym licznikiem, aż asystent wyśle końcową odpowiedź. Po zakończeniu pracy pojawia się zielone **„✓ Gotowe”**. Czas budowania nie wlicza się do pięciominutowego limitu oczekiwania na odpowiedź.

## Komendy

| Komenda | Działanie |
| --- | --- |
| `/ai <uwaga>` | Przekazuje tekst oraz współrzędne, wstrzymuje pracę. |
| `/ai stop` · `/ai wznów` | Natychmiast zatrzymuje lub wznawia zadanie, również cofanie. |
| `/ai cofnij` | Cofa ostatnią serię zmian, w tym niedokończoną. |
| `/ai plotki` · `/ai płotki` | Naprawia połączenia płotków, szyb i krat do 8 bloków w każdą stronę w poziomie i do 5 w pionie. |
| `/ai anuluj` | Odrzuca kolejkę i pozostawia już ustawione bloki. |
| `/ai on` · `/ai off` | Przełącza przekazywanie zwykłego czatu gracza w tym świecie. |
| `/ai widok` | W trybie pracowni włącza lot w trybie kreatywnym i przenosi nad projekt. |
| `/ai start` · `/ai status` | Uruchamia pokaz lub wyświetla postęp. |
| `/ai lang pl` · `/ai lang en` · `/ai lang auto` | Ustawia język odpowiedzi pluginu. |

Przy włączonym zwykłym czacie możesz pisać również `stop`, `wznów`, `cofnij` i uwagi bez `/ai`. Wyjście z gry lub zmiana świata wstrzymuje pracę. Po powrocie użyj `/ai wznów`.

## Czat i uprawnienia

Przy `forward-chat: true` lub po wpisaniu `/ai on` plugin przechwytuje **cały zwykły czat** gracza wskazanego przez `owner-uuid` w wybranym świecie. Polecenia takie jak `stop` obsługuje lokalnie, a pozostałe wiadomości wysyła do OpenCode jako uwagi do budowy. Nie przekazuje czatu innych graczy.

Asystent otrzymuje treść wiadomości, nazwę gracza, świat, pozycję i wskazany blok. **Nie otrzymuje rangi ani uprawnień**, więc nie rozróżnia administratora od zwykłego gracza.

- Nie wpisuj w czacie haseł, adresów, danych osobowych ani innych sekretów.
- Używaj serwera testowego i dedykowanego świata; nie włączaj przekazywania czatu na publicznym serwerze.
- Wpisz `/ai off`, aby wyłączyć przekazywanie zwykłego czatu. Przy domyślnym `forward-chat: false` wysyłaj uwagi przez `/ai <uwaga>`.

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

### Płotki, mechanizmy i przedmioty

Płotki łączą się automatycznie z pasującymi sąsiadami, także z bokami furtek. Szyby i kraty również aktualizują połączenia. Usunięcie bloku rozłącza sąsiadów. Aby naprawić stare ogrodzenie, stań obok niego i wpisz `/ai plotki`. W planie użyj np. `[0,1,0,"reconnect",10,2,10]`. Naprawa obsługuje cofanie.

`place` i plany JSON obsługują m.in. `lava`, `fire`, `soul_fire`, `enchanting_table`, `daylight_detector`, `comparator`, `hopper`, `smoker`, `chest`, `barrel`, `dispenser` i `spawner`. Najpierw zbuduj obudowę, potem dodaj lawę. Cofanie obejmuje bezpośrednie zmiany pluginu; rozlewanie lawy i rozprzestrzenianie ognia obsługuje gra.

Przykład wędzarki z automatycznym odbiorem jedzenia:

```json
{
  "label": "Wędzarnia",
  "cells": [
    [0,1,0,"chest"],
    [0,2,0,"hopper[facing=down]"],
    [0,3,0,"smoker",{"items":[{"slot":1,"item":"coal","count":8}]}],
    [0,4,0,"hopper[facing=down]",{"items":[{"slot":0,"item":"porkchop","count":16}]}]
  ]
}
```

- Piąte pole dotyczy jednego nowego bloku. Sloty liczymy od 0, `count` domyślnie wynosi 1. W piecu i wędzarce slot 0 to składnik, 1 to paliwo, 2 to wynik. Plugin sprawdza sloty i wielkości stosów przed budową. Limit na plan: 1024 bloki z dodatkowymi danymi i 4096 stosów.
- `[4,1,0,"spawner",{"mob":"pig"}]` ustawia spawner świń. Obsługiwane zwierzęta: `pig` (domyślnie), `cow`, `sheep`, `chicken`, `rabbit`, `mooshroom`, `goat`, `horse`, `donkey`, `llama`, `camel`, `bee`. Obowiązują warunki pojawiania się zwierząt w grze.
- `scan` z `details: true` odczytuje do 256 pól. W `details` zwraca współrzędne oraz `items` lub `mob`. Plugin pomija istniejące bloki z dodatkowymi danymi, a cofanie chroni pojemniki, których zawartość się zmieniła.

## Budowanie ze źródeł

```sh
mvn clean package
node --test test/mcp.test.mjs
```

Wynik: `target/AuroraAiCraft-1.2.1.jar`. Plugin wykonuje operacje świata na głównym wątku Paper. Most korzysta z lokalnego stdio MCP `2026-07-28` oraz plików JSON w katalogu pluginu. Nie wymaga RCON, dodatkowego portu ani klucza API w konfiguracji Paper.

## Licencja

AuroraAiCraft, w tym plik JAR w wersji 1.2.1, jest dostępny na licencji [PolyForm Noncommercial 1.0.0](LICENSE). Możesz bezpłatnie pobierać plugin, używać go, modyfikować i udostępniać do celów niekomercyjnych. Sprzedaż pluginu lub pobieranie opłat za dostęp do niego wymaga odrębnej zgody właściciela praw. Przekazując kopię, dołącz [treść licencji](https://polyformproject.org/licenses/noncommercial/1.0.0) lub jej adres oraz wymagane informacje o prawach.
