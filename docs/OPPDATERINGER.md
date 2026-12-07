# GitHub, oppdateringer og publisering

Prosjekt: https://github.com/isaksen20/nodkontakter-android

## For brukeren

Installer 1.1.1 én gang over eksisterende versjon. Kontakter og innstillinger beholdes. Under Innstillinger finnes automatisk sjekk, manuell sjekk og Last ned når en nyere versjon er publisert.

Automatisk sjekk foregår både ved appåpning og med en unik WorkManager-jobb omtrent hver 24. time. Bakgrunnsjobben krever tilkoblet nett og batteri som ikke er lavt. Tidspunktet er ikke eksakt: Android/Doze/produsent kan utsette kjøringen. Etter tvangsstopp må appen åpnes igjen. WorkManager gjenoppretter planlagt arbeid etter omstart; MY_PACKAGE_REPLACED sørger også for planlegging etter appoppdatering. Ingen permanent oppdateringstjeneste kjøres.

En ny, kompatibel versjon gir ett vanlig varsel per versjonskode, når varsler er tillatt. Varslet åpner Innstillinger ved nedlastingskortet. Hvis tillatelsen eller kanalen er slått av, merkes versjonen ikke som varslet; den kan varsles etter at varsler tillates. Slå av automatisk sjekk for å avbryte den periodiske jobben og fjerne varsel om ny versjon. Nedlasting krever alltid et trykk fra brukeren.

Last ned starter Androids DownloadManager. Nedlastings-ID, validerte metadata og et tilfeldig token beholdes privat ved prosessdød. En mottaker håndterer bare appens aktuelle nedlastings-ID og starter en verifiseringsjobb. UI-et følger også fremdriften mens det er synlig. Feil kan prøves på nytt.

Etter kontroll åpnes pakkeinstallasjonen automatisk **én gang**, hvis brukeren startet nedlastingen og appen fortsatt er i forgrunnen. I bakgrunnen åpnes ingen aktivitet; i stedet vises et «Klar til installasjon»-varsel som brukeren trykker på. Det peker på den private, kontrollerte nedlastingen, med ID og tilfeldig token. Brukeren kan også velge Installer i appen. Rotasjon/bakgrunn og avbrutt installasjon gir ingen automatisk installasjonsløkke.

Android kan først be om «Tillat fra denne kilden» for Nødkontakter. Ved godkjenning fortsetter appen til pakkeinstallasjonen; ved avslag vises Installer for et nytt bevisst forsøk. Selve installasjonen må alltid bekreftes i Android. Ingen stille installasjon, root eller konto.

## Protokoll

1. Hent siste ordinære release fra GitHubs offentlige API.
2. Avvis draft/prerelease, uventet tag eller URL fra et annet prosjekt.
3. Hent release-asset `update.json`. Formatet har skjema-versjon, Android-versjonskode, visningsversjon, minSdk, APK-navn, størrelse og SHA-256.
4. Sammenlign heltalls-versjonskoden med installert versjon. Samme/eldre kode tilbyr ikke oppdatering. Nyere minSdk enn telefonen hindrer nedlasting fra appen.
5. Krev at APK finnes i samme utgivelse med nøyaktig forventet navn, størrelse og prosjektets HTTPS-adresse.
6. Start nedlastingen først etter brukerens trykk.

Filen kopieres fra appens DownloadManager-URI til privat `files/updates/` med løpende kontroll av nøyaktig lengde og SHA-256. APK-ens pakkenavn, heltallsversjon, minimums-Android og signeringssertifikat kontrolleres mot installert app og metadata. Ufullstendige, endrede eller feil signerte filer tilbys ikke til installasjon. Den private kopien kontrolleres på nytt før åpning og deles med Android via en begrenset FileProvider og midlertidig lesetilgang. Ingen ekstern filbane fra et Intent brukes. Androids pakkeinstallasjon gjør også sin egen signaturkontroll.

Publiseringsskriptet verifiserer det opprinnelige signeringssertifikatet før opplasting. Nettverks- og metadatafeil stopper ikke anropsfunksjonen. Lastet APK finnes også i Nedlastinger; appens private kopi ryddes når oppdateringen er installert eller en ny nedlasting erstatter den. Ved avinstallering slettes privat lagring; offentlige nedlastinger kan brukeren slette i Nedlastinger.

Kilder: [GitHub Releases API](https://docs.github.com/en/rest/releases/releases), [GitHub API-rategrenser](https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api).

Android-kilder: [Periodisk WorkManager-arbeid](https://developer.android.com/develop/background-work/background-tasks/persistent-work/getting-started/define-work), [begrensninger på aktivitetsstart fra bakgrunnen](https://developer.android.com/guide/components/activities/background-starts), [FileProvider](https://developer.android.com/reference/androidx/core/content/FileProvider), [installasjon fra denne kilden](https://developer.android.com/reference/android/content/pm/PackageManager#canRequestPackageInstalls()).

## For utgiver

Behold den opprinnelige private signeringsnøkkelen. APK-ene fra 0.1–0.4 bruker sertifikatet med SHA-256 i `release/signing-certificate.sha256`. En annen nøkkel kan ikke gi en vanlig oppdatering av disse installasjonene. Den generelle debug-nøkkelen på utviklingsmaskinen var endret siden november; en lokal kopi av den opprinnelige nøkkelen er derfor sikret separat. Ingen privat nøkkel eller GitHub-token skal lastes opp i kildekoden.

Bygget bruker `NODKONTAKTER_KEYSTORE` dersom satt, ellers privat fil under `~/.local/share/nodkontakter/signing/compatibility.keystore` hvis den finnes. Uten denne kan bidragsytere bygge med vanlig lokal debug-signering, men `prepare-release.py` nekter å publisere APK-en som offisiell. Eksisterende nøkkel er en utviklingsnøkkel, og oppsettet beholder denne for kompatibilitet.

Ved ny utgivelse:

1. Øk både `versionCode` og `versionName` i app/build.gradle.kts. Bruk for eksempel kode 12, navn 1.1.1.
2. Oppdater RELEASE_NOTES.md. Commit endringene på main.
3. Ha JDK 17, Android SDK, Python 3 og innlogget GitHub CLI tilgjengelig. Sett JAVA_HOME og ANDROID_HOME ved behov.
4. Kjør `scripts/publish-release.sh`.

Skriptet krever et rent arbeidsområde, kjører kjerneregler, enhetstester, APK-bygg og Lint. Deretter verifiseres sertifikat og faktisk APK-versjon. Det lager APK, update.json og SHA256SUMS under dist/releases/vVERSJON, pusher koden og versjonstaggen, og laster alle filene til en draft. Først når alle filene er lastet opp, publiseres releasen som Latest. En eksisterende release overskrives ikke automatisk.

GitHub Actions kjører kildekontroller og bygg uten signeringsnøkler. APK-er fra CI distribueres ikke automatisk. Offisielle utgivelser lages på vedlikeholderens maskin, med kontroll av det faste sertifikatet. Dette unngår å overføre en privat nøkkel til GitHub.

## Navn fra 1.0

Utgivelser heter Emergency contacts, men APK-navnet forblir `nodkontakter-VERSJON.apk`, pakken `no.nodkontakter`, repositoriet og signeringen er uendret. Dette er nødvendig for at eksisterende appversjoner skal gjenkjenne og installere oppdateringen. Appnavnet er Nødkontakter ved norsk systemspråk og Emergency contacts ellers.
