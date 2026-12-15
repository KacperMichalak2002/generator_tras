# Generator Tras

Generator tras w pętli: podajesz punkt startowy i dystans, a aplikacja wyznacza kilka wariantów trasy zaczynającej się i kończącej w tym samym miejscu, po sieci dróg z OpenStreetMap. Zalogowany użytkownik może zapisywać trasy i eksportować je do GPX.

Repozytorium składa się z dwóch części:

| Katalog | Opis |
| --- | --- |
| `backend/routegenerator/` | API w Spring Boot 4 (Java 21, Maven) z własnym silnikiem wyznaczania tras i bazą PostgreSQL |
| `frontend/` | Aplikacja React 19 + TypeScript + Vite z mapą MapLibre |

## Wymagania

- **JDK 21**. Sprawdź `java -version` albo ustaw `JAVA_HOME` na JDK 21.
- **Docker** (np. Docker Desktop), uruchomiony. Backend sam stawia z niego bazę PostgreSQL, a testy używają Testcontainers.
- **Node.js** w wersji 20.19+ lub 22.12+ (wymaganie Vite 8) razem z npm.
- **Plik mapy OSM w formacie `.osm.pbf`**, np. Polska z [Geofabrik](https://download.geofabrik.de/europe/poland.html) (`poland-latest.osm.pbf`, ok. 2 GB).

## Szybki start

### 1. Plik mapy

Backend domyślnie szuka mapy w `backend/routegenerator/data/poland.osm.pbf`. Pobierz plik i zapisz go pod tą nazwą albo wskaż inną ścieżkę zmienną środowiskową `ROUTING_PBF`.

Przy pierwszym uruchomieniu backend buduje z mapy graf dróg i zapisuje go obok jako `poland.osm.pbf.graph`. Dla całej Polski trwa to kilka minut, kolejne starty wczytują gotowy graf znacznie szybciej. Graf jest budowany od nowa, gdy zmieni się plik mapy albo ustawienia importu.

Nie dodawaj plików `.osm.pbf` ani `.graph` do repozytorium.

### 2. Backend

W PowerShell, z katalogu `backend/routegenerator`:

```powershell
$env:JAVA_HOME = "C:\sciezka\do\jdk-21"
.\mvnw.cmd spring-boot:run
```

Na Linuksie i macOS: `./mvnw spring-boot:run`.

Co się dzieje przy starcie:

- `spring-boot:run` włącza profil `dev`, w którym jest deweloperski sekret JWT.
- Spring Boot uruchamia przez Docker Compose kontener PostgreSQL z pliku `compose.yaml`, a Flyway tworzy schemat bazy.
- API rusza na `http://localhost:8080`, a graf dróg wczytuje się w tle. Do czasu wczytania grafu generowanie tras zwraca błąd. Stan wczytywania pokazuje `GET http://localhost:8080/api/routes/status`.

### 3. Frontend

W drugim terminalu, z katalogu `frontend`:

```powershell
npm install
npm run dev
```

Aplikacja działa pod adresem `http://localhost:5173`. Serwer Vite przekazuje żądania `/api` do backendu na porcie 8080, więc backend musi być uruchomiony.

## Uruchamianie z IntelliJ IDEA

Konfiguracja Spring Boot dla `RoutegeneratorApplication` nie włącza profilu `dev` sama. Bez niego backend nie wystartuje i zgłosi, że `app.jwt.secret` jest za krótki. W Run > Edit Configurations ustaw:

- **Active profiles**: `dev` (jeśli pola nie widać: Modify options > Active profiles),
- opcjonalnie zmienną środowiskową `ROUTING_PBF` ze ścieżką do pliku mapy.

## Konfiguracja

| Zmienna | Domyślnie | Opis |
| --- | --- | --- |
| `JWT_SECRET` | w profilu `dev` sekret deweloperski, poza nim brak | Klucz do podpisywania tokenów, co najmniej 32 bajty. Bez profilu `dev` jest wymagany. |
| `ROUTING_PBF` | `data/poland.osm.pbf` | Ścieżka do pliku mapy, względna wobec katalogu, z którego uruchamiasz backend. Wystarczy też sam plik `.graph` bez `.osm.pbf`. |
| `SPRING_PROFILES_ACTIVE` | brak | Profile Springa, np. `dev`. |

Poza środowiskiem deweloperskim zawsze ustawiaj własny `JWT_SECRET` i nie włączaj profilu `dev`. Bazę danych wskazujesz wtedy standardowymi zmiennymi Spring Boot: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` i `SPRING_DATASOURCE_PASSWORD`.

## Testy i build

Backend, z katalogu `backend/routegenerator`. Wszystkie testy wymagają uruchomionego Dockera:

```powershell
.\mvnw.cmd test
```

Bez Dockera można uruchomić tylko testy silnika:

```powershell
.\mvnw.cmd test "-Dtest=graph.*Test,osm.*Test,routing.*Test"
```

Paczka JAR:

```powershell
.\mvnw.cmd package
```

Frontend, z katalogu `frontend`:

```powershell
npm run build
npm run lint
```

## Narzędzia silnika z linii poleceń

Silnik da się uruchomić bez Springa. Najpierw skompiluj backend (`.\mvnw.cmd compile`), potem z katalogu `backend/routegenerator`:

```powershell
java -cp target/classes com.wsyska.kmichalak.routegenerator.osm.GraphImportDemo <plik.osm.pbf> [latA lonA latB lonB [trasa.geojson]]
java -cp target/classes com.wsyska.kmichalak.routegenerator.osm.LoopDemo <plik.osm.pbf> lat lon km [seed] [petle.geojson]
```

`GraphImportDemo` importuje graf i opcjonalnie wyznacza trasę z A do B, a `LoopDemo` generuje pętle o zadanym dystansie. Wynikowe pliki GeoJSON można obejrzeć na [geojson.io](https://geojson.io).

## Najczęstsze problemy

- **`app.jwt.secret musi mieć co najmniej 32 bajty`**: backend uruchomiono bez profilu `dev` i bez `JWT_SECRET`. Uruchom przez `mvnw spring-boot:run` albo ustaw profil lub zmienną jak w sekcji o IntelliJ.
- **`Brak pliku mapy ... i pliku grafu ...`**: nie ma pliku mapy pod ścieżką z `ROUTING_PBF`. API działa, ale nie wygeneruje tras.
- **Błąd połączenia z bazą lub z Dockerem przy starcie**: uruchom Docker Desktop i spróbuj ponownie.
- **`ConflictingBeanDefinitionException` po przeniesieniu klas**: w `target/classes` zostały stare pliki. Pomoże `.\mvnw.cmd clean`.
- **W aplikacji widać „Brak odpowiedzi serwera. Czy backend jest uruchomiony?”**: frontend nie może połączyć się z backendem na porcie 8080.
