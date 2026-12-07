# Teknisk gjennomførbarhet – 21. november 2026

## Anbefaling og avgrensning

Brukeren har testet 0.1 med et ekte anrop og bekreftet hørbar alarmlyd i lydløsmodus. Ikke forstyrr ga ingen lyd og er nedprioritert etter brukerens ønske. Modell, Android-versjon, stopptester og øvrige testbetingelser er ikke oppgitt. Versjon 0.2 bygger videre med flere nødkontakter, systemets kontaktvelger, telefonens standardringetone og vibrering. Et senere skjermbilde viser flere feil før lydtjenesten starter. Loggteksten i 0.2 slår sammen flere årsaker og beviser ikke nøyaktig unntakstype. Det finnes også én slik feil i 0.1-loggen.

Anbefalt kjede: systembundet `CallScreeningService` → nummernormalisering og lokal regel → kortvarig `mediaPlayback` foreground service → `MediaPlayer` med `USAGE_ALARM` → telefonstatus som stopper lyd. Den vanlige telefonappen beholdes. Ingen nettverkstilgang eller anropsloggtilgang.

## Anropsidentifikasjon

`ROLE_CALL_SCREENING` er en separat rolle, tilgjengelig fra API 29. Android sender innkommende og utgående telefonanrop; prototypen behandler bare innkommende. Den svarer straks med en tillatende respons før lagring og lydstart. Femsekundersfristen må holdes. Anrop endres ikke.

Lagrede kontakter krever `READ_CONTACTS` for å bli sendt til screening. Skjult, ukjent, utilgjengelig og telefonautomatpresentasjon sendes ikke; bare `tel:`-anrop omfattes. WhatsApp og andre separate VoIP-apper omfattes derfor ikke. Manglende screeninghendelse kan ikke logges av appen.

Kilde: [CallScreeningService](https://developer.android.com/reference/android/telecom/CallScreeningService).

Nummer normaliseres til E.164 med Googles libphonenumber. Landkontekst velges eksplisitt, med NO som standard. Ingen suffiksmatching; ugyldige numre og internnumre avvises. Kilde: [libphonenumber](https://github.com/google/libphonenumber).

## Bakgrunnsstart er et eget risikopunkt

API 31+ begrenser start av foreground services fra bakgrunnen. Anropsfiltreringsrollen alene behandles ikke som en universell garanti for at en separat lydtjeneste kan startes. Prototypen forsøker start ved screening, fanger avvisning og logger en fast feilmelding. Fra 0.3 viser den en direkte, brukerinitiert systemdialog for batteriunntak og logger om unntaket er gitt. Feilloggen skiller nå eksplisitt mellom tidsavbrudd, avvist foreground-start, manglende tillatelse og annen behandlingsfeil. Brukeren kan selv velge unntak fra batterioptimalisering, som er et dokumentert unntak fra startbegrensningen. Dette løser ikke nødvendigvis produsentens øvrige begrensninger.

Ingen overlegg, falske eksakte alarmer eller automatisk endring av DND brukes. Dersom bakgrunnsstart feiler på testtelefonen også med et brukerbestemt batteriunntak, må arkitekturen revurderes før flere funksjoner bygges.

Kilde: [FGS-start fra bakgrunnen](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start).

For API 34+ deklareres typen `mediaPlayback` med tilhørende tillatelse. `phoneCall` er ikke valgt: appen administrerer ikke en egen samtale og er ikke standard telefonapp. En kort lydtjeneste avsluttes etter hvert anrop, er `START_NOT_STICKY` og starter ikke fra BOOT_COMPLETED.

Kilde: [Foregound service-typer](https://developer.android.com/develop/background-work/services/fgs/service-types).

## Lyd, DND og volum

`USAGE_ALARM` beskriver lydens bruk, ikke en tillatelse til å overstyre alle lydregler. `MediaPlayer` bruker nå telefonens valgte standardringetone via `RingtoneManager.TYPE_RINGTONE`, men beholder `USAGE_ALARM` for avspilling i lydløsmodus. Forsterkning er 1,0 i spilleren, med systemets eksisterende alarmvolum som øvre ramme. Ingen endring av systemvolum, ringemodus, DND eller lydruting. Alarmvolum null, manglende lydfil og produsentstyrt demping kan gi stillhet.

Normal ringemodus med positivt ringevolum og DND av bruker bare den ordinære ringetonen. Ved DND forsøkes ekstra lyd, men vanlig ringelyd kan også være tillatt av systemet; mulig dobbeltlyd i denne situasjonen må testes. Prototypen demper ikke telefonappen.

Kilde: [AudioAttributes](https://developer.android.com/reference/android/media/AudioAttributes).

DND med «ingen avbrudd» kan blokkere alarmer. Ved prioritetsmodus må brukeren kontrollere at alarmer er tillatt. Diagnostikken hevder ikke at avspilling eller faktisk hørbarhet er bekreftet. Ingen tilgang til å endre DND etterspørres. Androids egen funksjon for gjentatte anrop kan slippe gjennom den ordinære ringetonen uavhengig av appens fremtidige regler.

Kilde: [NotificationManager](https://developer.android.com/reference/android/app/NotificationManager).

## Stoppsignaler og feilsikkerhet

`TelephonyCallback.CallStateListener` brukes fra API 31; `PhoneStateListener` er kompatibilitetsvei på API 29–30. `READ_PHONE_STATE` er nødvendig; callbacken gir status, ikke identiteten til innringeren. Lyd starter først ved bekreftet RINGING. Innledende IDLE før telefonen begynner å ringe får opptil fem sekunder. OFFHOOK, IDLE etter RINGING og ukjent status avslutter avspilling.

Kilde: [CallStateListener](https://developer.android.com/reference/android/telephony/TelephonyCallback.CallStateListener).

Tjenesten registrerer seg på den eneste aktive abonnementslinjen. Flere aktive SIM avvises konservativt fordi screeningdataene ikke gir en sikker per-anrop-kobling til statusstrømmen. Samtale venter støttes ikke; pågående samtalemodus avviser ekstra lyd. En ny screeninghendelse ugyldiggjør tidligere arbeid og stopper gammel tjeneste. Dette begrenser risikoen, men gir ikke en generell per-anrop-garanti ved samtidige samtaler.

Under den kortvarige tjenesten sjekkes også status hvert 500 ms som reserve. Ingen polling i hvile. Mistet tillatelse, rolle eller entydig SIM stopper tjenesten. Egen tidsvakt stopper etter maksimalt 90 sekunder; testen varer fem sekunder. En tidsbegrenset wake lock holder stoppbehandlingen våken mens anropet behandles. Den slippes ved avslutning og utløper senest etter 91 sekunder.

Kilde for statusbegrensninger: [TelephonyManager](https://developer.android.com/reference/android/telephony/TelephonyManager).

## Ringetone, vibrering og kontaktvalg i 0.2

Ringetonevalget følger systemets standard ved neste avspilling. Ingen individuell kontakt- eller SIM-ringetone velges. Manglende eller utilgjengelig ringetone gir en lokal feilmelding. Lyden erstattes ikke med en annen alarmlyd.

Vibrering gjentas med 500 ms på og 800 ms pause. Fra 0.3 starter den før lydforberedelsen, og en lydfeil stanser ikke vibreringen. Android 13+ bruker `VibrationAttributes.USAGE_ALARM`; eldre versjoner bruker alarmattributter via `AudioAttributes`. Vibreringen stoppes i samme opprydding som ringetonen ved besvart/avsluttet anrop, brukerens stopp, feil på telefonovervåkingen og tidsgrense. Mislykket vibrering avbryter ikke en fungerende ringetone. Systemet kan fortsatt begrense vibrering.

Kontaktvalg bruker `ACTION_PICK` med `CommonDataKinds.Phone.CONTENT_TYPE`, slik at brukeren velger et konkret nummer. Kun valgt navn og nummer leses i en bakgrunnstråd. Flere numre kan lagres, normaliseres og sammenlignes eksakt. Duplikatnummer oppdaterer eksisterende oppføring. Det gamle enkeltnummeret videreføres; en eksplisitt tom kontaktliste gjenoppretter det ikke. Fjerning av siste kontakt slår av funksjonen.

Kilder: [RingtoneManager](https://developer.android.com/reference/android/media/RingtoneManager), [Vibrator](https://developer.android.com/reference/android/os/Vibrator), [telefonnummer i ContactsContract](https://developer.android.com/reference/android/provider/ContactsContract.CommonDataKinds.Phone).

## Versjoner

| Android | Vurdering | Fysisk status |
| --- | --- | --- |
| 10–11 / API 29–30 | Screeningrolle og eldre statuslytter | Ikke testet |
| 12–13 / API 31–33 | Ny callback; strengere FGS-start; varslingstillatelse fra 33 | Ikke testet |
| 14 / API 34 | FGS-type og tillatelser kreves | Ikke testet |
| 15 / API 35 | Lydfokus er begrenset i bakgrunnen; media-FGS kan ikke startes fra boot | Ikke testet |
| 16 / API 36 | Prosjektets compileSdk og targetSdk; vanlig kompatibilitet må testes | Ikke testet |
| 17 / API 37 | Nye bakgrunnslydregler, også for apper med eldre target | Ikke testet; eksperimentell |

Kilder: [Android 14](https://developer.android.com/about/versions/14/changes/fgs-types-required), [Android 15](https://developer.android.com/about/versions/15/behavior-changes-15), [Android 16](https://developer.android.com/about/versions/16/behavior-changes-all).

Android 17 krever synlig aktivitet eller en foreground service som ikke er `shortService` for bakgrunnslyd, også ved target 36. Ved target 37 gjelder dessuten WIU-kapasitet, alternativt særskilt eksakt-alarmtilgang ved `USAGE_ALARM`. Lyd kan ellers feile stille. Prototypens target 36 fjerner ikke kravet til FGS. Vi legger ikke til eksakt-alarmtilgang for å omgå dette. En senere oppgradering til target 37 krever egen vurdering og fysisk test.

Kilder: [Android 17-endringer](https://developer.android.com/about/versions/17/behavior-changes-17), [Background audio hardening](https://developer.android.com/about/versions/17/changes/bg-audio).

## Referanseprosjekter

Begge prosjektene ble lest før implementeringen. Ingen appkode eller ressurser er kopiert.

- [Priority Caller](https://github.com/tribock/android-priority-caller), commit `c68c9bf91896051f7aa4fa7943edfb0637c94e48`, Apache-2.0. Bruker screening, alarmavspilling og statuslytter. Endrer også globale lydnivåer og bruker sticky tjeneste; dette er uegnet som direkte mal for kravene her. Prosjektets generelle påstander om DND regnes ikke som dokumentasjon for garantert gjennombrudd.
- [SOS Ring](https://github.com/JackRushante/SOSRing), commit `f4b962ce25475a81cc7b3dc42059cc0fbee81241`, GPL-3.0-or-later. Har vedvarende overvåking, nummer fra telefonstatusbroadcast med anropsloggtilgang og funksjoner utover lokal nødringing. Dette er en annen avveining enn ønsket her. Ingen GPL-kode er gjenbrukt.

## Etter fysisk godkjent prototype

Bygg en ren Kotlin-regelmotor med globale og individuelle regler, separate valg for ringemodus/intervall/tidsplan, og prioritert stilleperiodekontroll. Bruk `elapsedRealtime` for gjentatte anrop, deduplisert anropsidentitet, nøkkel per E.164-nummer og tidsbegrenset lokal lagring som forkastes etter omstart. Nullstill etter prioritert anrop og stilleperiode. Beregn ukeplaner ved anropsstart med `ZonedDateTime` i telefonens tidssone; ukedagen gjelder periodens startdag ved midnattspassering. Sommer-/vintertid og klokkeendring trenger egne tester. Ingen kontinuerlig planlegging eller eksakte alarmer trengs for å vurdere en tidsplan ved anropsstart.

Hvis pålitelig alarmlyd ikke lar seg bekrefte, er det praktiske offisielle alternativet Androids DND-unntak for valgte/stjernemerkede kontakter og eventuelt gjentatte anrop, sammen med vanlig ringemodus. Dette er et DND-alternativ; det gir ikke dokumentert overstyring av fysisk lydløsbryter.

## Bakgrunnsstart i 0.3

Dette er en målrettet utprøving av det dokumenterte batteriunntaket, ikke en bekreftet fysisk retting. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` brukes bare når brukeren trykker på en knapp og godkjenner Androids dialog. Ingen permanent foreground service, egen oppstart ved boot eller kunstige alarmer er lagt til. Den vanlige tillatende screeningresponsen beholdes uten ekstra venting. Lydkilden er ikke endret, siden skjermbildet viser feil før avspillingen ved de aktuelle anropene.

Kilder: [FGS-begrensninger og unntak](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), [brukerstyrte batteriunntak](https://developer.android.com/training/monitoring-device-state/doze-standby), [feilsøking av foreground services](https://developer.android.com/develop/background-work/services/fgs/troubleshooting).

## Versjon 0.4 – videre arbeid med beskyttet lydkjerne

Den separate Kotlin-regelmotoren for to anrop, stilleperioder og individuelle kontaktregler er nå implementert. Nytt grensesnitt har oversikt, kontakter, innstillinger og diagnostikk. Det legges ikke til nye tillatelser eller avhengigheter. De tre lydfilene, den opprinnelige nummerregelen, ringestatusporten, systemstatus og manifestet beholdes eksakt som i 0.3 og kontrolleres automatisk ved bygging.

Detaljert prioritet, migrering, lagringsformat, avgrensninger og sommertidspolicy finnes i [REGLER-0.4.md](REGLER-0.4.md). Faktisk telefonregresjon må fremdeles bekreftes, og det påstås ikke at Android-begrensninger kan testes bort.

## Versjon 1.0 – språk og navngiving

Språkvalget lagres i separate private SharedPreferences (`language`), med valg `system` eller en av tolv støttede språkidentifikatorer. `LanguagePolicy` er ren Kotlin og bestemmer språkvariant, engelsk reserve og navn ut fra systemspråket. Bokmål, nynorsk og `no` velger bokmål i grensesnittet. Kinesiske systemvarianter velger forenklet kinesisk; portugisiske varianter velger den portugisiske ressursen med europeisk ordvalg.

Appens manifestetikett er `@string/app_name`. Applikasjonskonteksten beholder systemspråket: norske systemvarianter har Nødkontakter, alle øvrige ressurser har Emergency contacts. Bare Activity-konteksten og tekstressursene pakkes med valgt grensesnittspråk. Dermed påvirker ikke appens språkvalg navnet på startskjermen. Språk velges inne i appen på alle støttede Android-versjoner; det legges ikke til en separat språkinnstilling i Androids appinformasjon.

Førstegangsvalget bruker eksplisitt engelske ressurser og viser native språknavn. En egen fullført-markør hindrer gjentatt veiviser. Eksisterende DataStore-fil identifiserer tidligere brukte installasjoner, slik at oppgradering beholder data uten førstegangsdialog. Språkbytte lagres før Activity gjenskapes, og skriver ikke til kontakt-, regel- eller lydlagringen. Ukedagsnavn slås opp på nytt etter språkbytte.

`AppStrings` håndterer både Compose-tekst og bakgrunnsvarsler med en hurtigbufret ressurskontekst. Gamle diagnostikk-/loggmeldinger beholdes i opprinnelig lagringsformat og oversettes ved visning gjennom den genererte, begrensede `LegacyMessages`-adapteren. Kun kjente appmeldinger sendes dit; kontaktnavn, brukerdefinerte periodenavn og filnavn beholdes. Dette unngår endringer i anropsscreening, SystemStatus og eksisterende lydlogger. I RingingService er bare fire varseltekster gjort språkavhengige.

Kildene i scripts/localization er en gjennomgåbar liste med opprinnelige meldinger, engelsk og nummererte oversettelser. generate.py lager vanlige Android-ressurser og adapteren. check.py sjekker alle språk, manglende/tomme nøkler, formateringsfelt, appnavn og byte-identisk regenerering i en midlertidig mappe. Den kjøres fra verify.sh og GitHub Actions. Det brukes ingen ekstern oversettelsestjeneste ved kjøring av appen.

Kilder: [Android-ressurser og språk](https://developer.android.com/training/basics/supporting-devices/languages), [Androids språkvalg per app](https://developer.android.com/guide/topics/resources/app-languages).

## Versjon 1.1 – egen varslingsalarm

Funksjonen ligger i notificationalarms/ med ren Kotlin-regelmodell/-kodek, privat lager, en systembundet NotificationListenerService og egen lydtjeneste/Activity. Ingen kildefiler i audio/, telecom/, domain/ eller eksisterende datalagring er endret fra 1.0. MainActivity har ny fane og viser ventende alarmer på oversikten; oppdateringsrutingen til Innstillinger (side 2) beholdes. Applikasjonen har kun en ny lazy referanse til det uavhengige lageret.

Filtre krever riktig kildepakke og ett synlig tekstfelt som inneholder hele koden med korrekt store/små bokstaver. Koden brukes ikke som regex. Flere regler kan matches samtidig. Gruppeoppsummeringer og andre brukerprofiler forkastes. Det gjennomføres ingen skanning av activeNotifications ved tilkobling, slik at gamle aktive varsler ikke spilles av på nytt bare fordi tjenesten kobles til.

En kvittering er SHA-256 av Androids varselnøkkel, postingstid og regel-ID. Den beholdes etter stopp for å undertrykke identiske callbacks og avgrenses til 1024 siste poster. En ny postingstid er en ny publisering og kan varsle på nytt, også ved samme Home Assistant-tag. Alarmøktens tilfeldige token beskytter mot gamle stoppknapper. Start/stopp-kommandoer serialiseres på hovedtråden, mens matching/lagring kan gå på IO. Aktive regeltekster er øyeblikksbilder og forsvinner ikke ved sletting/redigering av en regel. En ekte alarm erstatter testtilstand og forlenger da testens frist til den ordinære alarmfristen; reelle alarmer stoppes aldri som en femsekunderstest.

Lydtjenesten har eget MediaPlayer-objekt med USAGE_ALARM, eget varsel og egen tidsbegrenset wake lock. Ingen systemvolumendring, lydfokusendring, vibreringskansellering eller styring av eksisterende RingingService. Testgrensen er 5 sekunder, ordinær grense 10 minutter. Nye meldinger i en allerede aktiv ordinær økt starter ikke timeren på nytt; brukerens eksplisitte «Spill alarmen igjen» kan starte en ny lydperiode. En åtte-sekunders klargjøringsfrist håndterer lydfiler som ikke blir klare. Spillerfeil etter en gammel frigitt spiller ignoreres.

Ved stopp av lyd på grunn av feil/tidsgrense beholdes alarmen som et ventende varsel og i appen. START_NOT_STICKY hindrer blind automatisk gjenstart ved prosessdød. Etter appomstart vises ventende alarmer med krav om brukerhandling før lyden startes igjen. En ny faktisk varselhendelse kan fremdeles starte en alarm. Foreldet PendingIntent kan ikke stoppe en nyere økt. En live alarm og kvittering av den beholdes i minnet selv hvis vedvarende lagring feiler; regelendringer rapporteres som feil hvis de ikke kan lagres. Skadde/ukjente lagringsdata slår overvåkingen av og gir eksplisitt nullstilling, uten å påvirke anropsvarslingen.

Androids regler for bakgrunnsstart gjelder også her. På Android 12+ krever aktivering at batterioptimalisering er slått av for appen; appen kan fortsatt ikke garantere produsentens bakgrunnsoppførsel. Fullskjermtillatelse og kanalinnstillinger styrer visningen separat fra lyd. Ingen Home Assistant-API-tilkobling, serverendring eller API-nøkkel kreves; funksjonen ser bare varsler som faktisk når telefonen.

Kilder: [FGS-bakgrunnsstart og batteriunntak](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), [Home Assistant: kritiske varsler](https://companion.home-assistant.io/docs/notifications/critical-notifications/).

## Versjon 1.2 – varslingsalarmens lydinnstillinger

NotificationAlarmAudio er en separat, validert modell med nullable privat filnavn, visningsnavn og volum 0–100. Manglende eller skadde lydpreferanser bruker telefonens alarmlyd og gain 1.0, så oppgradering ikke krever migrering av eksisterende triggerdata. Notifikasjonsreglenes JSON-skjema, kvitteringer og aktive alarmtekster er uendret. Anropslydklassene og deres lagringsformat er uendret.

En ny lydrepository kopierer bare brukerens valgte content/android.resource-kilde til privat lagring. Kopieringen er begrenset til 20 MB, tomme filer avvises, og Androids metadata sjekker lydinnhold og varighet. Delvis import slettes og et mislykket valg erstatter ikke den sist lagrede profilen. Lagring av volum og lyd serialiseres med mutex. Filrydding skjer først uten aktive varslingsalarmer og skal ikke gjøre en vellykket lagring ugyldig om rydding feiler.

NotificationAlarmSoundPlayer bruker den eksisterende, uendrede RingtonePlaybackController med egen fabrikk. PHONE-kilden betyr her telefonens gjeldende alarmtone (deretter ringetone om ingen alarmtone er valgt), via Settings-URI slik at Androids tonecache kan brukes uten bred medielesetillatelse. CUSTOM bruker en privat kopi. Begge forsøk får samme gain. Den allerede testede livssyklusen gir én reserve, 2,5 sekunders klargjøringsfrist per forsøk og ingen gjenopptakelse etter stopp eller foreldede callbacks. Spillerfabrikken sjekker også alarmøkt før play. Ingen lydfokus-/systemvolumendring gjøres.

En aktiv alarm beholder startprofilen ved endringer i UI. Eksplisitt replay tar et nytt lydsnapshot, og en ekte alarm som overtar en test oppretter også avspilling fra gjeldende lydinnstillinger; den overtar ikke utilsiktet en gammel tests demping. Femsekunders-/timinuttersgrenser og 1.1.1-håndteringen av test/ekte alarm ved tidsgrensen beholdes. Ny masteraktivering av overvåking krever også positivt appvolum; dersom en allerede aktiv overvåking dempes til null vises dette, mens varsler og alarmkort fortsatt kan utløses.

Kilder: [MediaPlayer.setVolume](https://developer.android.com/reference/android/media/MediaPlayer#setVolume(float,float)), [Androids tonevelger](https://developer.android.com/reference/android/media/RingtoneManager#ACTION_RINGTONE_PICKER).
