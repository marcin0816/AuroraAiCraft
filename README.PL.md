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
  <a href="#wymagania"><img alt="Paper 26.4.1" src="https://img.shields.io/badge/Paper-26.4.1-0b859f"></a>
  <a href="#wymagania"><img alt="Kod bajtowy: Java 25" src="https://img.shields.io/badge/Bytecode-Java_25-7065c2"></a>
  <a href="#wymagania"><img alt="Node.js 22.22.1 / 24" src="https://img.shields.io/badge/Node.js-22.22.1%20%2F%2024-3c873a"></a>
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

Poniższa instrukcja dotyczy **1.3.0 ze źródeł**. Pobierany powyżej [1.2.1 ma własną instrukcję](https://github.com/marcin0816/AuroraAiCraft/blob/v1.2.1/README.PL.md).

## Wymagania

- **Paper 26.4.1** (Java Edition) i **Java 25**.
- **Node.js 22.22.1 lub 24** dla `mcp.mjs`. Pakiety npm nie są potrzebne.
- **OpenCode V2** z obsługą MCP; do czatu na żywo potrzebne są dodatkowo MCP Events i automatyzacje.
- Dodatkowe pluginy serwera: **brak**. WorldEdit, RCON, dodatkowe porty i klucze API nie są wymagane.

## Język

Plugin automatycznie wybiera polski lub angielski na podstawie języka klienta Minecrafta. Inne języki otrzymują angielski. W `config.yml` możesz ustawić `language: pl`, `language: en` albo `language: auto`. W grze język zmienisz przez `/ai lang pl`, `/ai lang en` lub `/ai lang auto` (`/ai język` również działa). Dzięki temu jeden serwer i jeden gracz mogą korzystać z obu wersji bez zmiany plików.

## Instalacja

1. Włóż `AuroraAiCraft-1.3.0.jar` bezpośrednio do `plugins/`. Uruchom Paper raz, aby wypakować [`config.yml`](src/main/resources/config.yml), `mcp.mjs` i [demko](src/main/resources/plans/aurora.json) do `plugins/AuroraAiCraft/`. Puste `owner-uuid` wyłącza plugin.
2. Ustaw UUID właściciela, ogranicz `allowed-worlds` do światów testowych i wpisz wysokość **bloku** powierzchni. Uruchom Paper ponownie. `world: auto` poczeka na właściciela; nazwa świata blokuje pracownię w tym świecie.
3. Uruchom kreator na komputerze z OpenCode. Dla lokalnego serwera wykonaj z katalogu serwera:

   ```sh
   node plugins/AuroraAiCraft/mcp.mjs --install
   node plugins/AuroraAiCraft/mcp.mjs --check
   opencode mcp list
   ```

   Kreator najpierw sprawdza rzeczywiste połączenie z Paper, dopiero potem zapisuje profil. Dla serwerów zdalnych skopiuj `mcp.mjs` do stabilnego miejsca na komputerze OpenCode i zobacz [profile połączeń](#profile-połączeń).

4. Wejdź do dozwolonego świata. `/ai start` buduje demko **Aurora** również bez asystenta. Zostaw miejsce: X −27…27, Z −25…32, wysokość −1…30 względem środka. Do czatu na żywo włącz nasłuch w jednej sesji OpenCode.

### Aktualizacja

1. Dokończ lub anuluj bieżące prace, wstrzymaj automatyzację, zatrzymaj Paper i zrób kopię światów, JAR-a, katalogu pluginu oraz osobnego skryptu SSH. W `plugins/` zostaw tylko nowy JAR.
2. Zachowaj `config.yml` i `plans/`. Nazwany świat zachowuje pierwotne współrzędne i tryb stały. `auto` włącz świadomie. Paper odświeża znane, niezmienione kopie `mcp.mjs` do wersji 1.2.1. Własne zmiany mostu scal ręcznie.
3. Zaktualizuj **każdą samodzielną kopię** `mcp.mjs`, także tę wołaną przez wymuszoną komendę NAS. Zachowaj ograniczenia SSH. Uruchom Paper. Wykonaj `--install` i `--check` nowym mostem, a potem połącz `spawnstudio` ponownie. Obie wersje muszą być `1.3.0`.
4. W tej samej subskrypcji zamień starą akcję na poniższy szablon. Wznów ją i uruchom `/ai doctor`. Przy cofaniu zatrzymaj Paper i przywróć pasujący zestaw: JAR, skrypty, profil i automatyzację.

### Czat na żywo

W sesji OpenCode z obsługą MCP Events i automatyzacji wyślij:

> Sprawdź `spawnstudio.status`. Użyj dokładnie jednej automatyzacji zdarzeniowej dla serwera `spawnstudio` i zdarzenia `feedback`, bez terminu wygaśnięcia. Jako treść akcji `code` wstaw zawartość [`automation/feedback.js`](automation/feedback.js), kierując wynik do tej sesji. Jeśli automatyzacja istnieje, zaktualizuj jej akcję. Zachowaj ostatnie przetworzone ID dla tego serwera. Usuń każdy sztywny filtr świata lub środka.

`/ai doctor` podaje profil, identyfikator serwera, obie wersje, świat, środek, wiek sygnału, nasłuch i wiek ostatniej odpowiedzi. Przy aktywnej subskrypcji wysyła jednorazowy test do asystenta. Dopasowana odpowiedź `doctor` w ciągu 60 s potwierdza drogę w obie strony. Test nie zmienia bloków, zadań ani cofania. Połączenie MCP może istnieć bez aktywnego nasłuchu. Sygnały wygasają po 25 s.

Po reconnect kursor klienta ma pierwszeństwo przed `feedback-cursor.json`. Akcja sprawdza `status`, pozycję i `notes`, pomija duplikaty oraz zgłoszenia starsze niż dwie minuty i porównuje serwer, gracza, UUID świata, środek, `boot` i `revision`. Do wszystkich narzędzi poza `status`, `notes` i `check` przekaż zweryfikowane `guard`. Po udanej zmianie użyj zwróconego `guard` w następnym kroku. Przy niezgodności albo limicie czasu sprawdź stan od nowa. Nigdy nie odtwarzaj budowy automatycznie.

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
| `/ai doctor` | Testuje połączenie, subskrypcję i odpowiedź asystenta. |
| `/ai zatwierdź` · `/ai odrzuć` | Przyjmuje lub odrzuca prywatny podgląd. |
| `/ai lang pl` · `/ai lang en` · `/ai lang auto` | Ustawia język odpowiedzi pluginu. |

Przy włączonym zwykłym czacie możesz pisać również `stop`, `wznów`, `cofnij` i uwagi bez `/ai`. Wyjście z gry lub zmiana świata wstrzymuje pracę. Po powrocie użyj `/ai wznów`.

## Czat i uprawnienia

Przy `forward-chat: true` lub po wpisaniu `/ai on` plugin przechwytuje **cały zwykły czat** gracza wskazanego przez `owner-uuid` w jego bieżącym dozwolonym świecie. Polecenia takie jak `stop` obsługuje lokalnie, a pozostałe wiadomości wysyła do OpenCode jako uwagi do budowy. Nie przekazuje czatu innych graczy.

Asystent otrzymuje treść wiadomości, nazwę i UUID gracza, nazwę i UUID świata, pozycję, wskazany blok oraz kontekst żądania. **Nie otrzymuje rangi ani uprawnień**, więc nie rozróżnia administratora od zwykłego gracza.

- Nie wpisuj w czacie haseł, adresów, danych osobowych ani innych sekretów.
- Używaj serwera testowego i dedykowanego świata; nie włączaj przekazywania czatu na publicznym serwerze.
- Wpisz `/ai off`, aby wyłączyć przekazywanie zwykłego czatu. Przy domyślnym `forward-chat: false` wysyłaj uwagi przez `/ai <uwaga>`.

## Ustawienia pracowni

```yaml
language: auto         # auto | pl | en
owner-uuid: ''        # UUID jednego gracza z serwera online-mode
world: auto           # albo stała nazwa świata
allowed-worlds: []    # pusta lista zezwala na światy wybrane przez world
world-origins: {}     # przykład: {island: [120, 71, -40]}
center-x: 0
center-z: 0
floor-y: 63           # Y bloku powierzchni, nie stóp gracza
blocks-per-tick: 12   # 1–150 pól na tick
forward-chat: false   # domyślnie tylko /ai
studio-mode: false
```

`auto` sprawdza rzeczywisty świat właściciela przy wejściu, zmianie świata i `/ai`. Każdy wczytany świat ma własny środek, kolejkę i sześć wpisów cofania w pamięci. Wyjście wstrzymuje budowę i cofanie. Po powrocie użyj `/ai wznów`. Wyładowanie świata lub restart czyści kolejkę i cofanie. `center-x`, `floor-y`, `center-z` działają jako domyślne, chyba że `world-origins` je nadpisze. Stare plany zachowują względne współrzędne.

`studio-mode: true` dotyczy wyłącznie stałego świata kreatywnego: pogodny dzień, zatrzymany czas, pogoda, ticki losowe i naturalne moby, plus punkt widokowy przy pierwszym wejściu. W trybie auto jest ignorowany. Użyj `online-mode=true`; testy offline wymagają `127.0.0.1`. Katalogi `events/`, `server-id` i `feedback-cursor.json` trzymaj prywatnie. Przy klonowaniu serwera nadaj klonowi świeżą tożsamość i pustą skrzynkę przed podłączeniem.

### Profile połączeń

```sh
node mcp.mjs --install --mode local --dir /srv/paper/plugins/AuroraAiCraft
node mcp.mjs --install --mode ssh --host paper-nas --dir /srv/paper/plugins/AuroraAiCraft --node /usr/bin/node --script /opt/aurora/mcp.mjs --forced
node mcp.mjs --install --mode docker --container paper --dir /data/plugins/AuroraAiCraft
node mcp.mjs --check
```

Wybierz **jedną** instalację. `--dry-run` pokazuje wybór bez łączenia i zapisywania. Wykrywanie lokalne sprawdza katalog skryptu, katalog roboczy i pobliskie katalogi serwerów. Przy kilku trafieniach wymagany jest wybór. `--dir` nadpisuje wykrywanie. `--check` używa zapisanego profilu i weryfikuje identyfikator serwera oraz odpowiedź Paper. Brak serwera albo sprzeczne `STUDIO_DIR` zatrzymuje sprawdzenie. Aby zmienić serwer, wykonaj ponownie `--install`.

Profil trafia do `$XDG_CONFIG_HOME/auroraaicraft/spawnstudio.json` (domyślnie `~/.config/auroraaicraft/`). Instalator tworzy kopię zapasową JSON-a użytkownika OpenCode i ustawia `mcp.servers.spawnstudio` na `type: local`, stały `cwd`, `pool: true` i protokół `2026-07-28`. Przy JSONC z komentarzami lub kilku plikach scal wydrukowany wpis ręcznie. Profile i poświadczenia trzymaj poza repozytorium.

SSH używa aliasu OpenSSH, `-T`, ścisłej weryfikacji hosta, klucza bez haseł w trybie wsadowym, wyłączonego forwardingu i keepalive. Najpierw zweryfikuj odcisk hosta. `IdentityFile` albo `--key` przyjmują **ścieżkę**; `--ssh-config` wybiera osobny plik konfiguracji OpenSSH. Na serwerze zachowaj `from=`, `restrict` i wymuszoną komendę. Z `--forced` SSH wysyła `aurora-mcp`; serwer ustawia `STUDIO_DIR` i uruchamia własny skrypt Node. Lokalny skrypt przed przekazaniem MCP sprawdza tożsamość zdalną. SSH działa też przez VPN. Dla `docker` / `podman` użyj `exec -i` bez TTY. Most uruchamiaj obok skrzynki, z dostępem do plików współdzielonym z Paper. Unikaj SMB dla JSON-ów na żywo. Nie trzeba RCON, HTTP ani dodatkowego portu.

### Hologramy, podgląd i wysyłka planów

```json
{"label":"Pracownia","holograms":[{"id":"pracownia","x":0.5,"y":3.2,"z":-2.5,"lines":["Pracownia","Narzędzia"],"color":"#FFD970","scale":1.2,"shadow":true,"background":"#40000000","billboard":"center","range":48}]}
```

Użyj `holograms` na najwyższym poziomie samodzielnie lub obok `cells` / `sections`. MCP `holo` przyjmuje `action: upsert` z polami jak wyżej, `list` albo `remove` z `id`. ID: 1–48 małych liter, cyfr, `_` lub `-`. Limit: 64 napisy na świat i plan; 1–8 linii zwykłego tekstu po maksymalnie 96 jednostek UTF-16. Współrzędne są względne i mogą być ułamkowe. Skala: 0.25–4; zasięg: 1–128 bloków; obrót: `center`, `vertical`, `horizontal` lub `fixed`. Kolory: `#RRGGBB`, tło: `#AARRGGBB`. Adventure renderuje tekst dosłownie. Natywne `TextDisplay` używają UUID świata i ID napisu; indeks w PDC świata odtwarza je po restarcie lub wczytaniu chunka. Powtórzony identyczny `upsert` nie dokłada cofania. Mieszany plan ma wspólny krok cofania.

`preview` przyjmuje zapisany `name` albo wbudowany `label` z `cells` i/lub `holograms`. Obrys i tymczasowe napisy widzi tylko właściciel. Raport obejmuje do 32 768 operacji w wczytanych chunkach, liczbę zajętych pól i pierwsze 20 kolizji. `suggest: true` proponuje etykiety dla pojedynczych stołów zaklęć i beczek. Buduje wyłącznie po `/ai zatwierdź` w ciągu 60 s. Przed publikacją sprawdź komendy jako zwykły gracz. Granica z wełny sama nie dowodzi ochrony PvP.

`upload` przyjmuje nowy `name` planu, UTF-8 w `data` i bajtowy `offset` (start od 0, dalej wartość zwróconą). W ostatniej części podaj małe SHA-256 całego pliku jako `sha256`. Limity: 65 536 bajtów na część, 2048 części, 8 000 000 bajtów łącznie. Pozostań w tym samym połączeniu i `guard`. Zweryfikowany JSON trafia do `plans/` atomowo na systemie z twardymi dowiązaniami. Istniejące plany są chronione. Paper waliduje treść przed `preview` lub `plan`.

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

Wynik: `target/AuroraAiCraft-1.3.0.jar`. Wszystkie operacje świata działają na głównym wątku Paper.

## Licencja

AuroraAiCraft, w tym JAR 1.2.1, jest dostępny na licencji [PolyForm Noncommercial 1.0.0](LICENSE). Możesz bezpłatnie pobierać plugin, używać go, modyfikować i udostępniać do celów niekomercyjnych. Sprzedaż pluginu lub pobieranie opłat za dostęp do niego wymaga odrębnej zgody właściciela praw. Przekazując kopię, dołącz [treść licencji](https://polyformproject.org/licenses/noncommercial/1.0.0) lub jej adres oraz wymagane informacje o prawach.
