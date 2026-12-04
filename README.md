# Parkolókezelő rendszer

Egy JavaFX alapú, SQLite adatbázist használó parkolókezelő alkalmazás, amely parkolók és parkolási folyamatok nyilvántartására szolgál.

A program célja, hogy egyszerűen kezelhető felületen tegye lehetővé a parkolók adatainak kezelését, a járművek érkezésének és távozásának rögzítését, valamint a parkolási díjak kiszámítását.

## Főbb funkciók

### Parkolók kezelése
- Több parkolóhoz tartozó adatok kezelése.
- Parkolóhelyek számának beállítása.
- Mozgáskorlátozott parkolóhelyek nyilvántartása.
- Normál óradíj beállítása.
- Parkolók kiválasztása és kezelése.

### Járművek nyilvántartása
- Rendszám alapján történő azonosítás.
- Felségjelzés tárolása.
- Rendszámtábla színének nyilvántartása.
- Bérletes járművek kezelése.
- Személyautók, motorkerékpárok és teherautók kezelése.
- Járműtípus kiválasztása behajtáskor.
- Járműtípus tárolása az adatbázisban.
- Járműtípus megjelenítése a parkolási nyilvántartásban.
- Járműtípus szerinti keresés.

### Parkolási folyamatok
- Érkezés rögzítése.
- Aktuálisan parkoló járművek megjelenítése.
- Távozás rögzítése.
- Parkolási idő kiszámítása.
- Fizetendő parkolási díj meghatározása.

### Parkolási díjszámítás
A rendszer jelenlegi díjszámítási szabálya:
- Az első 60 perc ingyenes.
- Az első óra után minden megkezdett óra fizetendő.
- A fizetendő összeg az adott parkoló óradíja alapján kerül meghatározásra.

### Beállítások
A parkolók beállításainál módosítható:
- Normál óradíj.
- Parkolóhelyek száma.
- Mozgáskorlátozott parkolóhelyek száma.

Az alkalmazásban akciós díjszabás beállításához is készülnek funkciók, amelyek meghatározott dátum és időintervallum között teszik lehetővé az eltérő óradíj alkalmazását.

## Technológiák

| Technológia | Felhasználás |
|---|---|
| Java | Alkalmazás logikája |
| JavaFX | Grafikus felhasználói felület |
| FXML | Felületek leírása |
| SQLite | Adatbázis-kezelés |
| IntelliJ IDEA | Fejlesztőkörnyezet |
| Git és GitHub | Verziókezelés |

## Projekt felépítése

A projekt főbb részei:

- `Controller` – a grafikus felület működéséért felelős vezérlők.
- `Model` – az alkalmazás adatmodelljei.
- `database` – adatbázis-kapcsolat és adatkezelés.
- `FXML` fájlok – a JavaFX felületek leírása.

## Adatbázis

Az alkalmazás SQLite adatbázist használ.

A főbb adattáblák:
- `Companies` – parkolók adatai és díjszabásai.
- `cars` – járművek adatai.
- `parking` – parkolási események, érkezési és távozási időpontok.

## Verziókezelés

A fejlesztés Git és GitHub segítségével történik.

A projekt GitHub-tárolója:

[https://github.com/kisr0/gyak](https://github.com/kisr0/gyak)

A fejlesztés külön branchekben történik, a kész módosítások Pull Request segítségével kerülnek be a `main` branchbe.

## A projekt célja

Egy könnyen használható, bővíthető parkolókezelő rendszer létrehozása, amely képes több parkoló kezelésére, a parkolási események nyilvántartására és a díjszámítás automatizálására.

A projekt folyamatos fejlesztés alatt áll.
