# Tillatelser og lokal lagring

| Tilgang | Hvorfor | Når |
| --- | --- | --- |
| `READ_PHONE_STATE` | Følge RINGING/OFFHOOK/IDLE og velge én aktiv SIM, slik at lyd kan stoppes | Etter brukerens trykk på «Gi tillatelser» |
| `READ_CONTACTS` | Android krever dette for å sende screeninghendelser også for lagrede kontakter | Samme tillatelsesknapp; appen leser bare navnet og nummeret brukeren velger |
| `ROLE_CALL_SCREENING` | Få innringernummer der Android tillater det | Egen systemdialog; erstatter eventuell annen screeningapp, ikke telefonappen |
| `POST_NOTIFICATIONS` | Vise aktiv avspilling fra Android 13 | Via tillatelsesknappen; FGS har uansett eget systemkrav om varsel |
| `FOREGROUND_SERVICE` | Kortvarig tjeneste under anrop/lydtest | Manifesttillatelse |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Angir riktig lydtjenestetype på Android 14+ | Manifesttillatelse |
| `VIBRATE` | Pulserende vibrering samtidig med ekstra ringetone og ved lydtest | Vanlig manifesttillatelse, ingen ny tillatelsesdialog |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | La brukeren søke om unntak for nødvendig start av lydtjenesten ved anrop | Bare etter trykk på «Tillat oppstart ved anrop»; Android viser systemdialog, og brukerens valg kontrolleres etterpå |
| `WAKE_LOCK` | Holde CPU våken for stoppbehandling kun mens lydtjenesten kjører, høyst 91 sekunder | Manifesttillatelse; tidsbegrenset og slippes ved stopp |
| `BIND_SCREENING_SERVICE` | Sikrer at bare systemet binder til screeningtjenesten | Krav på tjenesten, ikke en tilgang appen ber brukeren om |

Ingen `READ_CALL_LOG`, mikrofon, opptak, automatisk anropsbesvaring, eksakte alarmer, overlegg, DND-endring eller automatisk batteriunntak.

DataStore lagrer valgte kontaktnavn og numre i E.164, valgt land, av/på og maks. 60 logglinjer i appens private lagring. Ingen egen krypteringsnøkkel eller databasekryptering er lagt til; beskyttelsen bygger på Androids appsandkasse og enhetens kryptering. `allowBackup=false` er satt, med eksplisitte utelatelser fra skybackup og enhetsoverføring på Android 12+. Navn og nummer slettes med «Fjern» eller ved sletting av appdata. Logg kan slettes separat i appen. Ingen nummer eller navn legges i varsler eller diagnostikk. Ingen konto, server, reklame eller sporing.

Hvis telefonstatus, rolle eller entydig SIM mangler, starter ikke anropslyden. Systemet kan unnlate å sende screeninghendelser for lagrede kontakter når kontakttillatelsen mangler. Appen viser dette i diagnostikken. Ukjent/skjult nummer gir ikke treff.

Versjon 0.3 legger til direkte søknad om batteriunntak fordi skjermbildet fra fysisk testing viser gjentatte feil før lydtjenesten starter. Appen endrer ikke batterivalget automatisk. Unntaket er en dokumentert mulighet for bakgrunnsstart; telefonprodusenten kan ha egne begrensninger. Tjenesten kjører fortsatt bare under anrop eller femsekunderstesten.

## Versjon 0.4

Ingen nye Android-tillatelser eller avhengigheter er lagt til; manifestet er identisk med 0.3. DataStore inneholder i tillegg globale og individuelle regler, navn på stilleperioder, ukedager/klokkeslett og tidsbegrensede tellere for relevante anrop. Diagnostikkloggen inneholder fortsatt ingen navn eller numre. Tellere har maksimalt femten minutters gyldighet og ryddes ved neste anrop eller appåpning, ved endrede regler og ved omstart. Det kjøres ingen egen slettejobb i bakgrunnen. Se REGLER-0.4.md for gjenstående byte i lagringen mellom tilganger og håndtering av skadde regeldata.

## Versjon 0.5 – GitHub-oppdateringer

`INTERNET` legges til for brukerens ønskede oppdateringssjekk. Det er ingen andre nye tillatelser. Når grensesnittet åpnes, hentes metadata fra `api.github.com/repos/isaksen20/nodkontakter-android/releases/latest` og denne utgivelsens `update.json`. Én vellykket automatisk sjekk per døgn; mislykket automatisk sjekk prøves tidligst etter én time. Manuell sjekk kan kjøres når som helst. Automatisk sjekk kan slås av. Ingen nettverkskode er lagt til i anropsfiltrering eller lydtjeneste.

Kontakter, anropsdata og innstillinger lastes ikke opp. GitHub ser vanlig tilkoblingsinformasjon som IP-adresse og User-Agent. Ved trykk på Last ned får Androids DownloadManager APK-URL-en og lagrer filen i Nedlastinger. Ingen egen installasjonstillatelse eller stille installasjon er lagt til; brukeren åpner nedlastingen og bekrefter Androids installasjon.

Oppdateringsvalget, sist sjekket tidspunkt og bufrede offentlige metadata ligger separat fra kontakt- og regeldata. Den eksisterende anropsfunksjonen trenger fortsatt ikke nettverk.

## Versjon 0.6 – valgfrie lydinnstillinger

Ingen nye Android-tillatelser er lagt til. Ringetonevelger/dokumentvelger gir tilgang til den valgte kilden, som kopieres til privat lagring. Appen laster ikke opp lydfiler. Lydinnstillinger og UUID-navngitte lydkopier beholdes ved vanlig oppdatering og slettes ved avinstallering eller sletting av appdata. Ubrukte kopier ryddes ved endrede valg. SharedPreferences for lyd er omfattet av de samme eksisterende backup-unntakene som øvrige private data.

## Versjon 0.7 – bakgrunnssjekk og pakkeinstallasjon

`REQUEST_INSTALL_PACKAGES` lar appen foreslå installasjon av oppdateringen brukeren har lastet ned. Androids separate «Tillat fra denne kilden» må godkjennes av brukeren, og hver installasjon bekreftes i pakkeinstallasjonen. Appen har ingen rett til stille installasjon.

WorkManager 2.10.1 legger til `ACCESS_NETWORK_STATE` og `RECEIVE_BOOT_COMPLETED` i sammenslått manifest for nettkrav og gjenoppretting av planlagt arbeid. WorkManager bruker også den eksisterende `WAKE_LOCK`-tillatelsen kortvarig under arbeid. Ingen eksakte alarmer eller ny permanent foreground-tjeneste.

`POST_NOTIFICATIONS` brukes også til vanlige oppdateringsvarsler. Egen kanal «Appoppdateringer» følger Androids varselinnstillinger; den bruker ikke alarmkanalen for lydavspilling. Tillatelse kan gis fra Appoppdateringer. Avslag hindrer ikke anropslogikk eller manuell oppdateringssjekk.

En ikke-eksportert FileProvider deler bare APK-kopier under privat `files/updates/`, med midlertidig lesetilgang ved brukerinitiert installasjon. Mottakeren for DownloadManager er eksportert for systemnedlasteren, men aksepterer bare den privat lagrede nedlastings-ID-en, velger aldri filbane fra en ekstern avsender og åpner ingen aktivitet. Installasjonsvarselet kontrollerer også et tilfeldig token. APK-en kontrolleres før deling. Se OPPDATERINGER.md.

## Versjon 0.8 – eget tidsrom per kontakt

Ingen nye tillatelser, avhengigheter, nettverksforespørsler eller bakgrunnsjobber. Kontaktens valgfrie daglige fra–til-tider lagres sammen med øvrige kontaktregler i privat DataStore. Tidene vurderes ved innkommende anrop; ingen alarmjobb planlegges. Ingen tidsplaner lastes opp. Ringetone- og oppdateringsfunksjonen er beholdt.

## Versjon 1.0 – språk

Ingen nye tillatelser eller produksjonsavhengigheter. Språkvalg og fullført førstegangsvalg lagres i privat SharedPreferences og lastes ikke opp. Oversettelser er med i APK-en og krever ikke nett. Kontakter, regler og lyddata har samme lagring som tidligere. Manifestets eneste endring fra 0.8 er ressursbasert appnavn uten prototype-merke; pakkenavn og signeringssertifikat beholdes.

## Versjon 1.1 – varslingsutløste alarmer

Ingen tilgang gis automatisk. Brukeren velger Androids spesialtilgang for varsler. `AlarmNotificationListener` er eksportert kun for binding beskyttet av `BIND_NOTIFICATION_LISTENER_SERVICE`, slik Android krever. Dette er et signaturkrav på tjenesten, ikke en vanlig runtime-tillatelse som appen kan tildele seg selv. Android gir teknisk tilgang til varsler fra alle apper. Appen sjekker global aktivering, kildepakkens faktiske navn, gjeldende telefonprofil og aktive regler før den leser tekst. Andre appers varsler, egne varsler og gruppeoppsummeringer ignoreres. Synlig tittel, melding, utvidet tekst og tekstlinjer behandles kortvarig i minnet. Bilder, skjulte data og annen varselhistorikk leses ikke. Det opprinnelige varselet endres eller slettes ikke.

`USE_FULL_SCREEN_INTENT` er lagt til for faktiske alarmer. Fra Android 14 sjekkes brukerens separate tillatelse; uten tillatelse brukes vanlig alarmvarsel uten fullskjermforsøk. En egen ikke-eksportert Activity kan vises over låseskjermen og slå på skjermen; den låser ikke opp telefonen. Alarmteksten som brukeren selv velger vises offentlig på låseskjermen. Det er ikke teksten i det mottatte varselet.

En avgrenset `queries`-deklarasjon viser startbare apper i samme telefonprofil til kildevelgeren. Ingen `QUERY_ALL_PACKAGES` er lagt til. Den separate alarmlydtjenesten er ikke eksportert og bruker den eksisterende mediaPlayback-/foreground-/WAKE_LOCK-tillatelsen. Den kjører bare under lydavspilling, med tidsgrense 10 minutter (test 5 sekunder). Den endrer ikke globalt volum, lydfokus eller anropslydtjenesten og bruker ingen delt vibreringsavbrytelse. Ingen mikrofon-, anropslogg-, eksakt-alarm- eller overleggstillatelse legges til.

Regler (kildepakke/navn, matchkode, egen alarmtekst og av/på), ventende alarmtekster og maksimalt 1024 hashkvitteringer lagres separat i privat SharedPreferences. Kvitteringer inneholder ikke varselnøkler eller meldingstekst i klartekst. Innkommende meldinger lagres ikke. Ingen av disse dataene lastes opp. Backup er fortsatt deaktivert. Koder er tekstfiltre, ikke autentiseringsnøkler. Ved sletting/nullstilling slettes disse regeldataene uten å endre nødkontakter eller lydinnstillinger for anrop.

Kilder: [NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService), [Androids fullskjermvarsler](https://developer.android.com/develop/ui/views/notifications/time-sensitive), [begrensede innstillinger](https://support.google.com/android/answer/12623953).

## Versjon 1.2 – egen lyd for varslingsalarmer

Ingen nye tillatelser, avhengigheter eller manifestendringer. Androids alarmtonevelger/dokumentvelger gir tilgang til den valgte filen. Den kopieres til appens private `notification_alarm_sounds/`-mappe med UUID-navn, maks. 20 MB, og kontrolleres for faktisk lydinnhold. Det lagres ingen ekstern filsti i avspillingsinnstillingene. Lydvalget og prosentvolumet lagres separat i private SharedPreferences (`notification_alarm_audio`). Ubrukte kopier ryddes når ingen varslingsalarm er aktiv; en fil som fortsatt kan være i bruk slettes ikke under en aktiv alarm. Tilbakestilling av varslingsalarmer tilbakestiller også disse innstillingene, uten å endre anropslyd.

Det kopierte lydinnholdet lastes ikke opp. Ingen bred fil-/medietillatelse eller varig URI-tilgang er nødvendig. Begge lydsystemer bruker fortsatt Androids alarmstrøm, men varslingsalarmens spiller har eget gain og endrer ikke telefonens alarmvolum eller eksisterende anropsinnstillinger.
