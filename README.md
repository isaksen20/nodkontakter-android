# Emergency contacts / Nødkontakter

En lokal Android-app med 12 språk for prioriterte anrop i lydløsmodus. Kotlin, Jetpack Compose og Material 3. Minimum Android 10, compileSdk/targetSdk 36. Ingen konto, reklame eller opplasting av kontakter. Nett brukes bare til valgfrie oppdateringssjekker og nedlasting fra GitHub.

## Last ned og oppdater

**[Last ned nyeste APK](https://github.com/isaksen20/nodkontakter-android/releases/latest)** · [Kildekode](https://github.com/isaksen20/nodkontakter-android) · [Apache-2.0-lisens](LICENSE)

Installer **0.5 eller nyere én gang** over eksisterende versjon. Tidligere versjoner har ingen oppdateringssjekk. Ikke avinstaller først: da slettes lokale kontakter og regler. Samme signeringssertifikat beholdes, slik at eksisterende installasjoner kan oppdateres.

Fra **0.7** sjekker appen også i bakgrunnen omtrent én gang per døgn, når nett og batteri tillater det. Android kan utsette sjekken. Nye versjoner gir et vanlig varsel som følger telefonens varselinnstillinger. Trykk på varselet for å åpne **Innstillinger → Appoppdateringer**, ferdig rullet til nedlastingskortet. Automatisk sjekk kan slås av; manuell sjekk er alltid tilgjengelig.

Trykk **Last ned**. Når nedlastingen er kontrollert, åpnes Androids pakkeinstallasjon hvis appen fortsatt er åpen. Forlater du appen, får du i stedet «Klar til installasjon»; trykk for å fortsette. Første gang må du eventuelt tillate installasjon fra Nødkontakter. Android ber alltid om bekreftelse. Avbrutt installasjon åpnes ikke på nytt automatisk; bruk **Installer** når du er klar.

Oppdateringssjekken sender ingen kontakter, telefonnumre eller innstillinger. GitHub mottar vanlig nettverksinformasjon som IP-adresse og appens User-Agent. Ingen konto eller API-nøkkel trengs. Anropsfunksjonen fungerer uten internett, også hvis oppdateringssjekken feiler.

## Nytt i 1.2 – velg lyd og volum for varslingsalarmer

Under **Alarmer → Alarmlyd og volum** velger du en alarmtone fra telefonens lydvelger eller **Velg lydfil**. Valgt lyd kopieres til privat lagring (maks. 20 MB per fil), slik at den kan brukes etter omstart og oppdatering uten videre tilgang til kildefilen. **Bruk telefonens alarmlyd** fjerner det egne lydvalget.

Volumskyveren går fra **0 til 100 %** og gjelder alle varslingsutløsere. 100 % bruker telefonens gjeldende alarmvolum; lavere verdier demper bare denne appens varslingsalarm. Appen endrer ikke systemvolumet. Både telefonens alarmvolum på null og appvolum 0 kan derfor gjøre alarmen lydløs, og appen viser en advarsel. Dette er separate innstillinger fra ringetone/volum for telefonanrop.

Endringer brukes ved neste alarm, femsekunderstest eller **Spill alarmen igjen**. En aktiv alarm fortsetter med lydinnstillingene den startet med. Valg av ny fil/lydvelger er deaktivert under aktiv alarm for å unngå at en forhåndsvisning forstyrrer alarmen. Lydtesten kan brukes også før du oppretter en varslingsutløser. Den tester ikke Home Assistant-levering.

En egen lyd som mangler, ikke lar seg spille eller ikke blir klar innen fristen, prøves erstattet med telefonens alarmlyd ved samme valgte appvolum. Alarmkortet opplyser når denne reserven brukes. Standard etter oppdatering er uendret: telefonens alarmlyd og 100 %. Regler, koder, alarmtekster, tidsgrenser og telefonanropslyd beholdes.

## Nytt i 1.1.1 – alarm fra andre appers varsler

Åpne fanen **Alarmer → Legg til utløser**. Velg en installert kildeapp, en kode som varselet må inneholde og teksten du vil se når alarmen utløses. Du kan ha opptil 100 regler, for eksempel én for brann og én for innbrudd fra Home Assistant. Hver regel kan slås av separat. Overvåkingen er av som standard og er uavhengig av bryteren for prioriterte telefonanrop.

Gi **varseltilgang**, tillat appens egne varsler og bakgrunnsstart, og slå på **Overvåk varsler**. Androids varseltilgang gjelder teknisk alle apper; denne appen forkaster andre kildeapper før den leser meldingsteksten og lagrer ikke mottatt varselinnhold. Hvis Android viser «Begrenset innstilling» for APK-installasjonen, åpne appinformasjonen i Android og tillat begrensede innstillinger bare hvis du stoler på appen. Det finnes hjelp og en snarvei på Alarmer-siden.

Koden må stå som **synlig tekst i varselets tittel eller melding**, med samme store/små bokstaver. Det er en vanlig tekstsammenligning, ikke et regulært uttrykk eller en autentiseringsnøkkel. Koden må finnes samlet i ett tekstfelt. Skjult push-data, bilder og data som bare finnes i en Home Assistant-`tag`, utløser ikke alarm. Bruk gjerne en særegen kode som `EC_FIRE_A4C9`, slik at vanlige statusmeldinger ikke matcher ved et uhell.

Alarmen bruker valgt **alarmlyd og appvolum** fra Alarmer. Uten eget lydvalg brukes telefonens alarmlyd, med telefonens ringetone som reserve hvis ingen alarmlyd er valgt. Appen endrer ikke systemvolumet. Lyd spilles til du stopper den eller i høyst **10 minutter** per alarmøkt. Etter tidsgrensen blir alarmen stående til du kvitterer; du kan velge å spille den igjen. Testalarmer varer **5 sekunder**. De separate anropslyd-/vibreringsinnstillingene beholdes. Varslingsalarmen starter ingen egen vibreringssløyfe som kan stoppe vibreringen ved et telefonanrop.

Teksten vises i et alarmvarsel og en egen alarmskjerm med **Stopp alle alarmer**. På nyere Android kan du gi den valgfrie tillatelsen til alarm over låseskjermen; Android velger om fullskjerm eller banner vises. Uten denne tillatelsen kan lyd og vanlig varsel fortsatt fungere. Flere utløste regeltekster vises samlet, uten at en innbruddsalarm erstatter en pågående brannalarm. Gamle stoppknapper kan ikke stoppe en ny alarmøkt.

Dette er **tilleggsvarsling**: Home Assistant må levere varselet, Android må tillate varseltilgang/bakgrunnsstart, og alarmvolum/DND må tillate lyd. Behold fysiske røykvarslere i drift. Bruk Test alarm, og test deretter hele kjeden med et ekte varsel når skjermen er låst og appen er lukket. Lokale lydtester beviser ikke at push-levering fungerer.

### Home Assistant-eksempel

Opprett to regler i appen og velg den Home Assistant-appen som faktisk er installert på telefonen:

| Bruk | Kode | Eksempel på egen alarmtekst |
| --- | --- | --- |
| Brann | `EC_FIRE_A4C9` | `BRANN I BOLIGEN – sjekk røykvarslerne` |
| Innbrudd | `EC_INTRUSION_B8D1` | `BOLIGALARM – mulig innbrudd` |

Send for eksempel denne handlingen fra Home Assistant. Bytt ut `DIN_TELEFON` med ditt faktiske `notify.mobile_app_…`-navn:

```yaml
action: notify.mobile_app_DIN_TELEFON
data:
  title: "Home Assistant"
  message: "EC_FIRE_A4C9 – røykvarsler utløst"
  data:
    priority: high
    ttl: 0
    tag: "ec-fire-{{ now().timestamp() }}"
```

For boligalarmen sender du i stedet `EC_INTRUSION_B8D1` i `message` og en egen `tag`. En ny publisering med nytt postingstidspunkt kan utløse igjen selv om kildeappen gjenbruker en tag. Identiske systemtilbakekallinger med samme varselnøkkel, postingstid og regel utløser bare én gang. Appen fjerner ikke det opprinnelige Home Assistant-varselet.

[Home Assistant: prioriterte Android-varsler](https://companion.home-assistant.io/docs/notifications/critical-notifications/). Høy prioritet og `ttl: 0` hjelper rask levering, men er ikke en leveringsgaranti. Ingen Home Assistant-server, API-nøkkel eller integrasjonstilgang konfigureres av denne appen.

## Nytt i 1.0 – språk og appnavn

Appnavnet følger **telefonens systemspråk**: **Nødkontakter** på norsk (bokmål/nynorsk/no), ellers **Emergency contacts**. Språket inne i appen velges separat under **Innstillinger → Språk**.

Ved nyinstallasjon vises en språkvelger **på engelsk**, med språkene skrevet på sine egne språk. Telefonens språk er forhåndsvalgt hvis det støttes. Valget må bekreftes med Continue. Eksisterende installasjoner beholder data og får ikke en ny førstegangsveiviser. Uten et eget språkvalg følger grensesnittet telefonens språk, med engelsk som reserve og norsk bokmål for norske språkvarianter.

Språk: norsk bokmål, engelsk, tysk, spansk, svensk, dansk, finsk, islandsk, portugisisk, forenklet kinesisk, japansk og fransk. Portugisisk bruker europeisk ordvalg; kinesisk bruker forenklede tegn. Språkvalget er innebygd og fungerer uten nett. Det endrer ikke kontakter, navn brukeren har skrevet, ringetoner eller regler. Appens navn i startskjermen følger fortsatt systemspråket, selv om grensesnittet har et annet språk.

Prototype-merket er fjernet i 1.0. Brukeren har rapportert fungerende anropsvarsling på **to Samsung-telefoner, OnePlus og Google Pixel**. Dette er rapporterte brukertester; eksakte modeller, Android-versjoner og APK-versjoner er ikke oppgitt. Ny språkvisning må også gjennomgås på telefonene.

## Nytt i 0.8 – eget stille tidsrom per kontakt

Åpne **Nødkontakter → Rediger og velg regler → Stilleperiode for denne kontakten**. Slå på **Eget tidsrom uten ekstra lyd** og velg **Fra** og **Til** med klokkevelgeren. Trykk **Lagre**.

Tidsrommet gjelder hver dag, bare den kontakten. Eksempel: 22:00–07:00 varer til neste morgen. Start er inkludert, slutt er ikke inkludert; like klokkeslett betyr hele døgnet. Telefonens lokale tidssone brukes. Slå av bryteren og lagre for å fjerne tidsrommet. Gamle kontakter får ingen ny stilleperiode automatisk.

Appens ekstra lyd og vibrering holdes av i tidsrommet; anropet kommer fortsatt frem. Telefonappens vanlige ringing følger telefonens lydinnstillinger. Eksisterende globale/valgte stilleperioder kan fortsatt gjelde i tillegg, under **Andre stilleperioder**. **Ingen andre stilleperioder** slår bare av de delte periodene, mens kontaktens eget tidsrom beholdes. Den eksisterende manuelle overstyringen av alle stilleperioder gjelder også her, og vises med en forklaring i redigeringen når den er på.

## Nytt i 0.7 – oppdateringsvarsler

- Periodisk sjekk med WorkManager, også når appen sjelden åpnes. Ingen permanent oppdateringstjeneste.
- Ett varsel per ny, kompatibel versjon. Varsler må være tillatt i Android.
- Varsel åpner Innstillinger ved nedlastingskortet, også når appen allerede er åpen.
- DownloadManager henter APK-en. Appen kontrollerer størrelse, SHA-256, pakkenavn, versjonskode og samme signeringssertifikat før den deler en privat kopi med pakkeinstallasjonen.
- Nedlastingsstatus beholdes etter at prosessen avsluttes. Mislykkede nedlastinger kan prøves igjen.
- Eksisterende anropsregler og alle lydfiler er uendret fra 0.6; nye manifesttillegg har en egen kontrollsum.

## Nytt i 0.6 – lydvalg

- Velg en egen standardringetone fra telefonens ringetonevelger eller en lydfil.
- Uten egen standardringetone brukes alltid telefonens valgte ringetone, som før. Dette er fortsatt standard ved oppdatering.
- Velg egen ringetone per nødkontakt under **Nødkontakter → Ringetone og lydtest**. Kontakten kan følge appens standard eller bruke telefonens ringetone direkte.
- Slå appens ekstra vibrering av/på.
- Still appens lydstyrke fra 0 til 100 %. Dette er demping av appens avspilling innenfor telefonens gjeldende alarmvolum, uten å endre systemvolum. 100 % og vibrering på er standard som før.
- Valgte filer kopieres til privat lagring (maks. 20 MB per lydfil) og beholdes ved appoppdatering. Appen trenger ingen ny fil-/medietillatelse.

Hvis en egen tone blir utilgjengelig eller ikke kan spilles, prøves telefonens ringetone med den samme valgte lydstyrken. Ingen alarmtone erstatter telefonens ringetone. Valgene gjelder appens ekstra varsling; vanlig ringing i telefonappen endres ikke.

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

Den opprinnelige ringetonespilleren, vibreringsspilleren, ringestatusporten, den opprinnelige nummerregelen og systemdiagnostikken er **byte for byte identiske med 0.3**. De brukes fortsatt når lydvalgene står på standard. Foreground-start, telefonovervåking, stopp og tidsgrenser er beholdt. Fra 0.6 har RingingService en avgrenset utvidelse for de uttrykkelig ønskede lydvalgene, med en egen kontrollsum. Manifestet fra 0.7 inkluderer oppdateringstillatelser, mottakere og FileProvider, med egen kontrollsum. Fra 1.0 normaliserer kontrollen fire eksplisitte oversettelser i lydtjenestens varsel tilbake til opprinnelig innhold. Manifestet fra 1.1 har en ny fullstendig kontrollsum for varseltilgang, egen alarmtjeneste/-skjerm, fullskjermtillatelse og synlighet av startbare apper. Eksisterende anropstjenester er uendret.

`verifyStableCore` kontrollerer SHA-256 mot `docs/CORE-0.3-SHA256.properties` , den gjennomgåtte lydutvidelsen i `docs/CORE-AUDIO-0.6-SHA256.properties` og manifestutvidelsene i `docs/CORE-UPDATES-0.7-SHA256.properties` og `docs/CORE-NOTIFICATION-ALARMS-1.1-SHA256.properties` før bygging. Både debug- og release-APK-bygg krever også enhetstester og Android Lint. WorkManager 2.10.1 er lagt til for bakgrunnssjekk; øvrige direkte avhengigheter er beholdt. `org.json` brukes bare som JVM-testavhengighet; appen bruker Androids innebygde JSON-støtte. En egen regresjonstest sammenligner den nye regelmotorens standardoppførsel med den opprinnelige regelen over 32 kombinasjoner.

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

Appen kan bare dempe sin egen avspilling i forhold til gjeldende alarmvolum. Systemets alarmvolum på null gir derfor fortsatt ingen lyd, uansett appens prosentvalg. Vibrering kan også begrenses av telefonens egne regler.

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

- [Lydvalg og regresjonsvern i 0.6](docs/LYD-0.6.md)
- [Oppdateringer og publisering](docs/OPPDATERINGER.md)
- [Verifisering og praktiske grenser](docs/VERIFISERING.md)
- [Testplan for telefonen](docs/TESTPLAN.md)
- [Teknisk rapport](docs/TEKNISK-RAPPORT.md)
- [Regler, migrering og regresjonsvern i 0.4](docs/REGLER-0.4.md)
- [Tillatelser og personvern](docs/TILLATELSER.md)
- [Tredjepart](docs/TREDJEPART.md)
- [Opprinnelig prosjektbeskrivelse](docs/PROSJEKTBESKRIVELSE.md)

`domain/` inneholder testbar Kotlin-logikk for nummermatching, regler, stilleperioder, gjentatte anrop og lagringsformat. `data/` lagrer kontakter, regler og tidsbegrensede anropsmarkører i DataStore. `telecom/` beholder systemets tillatende screening og vurderer regler før eksisterende lydtjeneste. `audio/` beholder de to opprinnelige spillerne og har fra 0.6 en valgfri konfigurerbar spiller med testbar livssykluskontroll. `ui/` inneholder de fire sidene og redigeringsdialogene.

## Bidra

Issues og pull requests er velkomne. Kjør `scripts/verify.sh` før innsending. Dette kontrollerer også at oversettelser er fullstendige, at formateringsfeltene stemmer, og at ressursene samsvarer med oversettelseskildene i `scripts/localization/`. Etter endrede oversettelser: kjør `python3 scripts/localization/generate.py`. Endringer i anrops-/lydkjernen krever særskilt gjennomgang og fysisk regresjonstest; fjern ikke kontrollsummene bare for å få et grønt bygg. GitHub Actions kjører bygg, kjernetest, enhetstester og Lint uten tilgang til signeringsnøkkelen.

Ved egen bygging brukes en lokal debug-nøkkel hvis originalnøkkelen ikke er tilgjengelig. En slik APK kan ikke oppdatere en offisiell installasjon og skal ikke publiseres som offisiell utgave. Forker som distribuerer egne APK-er må også endre `UpdateSource` til sitt eget prosjekt.
