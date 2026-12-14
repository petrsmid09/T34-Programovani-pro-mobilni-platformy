# Břeh — mobilní bankovnictví

Lokální školní aplikace v Javě pro Android 8 a novější. Pracuje s fiktivním účtem v CZK. Přihlášení **student**, heslo **Banka123**. Při prvním použití vznikne účet s úvodním zůstatkem, třemi příjemci a vygenerovanými pohyby v historii. Data se zachovají při dalším spuštění.

## Build & test

Requires JDK 17 (Gradle 8.7 does not run on newer JDKs).

```sh
./gradlew testDebugUnitTest   # Robolectric unit + flow tests
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

Third-party components: see `docs/third-party.md`.
