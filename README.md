# Sentosa – aplicație Android

Aplicația Sentosa (sentosaeurope.com) pentru telefon: site-ul în format de aplicație, un magazin demonstrativ și **„Probează culoarea”**, unde vopsești pereții din propria cameră pe o poză. Totul e decorat cu stropi de vopsea.

> Magazinul este **demonstrativ**: produsele, prețurile și comenzile sunt fictive. Nu se trimite nimic și nu se plătește nimic.

## Ce conține

| Ecran | Ce face |
|---|---|
| Acasă | Imaginea de marmură roșie a site-ului, video-ul companiei, „nr. 1 din 2000” și bannerul „Probează culoarea” |
| Despre | Acoperire 99%, contoare animate cu stropi, parteneri, depozit și premii |
| Magazin | Produse fictive (vopsele, pigmenți, pensule, adezivi, scule, protecție, tapet), căutare și categorii |
| Produs | Alegi culoarea (stropul lovește cutia), cantitatea și numărul de bucăți, apoi „Vezi pe peretele tău” |
| Coș | Coș salvat pe telefon, comandă demo, confirmare cu strop roșu |
| Contact | Formularul site-ului (deschide aplicația de email), adresa, Google Maps, Facebook și Instagram |
| Probează culoarea | Poză sau galerie, atingi un perete, îl vopsești sau pui tapet. Fiecare perete separat, cu înainte/după, anulare, salvare și trimitere |

Limbă: română implicit, cu buton RO | EN.

## Cum îl instalezi pe telefon (gratuit)

1. Pe telefonul Android, deschide pagina **Releases** a proiectului de pe GitHub.
2. Apasă pe **Sentosa.apk** ca să-l descarci.
3. Deschide fișierul. Prima dată, Android cere voie să instaleze „aplicații necunoscute” din browser: apasă **Setări → Permite**, apoi **Instalează**.
4. Pentru actualizări, instalezi noul `Sentosa.apk` peste cel vechi. Coșul și setările rămân.

## Pentru dezvoltare (Android Studio)

- Deschide folderul în Android Studio și apasă **Run**. JDK-ul inclus în Android Studio ajunge.
- Pe linie de comandă:
  ```powershell
  .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
  ```
- Produsele demo sunt în `app/src/main/assets/products.json`. Le poți modifica fără cod.
- Emailul formularului și linkurile sunt în `SentosaInfo` (`app/src/main/java/ro/sentosa/app/SentosaApplication.kt`).

### Publicare automată pe GitHub

Workflow-ul `.github/workflows/release.yml` construiește APK-ul la fiecare push pe `main`. La un tag `v*` (de ex. `v1.0.0`) îl atașează și la un GitHub Release:

```powershell
git tag v1.0.0
```
```powershell
git push origin v1.0.0
```

**Cheia de semnare (o singură dată, recomandat).** Android acceptă o actualizare doar dacă e semnată cu aceeași cheie. Creează o cheie:

```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore sentosa.jks -keyalg RSA -keysize 2048 -validity 10000 -alias sentosa
```

Apoi adaugă în GitHub, la **Settings → Secrets and variables → Actions**:
- `SENTOSA_KEYSTORE_BASE64`: conținutul fișierului `sentosa.jks` în base64 (`[Convert]::ToBase64String([IO.File]::ReadAllBytes("sentosa.jks"))`)
- `SENTOSA_KEYSTORE_PASSWORD`, `SENTOSA_KEY_ALIAS` (`sentosa`), `SENTOSA_KEY_PASSWORD`

Păstrează `sentosa.jks` și parolele într-un loc sigur. **Nu** le pune în repository (`.gitignore` le exclude deja). Fără cheie, APK-ul se semnează cu cheia de test și tot se instalează.

Arhitectura completă și planul de extindere (bază de date, comenzi reale, plăți) sunt în [ARCHITECTURE.md](ARCHITECTURE.md).
