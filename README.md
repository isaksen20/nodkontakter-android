# Nødkontakter for Android

En lokal, norsk Android-app for prioriterte anrop i lydløsmodus. Kotlin, Jetpack Compose og Material 3. Minimum Android 10, compileSdk/targetSdk 36. Ingen konto, reklame eller opplasting av kontakter. Nett brukes bare til valgfrie oppdateringssjekker og nedlasting fra GitHub.

## Last ned og oppdater

**[Last ned nyeste APK](https://github.com/isaksen20/nodkontakter-android/releases/latest)** · [Kildekode](https://github.com/isaksen20/nodkontakter-android) · [Apache-2.0-lisens](LICENSE)

Installer **0.5 én gang** over eksisterende versjon. Tidligere versjoner har ingen oppdateringssjekk. Ikke avinstaller først: da slettes lokale kontakter og regler. Samme signeringssertifikat beholdes, slik at eksisterende installasjoner kan oppdateres.

Fra 0.5 sjekker appen automatisk GitHub når den åpnes, maksimalt én vellykket sjekk per døgn. Under **Innstillinger → Appoppdateringer** kan du sjekke manuelt eller slå av automatisk sjekk. Nye versjoner viser **Last ned**. Åpne den ferdige Android-nedlastingen og bekreft installasjonen. Telefonen kan be deg tillate installasjon fra den aktuelle nedlastingsappen. Dette er ingen stille eller automatisk installasjon.

Oppdateringssjekken sender ingen kontakter, telefonnumre eller innstillinger. GitHub mottar vanlig nettverksinformasjon som IP-adresse og appens User-Agent. Ingen konto eller API-nøkkel trengs. Anropsfunksjonen fungerer uten internett, også hvis oppdateringssjekken feiler. Ingen oppdateringsjobb vekker telefonen i bakgrunnen.

## Nytt i 0.5

- Offentlig kildekode med Apache-2.0-lisens.
- Automatisk og manuell oppdateringssjekk, nedlastingsknapp og GitHub-lenke.
- GitHub Releases med APK, `update.json` og SHA-256-kontrollsummer.
- Kontroller på GitHub Actions og et lokalt publiseringsskript som krever samme signeringssertifikat som tidligere APK-er.
- Eksisterende lyd-, vibrerings- og anropskode beholdes. Kun `INTERNET` er lagt til i manifestet, som et eksplisitt unntak i manifestkontrollen.

## Nytt i 0.4

- Velg første anrop eller to anrop innen 3, 5, 10 eller 15 minutter. Standard er første anrop og ti minutters intervall hvis gjentaksregelen velges.
- Flere stilleperioder med ukedager, klokkeslett, av/på, redigering og sletting. Perioder over midnatt støttes; ukedagen gjelder når perioden starter.
- Rediger navn og nummer, sett en kontakt på pause, eller velg egne regler. Ringemodus og intervall kan arves separat. En kontakt kan bruke globale stilleperioder, velge egne fra listen eller være tillatt hele døgnet.
- Overstyr alle stilleperioder manuelt til bryteren slås av igjen.
- Egen oversikt, kontaktliste, innstillinger og diagnostikk, med lyst/mørkt tema.
- Tilbakestill bare nye regler for å få samme oppførsel som 0.3 uten å slette kontakter eller lydoppsett.

To-anropsregler og stilleperioder styrer bare appens ekstra lyd. Den vanlige telefonappen håndterer alle samtaler uendret og kan ringe etter egne regler. Androids eget DND-valg for gjentatte anrop er uavhengig av appen.

## Lydfunksjonen fra 0.3 er beskyttet

De tre lydfilene, ringestatusporten, den opprinnelige nummerregelen og systemdiagnostikken er **byte for byte identiske med 0.3**. Manifestkontrollen tillater fra 0.5 bare den ene ekstra `INTERNET`-linjen og beskytter resten. Telefonens ringetone, alarmkanal, vibreringsmønster, bakgrunnstjeneste, batteridialog, stoppmekanismer og sikkerhetstidsgrenser er beholdt.

`verifyStableCore` kontrollerer SHA-256 mot `docs/CORE-0.3-SHA256.properties` før bygging. Både debug- og release-APK-bygg krever også enhetstester og Android Lint. Ingen nye produksjonsavhengigheter er lagt til. `org.json` brukes bare som JVM-testavhengighet; appen bruker Androids innebygde JSON-støtte. En egen regresjonstest sammenligner den nye regelmotorens standardoppførsel med den opprinnelige regelen over 32 kombinasjoner.

Dette verner mot endringer i koden; det er ingen garanti mot Android-/produsentbegrensninger eller endrede telefoninnstillinger. Lyd ved ekte anrop må også prøves på telefonen etter oppdatering.

## Første test etter oppdatering

1. Kontroller at gamle kontakter finnes, og at funksjonen er på.
2. La «Ved første anrop» stå valgt, og la globale stilleperioder være av. Ring fra en nødkontakt med telefonen i lydløsmodus, Ikke forstyrr av, skjermen låst og appen lukket. Bekreft at lyd/vibrering fortsatt fungerer, og at begge stopper ved besvart, avvist og avsluttet anrop.
3. Om batteriunntak mangler: trykk **Tillat oppstart ved anrop**, godkjenn Android-dialogen og kontroller at unntaket vises som gitt.
4. Prøv deretter to-anropsregelen. Første anrop gir ingen ekstra lyd, andre innen intervallet gjør det, og tredje begynner en ny periode. Forskjellige numre telles separat.
5. Legg til en stilleperiode som gjelder nå. Anropet skal fortsatt komme frem i telefonappen, men appen skal ikke gi ekstra lyd. Prøv også en kontakt satt til «Tillatt hele døgnet».

«Test lyd og vibrering» er en direkte femsekunderstest av lyden. Den omgår kontaktregler og stilleperioder med vilje, og er ikke bevis på at ekte anrop virker i bakgrunnen.

## Begrensninger som beholdes

Én aktiv SIM kreves. Skjulte numre, VoIP og samtale venter er ikke støttet. Ikke forstyrr er fortsatt nedprioritert etter brukerens ønske og kan hindre lyd og vibrering. Android 17 er eksperimentell og ikke fysisk verifisert. Etter omstart kreves første opplåsing; etter tvangsstopp kan det kreves at appen åpnes igjen.

Lydkjernen er med vilje låst: det er fortsatt telefonens vanlige ringetone og pulserende vibrering. Individuell ringetone, egen avspillingsstyrke og valgfri vibrering er ikke lagt til i denne versjonen, siden det ville kreve endring av den beskyttede lydkjernen. Alarmvolumet justeres av brukeren i telefonens lydinnstillinger.

## Bygg og verifiser

Krever JDK 17, Android SDK Platform 36 og Build Tools 35.0.0. Wrapperen bruker Gradle 8.11.1 med SHA-256-kontroll, AGP 8.10.1 og Kotlin 2.1.20. Første bygg trenger internett for avhengigheter; appen gjør det ikke.

```sh
export JAVA_HOME=/sti/til/jdk-17
export ANDROID_HOME=/sti/til/android-sdk
scripts/verify.sh
```

Alternativt sett lokal SDK-sti i `local.properties`. Android Studio kan opprette filen. Den tas ikke med i kildearkivet.

APK genereres i `app/build/outputs/apk/debug/app-debug.apk`. Test- og lintresultater ligger under `app/build/reports/`. `:app:assembleDebug` og `:app:assembleRelease` inkluderer nå regresjonstester, Lint og kontroll av lydkjernen. Offisielle APK-er bruker den eksisterende utviklingsnøkkelen for å bevare oppdateringsmuligheten. Private nøkler er aldri med i Git eller GitHub Actions. For å publisere: se docs/OPPDATERINGER.md.

## Dokumentasjon og struktur

- [Oppdateringer og publisering](docs/OPPDATERINGER.md)
- [Verifisering og praktiske grenser](docs/VERIFISERING.md)
- [Testplan for telefonen](docs/TESTPLAN.md)
- [Teknisk rapport](docs/TEKNISK-RAPPORT.md)
- [Regler, migrering og regresjonsvern i 0.4](docs/REGLER-0.4.md)
- [Tillatelser og personvern](docs/TILLATELSER.md)
- [Tredjepart](docs/TREDJEPART.md)
- [Opprinnelig prosjektbeskrivelse](docs/PROSJEKTBESKRIVELSE.md)

`domain/` inneholder testbar Kotlin-logikk for nummermatching, regler, stilleperioder, gjentatte anrop og lagringsformat. `data/` lagrer kontakter, regler og tidsbegrensede anropsmarkører i DataStore. `telecom/` beholder systemets tillatende screening og vurderer regler før eksisterende lydtjeneste. `audio/` er uendret fra 0.3. `ui/` inneholder de fire sidene og redigeringsdialogene.

## Bidra

Issues og pull requests er velkomne. Kjør `scripts/verify.sh` før innsending. Endringer i anrops-/lydkjernen krever særskilt gjennomgang og fysisk regresjonstest; fjern ikke kontrollsummene bare for å få et grønt bygg. GitHub Actions kjører bygg, kjernetest, enhetstester og Lint uten tilgang til signeringsnøkkelen.

Ved egen bygging brukes en lokal debug-nøkkel hvis originalnøkkelen ikke er tilgjengelig. En slik APK kan ikke oppdatere en offisiell installasjon og skal ikke publiseres som offisiell utgave. Forker som distribuerer egne APK-er må også endre `UpdateSource` til sitt eget prosjekt.
