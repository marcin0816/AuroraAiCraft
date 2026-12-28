<p align="center"><img src="docs/logo.webp" width="180" alt="AuroraAiCraft"></p>

<h1 align="center">AuroraAiCraft</h1>

<p align="center">
  <strong><a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.3.3/AuroraAiCraft-1.3.3.jar">Pobierz JAR 1.3.3</a></strong> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.3.3/AuroraAiCraft-1.3.3.zip">Pakiet ZIP</a> &nbsp;|&nbsp;
  <a href="#instalacja">Jak zacząć</a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md">Co nowego</a> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.2.1/AuroraAiCraft-1.2.1.jar">Starszy JAR (1.2.1)</a>
</p>
<p align="center">
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/latest"><img alt="Najnowsze wydanie" src="https://img.shields.io/github/v/release/marcin0816/AuroraAiCraft?label=wersja&amp;color=038aba"></a>
  <a href="#wymagania"><img alt="Paper 1.21.4–26.x" src="https://img.shields.io/badge/Paper-1.21.4%20%E2%80%93%2026.x-0b859f"></a>
  <a href="#wymagania"><img alt="Kod bajtowy: Java 21" src="https://img.shields.io/badge/Bytecode-Java_21-7065c2"></a>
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

Do instalacji na serwerze wystarczy **JAR 1.3.3**. Pakiet ZIP zawiera też `mcp.mjs`, `automation/feedback.js`, przykładową konfigurację i instrukcje po polsku i angielsku. [Opis wydania i sumy SHA-256](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.3.3).

## Wymagania

- **Paper dla Minecraft Java Edition**: od **1.21.4** do **1.21.11** na Javie **21** lub **26.x** na Javie **25**. Jeden JAR dla obu serii. Sprawdzono 1.21.4, 1.21.11, 26.1.2, 26.2, 26.3 i 26.4.1. [Katalog Paper](https://fill.papermc.io/v3/projects/paper) przechodzi z 1.21 do 26.1; nie było serii 1.24.x.
- **Node.js 22.22.1 lub 24** dla `mcp.mjs`. Pakiety npm nie są potrzebne.
- **OpenCode V2** z obsługą MCP; do czatu na żywo potrzebne są dodatkowo MCP Events i automatyzacje.
- W trybie online nie są wymagane dodatkowe pluginy. Przy `online-mode=false` poza `127.0.0.1` wymagane są AuthMe z API v3 i `require-authme: true`.

## Język

Plugin automatycznie wybiera polski lub angielski na podstawie języka klienta Minecrafta. Inne języki otrzymują angielski. W `config.yml` możesz ustawić `language: pl`, `language: en` albo `language: auto`. W grze język zmienisz przez `/ai lang pl`, `/ai lang en` lub `/ai lang auto` (`/ai język` również działa). Dzięki temu jeden serwer i jeden gracz mogą korzystać z obu wersji bez zmiany plików.

## Instalacja

1. Zatrzymaj Paper, włóż `AuroraAiCraft-1.3.3.jar` do `plugins/` i uruchom serwer. W `plugins/AuroraAiCraft/` pojawią się [`config.yml`](src/main/resources/config.yml), `mcp.mjs`, `automation/feedback.js` i [plan demonstracyjny](src/main/resources/plans/aurora.json). Przy pustym `owner-uuid` plugin się wyłączy. To normalne przy pierwszym starcie.
2. Zaloguj się na serwer z `online-mode=true` lub skonfiguruj AuthMe zgodnie z opisem poniżej. Odczytaj UUID swojego nicku z `usercache.json` w katalogu Paper. Po zatrzymaniu serwera wpisz go w `owner-uuid`. Ustaw `world` na nazwę świata testowego albo wybierz `auto` i ogranicz `allowed-worlds`. W `floor-y` podaj wysokość **bloku** gruntu. [Przykład konfiguracji](#ustawienia-pracowni).
3. Uruchom Paper ponownie. W konsoli szukaj `Pracownia gotowa` lub `Studio ready`. W grze sprawdź `/ai status`. Opcjonalne `/ai start` buduje Aurorę także bez AI. Zostaw wolne X −27…27, Z −25…32, Y −1…30 względem środka.
4. Wybierz [instalację lokalną](#lokalnie) albo [SSH](#przez-ssh). Polecenia `node` poniżej wykonaj **na komputerze z OpenCode**. Potem włącz [czat na żywo](#czat-na-żywo).

### Lokalnie

Uruchom w katalogu serwera, na koncie z dostępem do plików Paper:

```sh
node plugins/AuroraAiCraft/mcp.mjs --install --local --dir .
node plugins/AuroraAiCraft/mcp.mjs --check
opencode mcp list
```

`--dir` przyjmuje katalog Paper lub pluginu, także ścieżkę w cudzysłowie, np. `"D:\Gry\Serwer testowy"`. Samo `--install` otwiera kreator. `--help` podaje dostępne opcje.

### Przez SSH

1. Na NAS-ie sprawdź `node --version`. Most musi czytać i zapisywać skrzynkę tego samego Paper. Przy oddzielnym koncie systemowym `minecraft` uruchamiaj Node jako `minecraft`, np. przez istniejącą usługę z prywatnym gniazdem Unix. Zachowaj blokadę logowania na to konto.
2. Skopiuj `mcp.mjs` i `automation/feedback.js` z tej samej wersji do stałego katalogu na komputerze OpenCode. Zachowaj podkatalog `automation`. Użyj kopii ze źródeł albo konta do przesyłania plików. Klucz ograniczony do MCP nie obsługuje `scp`.
3. W `~/.ssh/config` (Windows: `%USERPROFILE%\.ssh\config`) ustaw alias. Wstaw własne dane. Zweryfikuj odcisk hosta z administratorem i zapisz go w `known_hosts` przed instalacją.

   ```sshconfig
   Host paper-nas
       HostName nas.example.org
       User studio
       IdentityFile ~/.ssh/aurora-studio-ed25519
       IdentitiesOnly yes
   ```

4. **Klucz z wymuszoną komendą**: alias ma przyjmować `aurora-mcp` i uruchamiać most dla podanego katalogu. Z katalogu lokalnej kopii wykonaj:

   ```sh
   node mcp.mjs --install --ssh paper-nas --dir /srv/paper/plugins/AuroraAiCraft
   node mcp.mjs --check
   opencode mcp list
   ```

   **Zwykły SSH** z dostępem do powłoki i skrzynki: zamiast pierwszego polecenia użyj `node mcp.mjs --install --mode ssh --host paper-nas --dir /srv/paper/plugins/AuroraAiCraft --node /usr/bin/node`. W kreatorze wybierz `no` dla wymuszonej komendy. Szczegóły: [profile połączeń](#profile-połączeń).

**Wynik dla obu trybów:** `--check` powinien zwrócić `live: true`, zgodne `bridge` i `plugin` (`1.3.3`) oraz poprawny `serverId`. `opencode mcp list` powinno pokazać połączony `spawnstudio`. `listener: false` jest normalne przed włączeniem czatu. Przy `world: auto` współrzędne pojawią się po wejściu właściciela. Przy błędzie sprawdź `plugin: on`, UUID, log Paper, ścieżkę i uprawnienia. `--dry-run` dodane do instalacji pokaże wybór bez zapisu i łączenia.

<details>
<summary>Pierwsza konfiguracja klucza ograniczonego do MCP na Linuksie</summary>

Na komputerze OpenCode utwórz oddzielny klucz: `ssh-keygen -t ed25519 -f ~/.ssh/aurora-studio-ed25519`. Użyj nowej nazwy, jeśli plik istnieje. Klucz chroniony hasłem wczytaj do `ssh-agent`. Przekaż administratorowi wyłącznie zawartość `.pub`.

Przykład dla zwykłego, nieuprzywilejowanego konta SSH `studio`, które uruchamia też Paper. Administrator dopisuje **jeden wiersz** do `~studio/.ssh/authorized_keys`, zastępując przykładowy adres IP komputera, ścieżki, UUID z `server-id` i klucz publiczny:

```text
from="192.0.2.10",restrict,command="/usr/bin/env STUDIO_DIR=/srv/paper/plugins/AuroraAiCraft /usr/bin/node /srv/paper/plugins/AuroraAiCraft/mcp.mjs --profile ssh --server-id UUID_SERWERA" ssh-ed25519 KLUCZ_PUBLICZNY
```

Katalog `.ssh` powinien mieć tryb `0700`, plik `authorized_keys` `0600`. Przy oddzielnym koncie `minecraft` bez logowania pozostaw wymuszoną komendę po stronie konta SSH, np. `command="/usr/bin/nc -U /run/aurora-mcp.sock"` dla już skonfigurowanego prywatnego gniazda systemd. W takim układzie `STUDIO_DIR`, `--profile ssh` i `--server-id` ustawia usługa uruchamiająca Node. Zadbaj, by konto SSH miało dostęp tylko do właściwego gniazda i nie mogło zmieniać usługi.

</details>

### Aktualizacja

1. Dokończ lub anuluj bieżące prace, wstrzymaj automatyzację, zatrzymaj Paper i zrób kopię światów, JAR-a, katalogu pluginu oraz osobnego skryptu SSH. W `plugins/` zostaw tylko nowy JAR.
2. Zachowaj `config.yml`, `plans/`, `server-id` i `feedback-cursor.json`. Istniejące ustawienia pozostają bez zmian. Bez nowych kluczy obowiązują `plugin: on` oraz obszar 257×257. Aby wybrać 200×200 na stałe, dodaj `build-size: 200`. Przy starcie plugin aktualizuje rozpoznane, niezmienione kopie `mcp.mjs` do 1.3.1 włącznie. Własne zmiany scal ręcznie.
3. Zaktualizuj **każdą samodzielną kopię** `mcp.mjs`, także tę wołaną przez wymuszoną komendę NAS. Pliki tylko do odczytu podmień z konta administracyjnego, zachowując właściciela, grupę i ograniczenia SSH. Uruchom Paper. Wykonaj `--install` i `--check` nowym mostem, a potem połącz `spawnstudio` ponownie. Obie wersje muszą być `1.3.3`.
4. W tej samej subskrypcji zamień starą akcję na poniższy szablon. Wznów ją i uruchom `/ai doctor`. Przy cofaniu zatrzymaj Paper i przywróć pasujący zestaw: JAR, skrypty, profil i automatyzację.

### Czat na żywo

Opcjonalna naprawa po ponownym połączeniu przez wymuszone SSH: obok lokalnego `spawnstudio.json` utwórz `feedback-recovery.json` z polami `cli` (pełna ścieżka do programu OpenCode), `directory` (katalog projektu), `automation` (ID automatyzacji), `session` (ID sesji) i `serverId`. Po 5 s od startu mostu skrypt sprawdza przez eksperymentalne API OpenCode, czy ten nasłuch został wstrzymany z błędem `The MCP server was removed or disabled.`. Wznawia go tylko przy połączonym `spawnstudio`. Ręczne wywołanie tej samej kontroli: `node mcp.mjs --recover-feedback`. Usunięcie pliku naprawy wyłącza tę funkcję.

W sesji OpenCode z obsługą MCP Events i automatyzacji wyślij:

> Sprawdź `spawnstudio.status`. Użyj dokładnie jednej automatyzacji zdarzeniowej dla serwera `spawnstudio` i zdarzenia `feedback`, bez terminu wygaśnięcia. Jako treść akcji `code` wstaw zawartość [`automation/feedback.js`](automation/feedback.js), kierując wynik do tej sesji. Jeśli automatyzacja istnieje, zaktualizuj jej akcję. Zachowaj ostatnie przetworzone ID dla tego serwera. Usuń każdy sztywny filtr świata lub środka.

Wersja 1.3.3 wymaga akcji z `claim`. Podmień również stare akcje zapisane w OpenCode lub wstrzymaj je w innych projektach. Przy pierwszym wspólnym, aktualnym zdarzeniu Paper przyznaje obsługę jednemu nasłuchowi. Drugi nasłuch 1.3.3 automatycznie kończy pracę (`done: true`), a historia zostaje. Powtórka tego samego nasłuchu, stara wiadomość i `--check` nie wyłączają działającej subskrypcji.

`/ai doctor` podaje profil, identyfikator serwera, obie wersje, świat, środek, wiek sygnału, nasłuch i wiek ostatniej odpowiedzi. Przy aktywnej subskrypcji wysyła jednorazowy test do asystenta. Dopasowana odpowiedź `doctor` w ciągu 60 s potwierdza drogę w obie strony. Test nie zmienia bloków, zadań ani cofania. Połączenie MCP może istnieć bez aktywnego nasłuchu. Sygnały wygasają po 25 s.

Po reconnect kursor klienta ma pierwszeństwo przed `feedback-cursor.json`. Akcja sprawdza `status`, pozycję i `notes`, pomija duplikaty oraz zgłoszenia starsze niż pięć minut i porównuje serwer, gracza, UUID świata, środek, `boot` i `revision`. Do wszystkich narzędzi poza `status`, `notes` i `check` przekaż zweryfikowane `guard`. Po udanej zmianie użyj zwróconego `guard` w następnym kroku. Odczyt `scan` i odpowiedź `say` akceptują też starszy `revision` z tego samego `boot`, więc nowa wiadomość gracza nie kasuje odpowiedzi. Przy niezgodności albo limicie czasu sprawdź stan od nowa. Nigdy nie odtwarzaj budowy automatycznie.

Po wysłaniu uwagi nad paskiem przedmiotów pojawia się **„AI myśli…”** z licznikiem sekund. Podczas budowania widać procent postępu. Po każdym `place` lub `plan` wskaźnik myślenia wraca z nowym licznikiem. Przekazuje też komunikaty pośrednie AI i aktywne wywołania narzędzi, a krótkie zaniki subskrypcji nasłuchu są tolerowane (60 s łaski), więc wskaźnik nie znika błędnie w trakcie pracy. Limit braku odpowiedzi wynosi 10 minut nieprzerwanej ciszy od ostatniego znaku życia AI. Po zakończeniu pracy pojawia się zielone **„✓ Gotowe”**.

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
| `/ai obszar` · `/ai obszar 200` · `/ai obszar 120x80` | Pokazuje granice albo ustawia kwadrat lub prostokąt dla tego świata. |
| `/ai obszar reset` | Przywraca rozmiar z konfiguracji. |
| `/ai doctor` | Testuje połączenie, subskrypcję i odpowiedź asystenta. |
| `/ai zatwierdź` · `/ai odrzuć` | Przyjmuje lub odrzuca prywatny podgląd. |
| `/ai lang pl` · `/ai lang en` · `/ai lang auto` | Ustawia język odpowiedzi pluginu. |
| `/ai timelapse` · `/ai timelaps` | Odtwarza ostatni timelaps (domyślnie 20 s). Widzisz go tylko Ty — świat nie zmienia się. |
| `/ai timelapse 30` · `/ai timelapse orbit` · `/ai timelapse #2 15 orbit` | Odtwarza w wybranym czasie (2–120 s), z kamerą orbitującą lub z nagrania numer `#2`. |
| `/ai timelapse list` · `/ai timelapse stop` · `/ai timelapse on` · `/ai timelapse off` | Lista zapisanych nagrań, zatrzymanie podglądu i przełącznik automatycznego nagrywania. |

### Timelapse budowy

Aurora automatycznie nagrywa przebieg budowy (`timelapse: true` w `config.yml`), gdy stawia bloki dla Ciebie. Zapis trafia do `plugins/AuroraAiCraft/timelapses/<świat>/` jako skompresowane pliki GZIP JSON — zachowywane są 12 najnowszych nagrań na świat. Przerwy na myślenie AI powyżej 2 sekund są w zapisie skracane do 0,25 s, żeby film nie miał martwych długich pauz.

Po zakończeniu budowy wpisz **`/ai timelapse`**. Plugin chwilowo ukrywa zbudowane miejsca tylko na Twoim kliencie i odtwarza całą budowę krok po kroku przez pakiety bloków. Świat na serwerze, blokada, pojemnik, cofanie (`undo`) ani inni gracze nie są w żadnym momencie zmieniani. Po zakończeniu, przy `/ai timelapse stop`, wyjściu z gry lub wyłączeniu pluginu widok wraca do prawdziwego stanu świata. Dodaj `orbit`, żeby obejrzeć budowlę z powietrza podczas krążącej wokół niej kamery. Nagrania zostają na dysku po restarcie serwera, a pliki GZIP JSON możesz też przetworzyć zewnętrznie.

Przy włączonym zwykłym czacie możesz pisać również `stop`, `wznów`, `cofnij` i uwagi bez `/ai`. Wyjście z gry lub zmiana świata wstrzymuje pracę. Po powrocie użyj `/ai wznów`.

## Czat i uprawnienia

Przy `forward-chat: true` lub po wpisaniu `/ai on` plugin przechwytuje **cały zwykły czat** gracza wskazanego przez `owner-uuid` w jego bieżącym dozwolonym świecie. Polecenia takie jak `stop` obsługuje lokalnie, a pozostałe wiadomości wysyła do OpenCode jako uwagi do budowy. Nie przekazuje czatu innych graczy.

Asystent otrzymuje treść wiadomości, nazwę i UUID gracza, nazwę i UUID świata, pozycję, wskazany blok oraz kontekst żądania. **Nie otrzymuje rangi ani uprawnień**, więc nie rozróżnia administratora od zwykłego gracza.

- Nie wpisuj w czacie haseł, adresów, danych osobowych ani innych sekretów.
- Używaj serwera testowego i dedykowanego świata; nie włączaj przekazywania czatu na publicznym serwerze.
- Wpisz `/ai off`, aby wyłączyć przekazywanie zwykłego czatu. Przy domyślnym `forward-chat: false` wysyłaj uwagi przez `/ai <uwaga>`.

## Ustawienia pracowni

```yaml
plugin: on            # off wyłącza cały plugin po restarcie
build-size: 200       # 1–401 na bok, np. 160x80
language: auto         # auto | pl | en
owner-uuid: ''        # UUID właściciela na tym serwerze
require-authme: false # true wymaga również logowania w AuthMe
world: auto           # albo stała nazwa świata
allowed-worlds: []    # pusta lista zezwala na światy wybrane przez world
world-origins: {}     # przykład: {island: [120, 71, -40]}
center-x: 0
center-z: 0
floor-y: 63           # Y bloku powierzchni, nie stóp gracza
blocks-per-tick: 12   # 1–150 pól na tick
timelapse: true       # automatyczne nagrywanie timelapsów dla /ai timelapse
forward-chat: false   # domyślnie tylko /ai
studio-mode: false
```

**Wyłączenie:** ustaw `plugin: off` w pierwszej linii i uruchom Paper ponownie. JAR i plany zostają. Plugin nie rejestruje `/ai`, czatu ani zadań i nie obsługuje żądań MCP. Zewnętrzny proces Node może pozostać podłączony. Aby wrócić, ustaw `plugin: on` i zrestartuj Paper. `/ai off` steruje tylko przekazywaniem zwykłego czatu.

**Obszar:** `build-size` wyznacza limit i początkowy rozmiar. Dla `200` zakres X i Z to −100…99 włącznie. `160x80` oznacza X −80…79 i Z −40…39. Właściciel może go zmniejszyć i powiększyć do limitu, gdy kolejka jest pusta. Zmiana przez `/ai obszar` unieważnia stary podgląd i obowiązuje do wyładowania świata lub restartu. Jeśli cofnięcie wymaga większego obszaru, użyj `/ai obszar reset`. Obszar ogranicza bezpośrednie zmiany pluginu; woda, lawa i ogień podlegają fizyce gry.

`auto` sprawdza rzeczywisty świat właściciela przy wejściu, zmianie świata i `/ai`. Każdy wczytany świat ma własny środek, kolejkę i sześć wpisów cofania w pamięci. Wyjście wstrzymuje budowę i cofanie. Po powrocie użyj `/ai wznów`. Wyładowanie świata lub restart czyści kolejkę i cofanie. `center-x`, `floor-y`, `center-z` działają jako domyślne, chyba że `world-origins` je nadpisze. Stare plany zachowują względne współrzędne.

**AuthMe (kompilacja ze źródeł):** najpierw zarejestruj i zabezpiecz konto właściciela w AuthMe. Użyj UUID z tego serwera i ustaw `require-authme: true`. Wymagane są zdarzenie logowania właściciela na bieżącym połączeniu i potwierdzenie z API AuthMe. Po wylogowaniu budowa się zatrzymuje. Po ponownym zalogowaniu możesz użyć `/ai wznów`. Bez działającego AuthMe w tym trybie Aurora się wyłączy. Bez AuthMe testy offline są możliwe tylko na `127.0.0.1`.

`studio-mode: true` dotyczy wyłącznie stałego świata kreatywnego: pogodny dzień, zatrzymany czas, pogoda, ticki losowe i naturalne moby, plus punkt widokowy przy pierwszym wejściu. W trybie auto jest ignorowany. Katalogi `events/`, `server-id` i `feedback-cursor.json` trzymaj prywatnie. Przy klonowaniu serwera nadaj klonowi świeżą tożsamość i pustą skrzynkę przed podłączeniem.

### Profile połączeń

```sh
node mcp.mjs --install --local --dir /srv/paper
node mcp.mjs --install --ssh paper-nas --dir /srv/paper/plugins/AuroraAiCraft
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

`preview` przyjmuje zapisany `name` albo wbudowany `label` z `cells` i/lub `holograms`. Obrys i tymczasowe napisy widzi tylko właściciel. Raport obejmuje do 40 000 operacji we wczytanych chunkach, liczbę zajętych pól i pierwsze 20 kolizji. `suggest: true` proponuje etykiety dla pojedynczych stołów zaklęć i beczek. Buduje wyłącznie po `/ai zatwierdź` w ciągu 60 s. Przed publikacją sprawdź komendy jako zwykły gracz. Granica z wełny sama nie dowodzi ochrony PvP.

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
- Zakres: X/Z według `status.buildArea`, Y od −8 do 128 względem środka. Limit: 80 etapów, 150 000 pól, 1024 stany bloków, 8 MB na plik. Nazwa pliku: 1–48 znaków `a-z`, `0-9`, `_`, `-` i rozszerzenie `.json`.
- `place` przyjmuje bezpośrednio `label` i `cells`. Z `interrupt: true` wstawia poprawkę przed resztą zatrzymanego zadania. Projekt pozostaje wstrzymany po poprawce. `control` przyjmuje `pause`, `resume`, `undo` lub `cancel`.
- `scan` odczytuje do 40 000 pól (jedna warstwa 200×200). Większe odczyty podziel na części. Wynik zawiera `palette` i `runs` w postaci `[indeks, liczba]`. Najpierw zmienia się X, potem Z, na końcu Y. `status` zwraca m.in. rzeczywisty punkt `origin` oraz względne `position` i `target`.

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

Wymagane: Maven i JDK 21 lub nowszy. Wynik: `target/AuroraAiCraft-1.3.3.jar`. Wszystkie operacje świata działają na głównym wątku Paper.

## Licencja

AuroraAiCraft jest dostępny na licencji [PolyForm Noncommercial 1.0.0](LICENSE). Możesz bezpłatnie pobierać plugin, używać go, modyfikować i udostępniać do celów niekomercyjnych. Sprzedaż pluginu lub pobieranie opłat za dostęp do niego wymaga odrębnej zgody właściciela praw. Przekazując kopię, dołącz [treść licencji](https://polyformproject.org/licenses/noncommercial/1.0.0) lub jej adres oraz wymagane informacje o prawach.
