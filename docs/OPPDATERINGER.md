# GitHub, oppdateringer og publisering

Prosjekt: https://github.com/isaksen20/nodkontakter-android

## For brukeren

Installer 0.5 én gang fra GitHub Releases. Under Innstillinger finnes automatisk sjekk, manuell sjekk og Last ned når en nyere versjon er publisert. Automatisk sjekk skjer bare når appens grensesnitt åpnes, normalt én gang per døgn. Det kjøres ingen WorkManager-jobb eller ny bakgrunnstjeneste.

Last ned ber Androids DownloadManager hente APK-en. Når den er ferdig, åpner brukeren filen og godkjenner installasjonen. Dette kan kreve at brukeren tillater installasjon fra nedlastingsappen. Appen ber ikke om stille installasjon eller root. Ingen konto trengs.

## Protokoll

1. Hent siste ordinære release fra GitHubs offentlige API.
2. Avvis draft/prerelease, uventet tag eller URL fra et annet prosjekt.
3. Hent release-asset `update.json`. Formatet har skjema-versjon, Android-versjonskode, visningsversjon, minSdk, APK-navn, størrelse og SHA-256.
4. Sammenlign heltalls-versjonskoden med installert versjon. Samme/eldre kode tilbyr ikke oppdatering. Nyere minSdk enn telefonen hindrer nedlasting fra appen.
5. Krev at APK finnes i samme utgivelse med nøyaktig forventet navn, størrelse og prosjektets HTTPS-adresse.
6. Start nedlastingen først etter brukerens trykk.

SHA-256 leveres for manuell/integrasjonsteknisk kontroll av utgivelsen. Appen leser og validerer metadatafeltet, men leser ikke tilbake hele filen fra DownloadManager for egen hashkontroll. Ved oppdateringsinstallasjon er det Androids signaturkontroll som krever samme appsignering. Publiseringsskriptet verifiserer denne signeringen før opplasting. Nettverks- og metadatafeil stopper ikke den eksisterende anropsfunksjonen.

Kilder: [GitHub Releases API](https://docs.github.com/en/rest/releases/releases), [GitHub API-rategrenser](https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api).

## For utgiver

Behold den opprinnelige private signeringsnøkkelen. APK-ene fra 0.1–0.4 bruker sertifikatet med SHA-256 i `release/signing-certificate.sha256`. En annen nøkkel kan ikke gi en vanlig oppdatering av disse installasjonene. Den generelle debug-nøkkelen på utviklingsmaskinen var endret siden november; en lokal kopi av den opprinnelige nøkkelen er derfor sikret separat. Ingen privat nøkkel eller GitHub-token skal lastes opp i kildekoden.

Bygget bruker `NODKONTAKTER_KEYSTORE` dersom satt, ellers privat fil under `~/.local/share/nodkontakter/signing/compatibility.keystore` hvis den finnes. Uten denne kan bidragsytere bygge med vanlig lokal debug-signering, men `prepare-release.py` nekter å publisere APK-en som offisiell. Eksisterende nøkkel er en utviklingsnøkkel, og oppsettet beholder denne for kompatibilitet.

Ved ny utgivelse:

1. Øk både `versionCode` og `versionName` i app/build.gradle.kts. Bruk for eksempel kode 6, navn 0.6.
2. Oppdater RELEASE_NOTES.md. Commit endringene på main.
3. Ha JDK 17, Android SDK, Python 3 og innlogget GitHub CLI tilgjengelig. Sett JAVA_HOME og ANDROID_HOME ved behov.
4. Kjør `scripts/publish-release.sh`.

Skriptet krever et rent arbeidsområde, kjører kjerneregler, enhetstester, APK-bygg og Lint. Deretter verifiseres sertifikat og faktisk APK-versjon. Det lager APK, update.json og SHA256SUMS under dist/releases/vVERSJON, pusher koden og versjonstaggen, og laster alle filene til en draft. Først når alle filene er lastet opp, publiseres releasen som Latest. En eksisterende release overskrives ikke automatisk.

GitHub Actions kjører kildekontroller og bygg uten signeringsnøkler. APK-er fra CI distribueres ikke automatisk. Offisielle utgivelser lages på vedlikeholderens maskin, med kontroll av det faste sertifikatet. Dette unngår å overføre en privat nøkkel til GitHub.
