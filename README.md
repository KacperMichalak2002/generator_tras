# Generator Tras

Generator tras w pętli: podajesz punkt startowy i dystans, a aplikacja wyznacza kilka wariantów trasy po drogach z OpenStreetMap. Backend jest w `backend/routegenerator/` (Spring Boot, Java 21), frontend w `frontend/` (React + Vite).

## Wymagania

- JDK 21
- Docker Desktop (uruchomiony, backend stawia z niego bazę PostgreSQL)
- Node.js 20.19+ lub 22.12+
- Plik mapy, np. `poland-latest.osm.pbf` z [Geofabrik](https://download.geofabrik.de/europe/poland.html)

Plik mapy zapisz jako `backend/routegenerator/data/poland.osm.pbf` albo wskaż jego ścieżkę zmienną `ROUTING_PBF`. Pierwszy start buduje z mapy graf dróg (kilka minut), kolejne wczytują go z gotowego pliku `.graph`.

## Profile tras

Podprofile (rower: szosa, gravel, MTB; motocykl: szosa, teren) są opisane w plikach YAML w `backend/routegenerator/src/main/resources/profiles/`. Każdy plik określa zakres dystansu, średnią prędkość, dozwolone typy dróg z wagami, reguły dostępu na tagach OSM, wagi nawierzchni i dodatkowe reguły.

Nowy podprofil nie wymaga zmian w kodzie: wystarczy plik `*.yaml` w katalogu wskazanym zmienną `ROUTING_PROFILES_DIR`. Plik o tym samym `id` co wbudowany zastępuje go. Po restarcie backendu nowy podprofil pojawia się w formularzu.

## IntelliJ IDEA

1. Otwórz katalog `backend/routegenerator` jako projekt Maven i ustaw SDK na JDK 21 (File > Project Structure > SDK).
2. W Run > Edit Configurations wybierz `RoutegeneratorApplication` i ustaw:
   - **Active profiles**: `dev` (jeśli pola nie widać: Modify options > Active profiles),
   - opcjonalnie zmienną środowiskową `ROUTING_PBF` ze ścieżką do pliku mapy (np. `data/poland-latest.osm.pbf`, jeśli plik ma inną nazwę niż `poland.osm.pbf`),
   - opcjonalnie `ROUTING_PROFILES_DIR` z katalogiem własnych profili tras.
3. Uruchom `RoutegeneratorApplication`. API działa na `http://localhost:8080`.
4. W terminalu IntelliJ (otwiera się w `backend/routegenerator`) uruchom frontend:

   ```powershell
   cd ..\..\frontend
   npm install
   npm run dev
   ```

5. Otwórz `http://localhost:5173`.

Bez profilu `dev` backend nie wystartuje i zgłosi, że `app.jwt.secret` jest za krótki.

## VS Code

1. Otwórz katalog główny repozytorium.
2. W pierwszym terminalu uruchom backend (profil `dev` włącza się sam):

   ```powershell
   cd backend/routegenerator
   $env:JAVA_HOME = "C:\sciezka\do\jdk-21"
   .\mvnw.cmd spring-boot:run
   ```

3. W drugim terminalu uruchom frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

4. Otwórz `http://localhost:5173`.
