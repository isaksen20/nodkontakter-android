# Prosjektbeskrivelse – Emergency Bypass for Android

## 1. Prosjektets formål

Jeg ønsker å utvikle en Android-applikasjon som gjenskaper og videreutvikler funksjonen «Emergency Bypass» fra Apple iPhone.

Appen skal gjøre det mulig å velge bestemte kontakter som får lov til å ringe med lyd selv om Android-telefonen er satt i lydløsmodus, vibrasjonsmodus eller «Ikke forstyrr».

Hovedideen er å bruke Androids alarmlydkanal til å spille av en egen ringetone når en godkjent nødkontakt ringer.

Appen skal også ha avansert, men brukervennlig styring av når nødkontakter får ringe gjennom. Brukeren skal kunne bestemme om en nødkontakt får ringe gjennom umiddelbart, eller om kontakten må ringe to ganger innenfor et bestemt tidsintervall.

Det skal også være mulig å opprette tidsplaner som bestemmer når nødkontakter ikke får overstyre lydløsmodus.

Målet er en enkel og pålitelig applikasjon som fungerer uten root, uten ekstern server og uten å erstatte telefonens vanlige telefonapp.

Appen skal være på norsk, ha et moderne brukergrensesnitt og bruke minst mulig batteri.

## 2. Teknisk plattform

Bruk følgende teknologi:

- Programmeringsspråk: Kotlin.
- Brukergrensesnitt: Jetpack Compose med Material 3.
- Minimum Android-versjon: Android 10 (API 29).
- Støtte for nyere Android-versjoner, inkludert Android 14, 15 og 16.
- Undersøk også kompatibilitet med Android 17.
- Android Studio og Gradle.
- Lokal lagring med DataStore eller Room.
- Ingen krav om root.
- Ingen ekstern server.
- Ingen konto eller innlogging.
- Ingen internettilkobling nødvendig for normal bruk.
- Ferdig byggbar og installerbar APK.

Bruk moderne og offisielle Android API-er.

Prosjektet skal ha en ryddig og modulær struktur slik at det enkelt kan videreutvikles.

## 3. Registrering av innkommende anrop

Appen skal kunne registrere når noen ringer til telefonen og avgjøre om innringeren er en registrert nødkontakt.

Undersøk og bruk relevante Android API-er:

- `CallScreeningService`
- `RoleManager.ROLE_CALL_SCREENING`
- `TelephonyManager`
- `TelephonyCallback`
- `ContactsContract`

Undersøk spesielt hvordan disse API-ene kan kombineres uten at appen må erstatte standard telefonapp.

Når et anrop registreres, skal appen:

1. Hente telefonnummeret dersom Android tillater det.
2. Normalisere nummeret med korrekt landskode.
3. Sammenligne nummeret med registrerte nødkontakter.
4. Kontrollere tidsplaner og ringeregler.
5. Aktivere alternativ ringelyd dersom betingelsene er oppfylt.
6. Stoppe ringelyden når anropet besvares eller avsluttes.

Appen skal aldri blokkere, avvise, viderekoble eller besvare samtaler automatisk.

Ved bruk av `CallScreeningService` skal anrop tillates uten endring. Undersøk hvilke typer anrop tjenesten faktisk får tilgang til, inkludert begrensninger for lagrede kontakter og skjulte numre.

Ikke anta at alle innkommende anrop alltid kan identifiseres.

## 4. Overstyring av lydløsmodus

Dette er applikasjonens viktigste funksjon.

Bruk Androids lydsystem til å spille av en separat ringetone gjennom alarmlydkanalen.

Undersøk bruk av:

- `AudioManager`
- `AudioAttributes`
- `AudioAttributes.USAGE_ALARM`
- `MediaPlayer` eller annen egnet avspillingsløsning.

Ringetonen skal kunne spilles av uavhengig av vanlig ringevolum når Android tillater det.

Ønsket oppførsel:

**Normal lydmodus**

Når en nødkontakt ringer, skal appen følge kontaktens regler. Unngå dobbel ringelyd dersom den vanlige telefonappen allerede ringer.

**Vibrasjonsmodus**

Når en nødkontakt oppfyller ringereglene, skal appen spille av en hørbar ringetone.

**Lydløsmodus**

Når en nødkontakt oppfyller ringereglene, skal appen spille av ringetone gjennom alarmlydkanalen.

**Ikke forstyrr**

Når en nødkontakt oppfyller ringereglene, skal appen forsøke å spille av alarmlyd dersom Androids DND-regler tillater det.

Dersom brukeren har deaktivert alarmer i Ikke forstyrr, skal appen forklare at funksjonen kan være begrenset.

Appen skal ikke:

- Deaktivere Ikke forstyrr.
- Endre telefonens globale lydmodus.
- Endre ringevolum permanent.
- Kreve root.
- Endre innstillinger uten brukerens samtykke.

Dersom en produsent blokkerer alarmlyd i lydløsmodus, skal dette håndteres og dokumenteres.

## 5. Prioriterte nødkontakter

Appen skal ha en egen side hvor brukeren kan administrere nødkontakter.

Brukeren skal kunne:

- Velge personer fra telefonens kontaktliste.
- Legge til telefonnummer manuelt.
- Legge til flere nødkontakter.
- Fjerne nødkontakter.
- Redigere eksisterende nødkontakter.
- Velge hvilke telefonnumre tilhørende en kontakt som skal prioriteres.
- Velge egen ringetone for en kontakt.
- Velge individuelle ringeregler.
- Velge individuelle tidsplaner.
- Aktivere eller deaktivere en kontakt midlertidig.

Telefonnumre skal normaliseres korrekt, inkludert landskode og ulike skrivemåter.

Bruk gjerne et velprøvd bibliotek som libphonenumber.

Nummer som `+47 12345678` og `12345678` skal kunne identifiseres som samme norske nummer når landskonteksten tilsier det.

Ikke sammenlign numre bare ut fra de siste sifrene dersom det kan gi falske treff.

## 6. Ringeregler – ett eller to anrop

Appen skal ha to forskjellige ringemoduser.

### Modus A – Ring gjennom umiddelbart

Dette skal være standardinnstillingen.

Når en registrert nødkontakt ringer, skal ringelyden aktiveres umiddelbart dersom kontakten ikke er blokkert av en aktiv stilleperiode.

Appen skal bruke alarmlydkanalen når det er nødvendig for å overstyre lydløsmodus.

### Modus B – Krev to anrop

Brukeren skal kunne velge at nødkontakter må ringe to ganger før ekstra ringelyd aktiveres.

Når kontakten ringer første gang:

- Ingen ekstra ringelyd skal aktiveres.
- Anropet skal håndteres normalt av telefonens eksisterende telefonapp.
- Appen skal registrere telefonnummer og tidspunkt lokalt.

Når samme telefonnummer ringer igjen innenfor det valgte tidsintervallet:

- Appen skal aktivere ekstra ringelyd.
- Den andre oppringingen skal behandles som prioritert.
- Ringelyden skal fortsette frem til anropet besvares eller avsluttes.

Brukeren skal kunne velge mellom:

- 3 minutter.
- 5 minutter.
- 10 minutter.
- 15 minutter.

Standard skal være 10 minutter.

Tidsintervallet regnes fra starten av første anrop til starten av neste anrop.

To forskjellige telefonnumre skal ikke telles sammen, selv om de tilhører samme kontakt.

Et enkelt anrop skal aldri registreres som flere anrop på grunn av flere Android-hendelser.

Etter utløpt tidsintervall skal telleren nullstilles.

Når et nytt kvalifiserende førsteanrop registreres, starter en ny telleperiode.

Etter at et anrop har utløst ekstra ringelyd, skal telleren nullstilles slik at neste anrop igjen behandles som første anrop.

Unngå å kreve tilgang til hele anropsloggen. Bruk tidsbegrenset lokal registrering av relevante anropshendelser dersom dette er teknisk mulig.

Undersøk om Androids egen funksjon for gjentatte anrop i Ikke forstyrr kan komme i konflikt med appens regler.

## 7. Tidsstyring og stilleperioder

Appen skal kunne ha tidsplaner som bestemmer når nødkontakter ikke får overstyre lydløsmodus.

Eksempel:

Mandag til fredag:
22:00–06:00

Lørdag og søndag:
23:00–08:00

Når en stilleperiode er aktiv, skal appen ikke spille av ekstra ringelyd selv om en nødkontakt ringer.

Dette skal gjelde både umiddelbar ringemodus og modus med to anrop.

Brukeren skal kunne:

- Aktivere og deaktivere tidsstyring.
- Velge starttidspunkt.
- Velge sluttidspunkt.
- Velge bestemte ukedager.
- Opprette flere stilleperioder.
- Redigere stilleperioder.
- Slette stilleperioder.
- Aktivere eller deaktivere hver stilleperiode.
- Overstyre tidsstyringen manuelt.

Appen må støtte perioder som går over midnatt.

Eksempel: En stilleperiode fra mandag 22:00 til tirsdag 06:00 skal håndteres riktig.

Bruk telefonens lokale tidssone og håndter overgangen mellom sommer- og vintertid.

Tidsstyringen skal bare styre appens ekstra ringelyd. Den skal ikke endre telefonens globale lydinnstillinger.

Anrop som kommer inn under en stilleperiode, skal ikke telle mot kravet om to anrop etter at stilleperioden er avsluttet.

## 8. Individuelle regler per nødkontakt

Alle nødkontakter skal kunne følge globale standardinnstillinger eller ha egne innstillinger.

Eksempel:

**Kontakt A**
- Ring gjennom på første anrop.
- Tillatt hele døgnet.
- Bruk standard ringetone.

**Kontakt B**
- Krever to anrop innen fem minutter.
- Ingen ekstra ringelyd fra 22:00 til 07:00.
- Bruk egen ringetone.

**Kontakt C**
- Ring gjennom på første anrop.
- Ingen stilleperioder.
- Har alltid lov til å aktivere ekstra ringelyd når Android tillater det.

En kontakt med egne regler skal overstyre de globale standardinnstillingene.

Appen skal gjøre det enkelt å velge mellom:

- Bruk standardinnstillinger.
- Bruk individuelle innstillinger.

Det skal være mulig å konfigurere ringemodus, tidsintervall og stilleperioder separat.

## 9. Prioritering av regler

Lag en sentral regelmotor som avgjør om ekstra ringelyd skal aktiveres.

Kontrollene skal gjennomføres i følgende rekkefølge:

1. Er Emergency Bypass aktivert?
2. Er innringeren en registrert nødkontakt?
3. Er den aktuelle kontakten aktivert?
4. Har kontakten individuelle innstillinger?
5. Er kontakten innenfor en aktiv stilleperiode?
6. Er kontakten konfigurert for umiddelbar ringelyd eller to anrop?
7. Dersom to anrop kreves, er dette kravet oppfylt?
8. Er det teknisk mulig å aktivere ekstra ringelyd?
9. Start ringelyden dersom alle betingelsene er oppfylt.

Stilleperioder skal ha høyere prioritet enn gjentatte anrop, med mindre kontakten uttrykkelig er konfigurert til å ignorere stilleperioder.

Regelmotoren skal være uavhengig av Android-grensesnittet slik at den enkelt kan enhetstestes.

## 10. Automatisk avslutning av ringelyd

Ekstra ringelyd skal stoppe umiddelbart når:

- Brukeren besvarer anropet.
- Brukeren avviser anropet.
- Innringeren legger på.
- Anropet avsluttes av andre årsaker.

Appen skal også stoppe ringelyden dersom den mister tilgang til nødvendig anropsstatus.

Implementer en sikkerhetsmekanisme som hindrer uendelig avspilling dersom en systemhendelse uteblir.

Håndter innkommende samtale nummer to og samtale venter uten at ringelyd fra et tidligere anrop blir hengende igjen.

Ved feil skal ekstra ringelyd heller avsluttes enn å fortsette ukontrollert.

## 11. Ringetoner og lydinnstillinger

Appen skal ha mulighet for å:

- Velge standard ringetone.
- Velge ringetone fra telefonen.
- Bruke individuelle ringetoner.
- Teste ringetoner.
- Aktivere eller deaktivere vibrasjon.
- Velge ønsket alarmvolum innenfor Androids begrensninger.

Appen skal ikke endre systemets alarmvolum permanent.

Dersom den valgte avspillingsmetoden ikke støtter separat volum, skal dette forklares.

Under et prioritert anrop bør appen unngå å spille sin egen ringetone samtidig med telefonens ordinære ringetone.

Ikke gjør antakelser om at vanlig alarmlyd alltid kan spilles i absolutt lydløsmodus på alle Android-enheter.

## 12. Brukergrensesnitt

Lag et moderne og enkelt grensesnitt med Jetpack Compose og Material 3.

Språket skal være norsk som standard.

Designet skal være ryddig med støtte for mørk og lys modus.

### Hovedside

Vis:

- Emergency Bypass aktivert/deaktivert.
- Antall registrerte nødkontakter.
- Gjeldende ringemodus.
- Status for stilleperioder.
- Om nødvendige tillatelser er gitt.
- Eventuelle kompatibilitetsproblemer.

Hovedsiden skal ha en tydelig av/på-bryter.

### Nødkontakter

Vis en oversikt over kontaktene.

Hver kontakt skal vise:

- Navn.
- Telefonnummer.
- Om kontakten er aktiv.
- Ringemodus.
- Eventuell stilleperiode.

Trykk på en kontakt for å redigere innstillingene.

### Innstillinger

Innstillingssiden skal inneholde:

**Ring gjennom**
- Ved første anrop.
- Ved andre anrop.

**Intervall for gjentatte anrop**
- 3, 5, 10 eller 15 minutter.

**Stilleperioder**
- Av/på.
- Administrer tidsplaner.
- Velg ukedager.
- Velg klokkeslett.

**Lyd**
- Standard ringetone.
- Lydtest.
- Vibrasjon.
- Voluminnstillinger.

**System**
- Tillatelser.
- Batterioptimalisering.
- Kompatibilitet.
- Diagnostikk.

Unngå unødvendige undermenyer. De viktigste innstillingene skal være lett tilgjengelige.

## 13. Tillatelser og Android-integrasjon

Undersøk hvilke tillatelser som faktisk er nødvendige.

Vurder:

- `READ_CONTACTS`
- `READ_PHONE_STATE`
- `ROLE_CALL_SCREENING`
- `POST_NOTIFICATIONS`
- Nødvendige foreground-service-tillatelser dersom tjenesten brukes.

Unngå `READ_CALL_LOG` dersom funksjonen kan implementeres uten.

Ikke be om flere tillatelser enn nødvendig.

Appen skal kunne fungere uten at brukergrensesnittet er åpent.

Undersøk begrensninger på bakgrunnsaktivitet og hvilke komponenter Android tillater å starte ved innkommende samtaler.

Bruk systemstyrte tjenester fremfor kontinuerlig kjøring i bakgrunnen når mulig.

Undersøk om en foreground service er nødvendig for pålitelig lydavspilling, og om Android tillater at den startes ved en innkommende samtale.

Appen skal bruke minst mulig batteri.

## 14. Batterioptimalisering og oppstart

Appen må håndtere følgende situasjoner:

- Skjermen er låst.
- Telefonen har vært ubrukt lenge.
- Appens brukergrensesnitt er lukket.
- Telefonen er nylig startet på nytt.
- Batterisparing er aktivert.
- Android begrenser bakgrunnsprosesser.
- Produsenten bruker egne batteribegrensninger.

Ikke bruk unødvendig kontinuerlig bakgrunnsovervåking dersom Android tilbyr hendelsesbaserte løsninger.

Dersom brukeren må endre batteriinnstillinger for å forbedre påliteligheten, skal appen vise en enkel veiledning.

Appen skal ikke forsøke å omgå Androids sikkerhetsbegrensninger på en udokumentert måte.

## 15. Diagnostikk

Lag en diagnoseside hvor brukeren kan se:

- Om nødvendige tillatelser er gitt.
- Om appen har rollen som anropsfiltreringstjeneste.
- Om alarmlyd fungerer.
- Om alarmvolumet er tilstrekkelig.
- Om Ikke forstyrr begrenser alarmer.
- Om batterioptimalisering kan påvirke appen.
- Om valgt lydfil kan spilles av.

Lag en egen funksjon for å teste alarmlyd.

Det skal også være mulig å se en begrenset lokal diagnostikklogg som viser hvorfor en innkommende samtale ikke aktiverte ekstra ringelyd.

Unngå å lagre telefonnumre i klartekst i diagnostikkloggen.

Loggen skal kunne slettes av brukeren.

## 16. Personvern og sikkerhet

Appen skal være fullstendig lokal.

Krav:

- Ingen opplasting av kontakter.
- Ingen ekstern server.
- Ingen sporing.
- Ingen reklame.
- Ingen analysetjenester.
- Ingen unødvendig internettkommunikasjon.
- Ingen samtaleopptak.
- Ingen tilgang til selve samtalelyden.
- Ingen automatisk besvaring eller avvisning av anrop.

Kontaktlisten og innstillingene skal lagres sikkert på telefonen.

Appen skal bare lagre informasjon som er nødvendig for funksjonaliteten.

Midlertidige registreringer av anrop skal slettes når de ikke lenger er nødvendige.

## 17. Teknisk arkitektur

Lag en modulær arkitektur med tydelig ansvarsfordeling.

Forslag til komponenter:

- `EmergencyContactRepository` – håndterer nødkontakter.
- `EmergencySettingsRepository` – lagrer globale innstillinger.
- `QuietHoursManager` – vurderer tidsplaner.
- `RepeatCallTracker` – registrerer gjentatte anrop.
- `EmergencyCallRuleEngine` – avgjør om ekstra ringelyd er tillatt.
- `IncomingCallMonitor` – håndterer anropshendelser.
- `EmergencyRingtonePlayer` – spiller av ringelyd.
- `PermissionManager` – håndterer nødvendige tillatelser.
- `DiagnosticsManager` – utfører tester og viser systemstatus.

Bruk ViewModel og en hensiktsmessig arkitektur for Jetpack Compose.

Bruk dependency injection dersom det forenkler testing og vedlikehold, men unngå unødvendig kompleksitet.

Regelmotoren skal kunne testes uten en fysisk Android-enhet.

## 18. Referanseprosjekter

Undersøk følgende prosjekter før implementeringen starter:

**Priority Caller**

https://github.com/tribock/android-priority-caller

**SOS Ring**

https://github.com/JackRushante/SOSRing

Bruk dem til å undersøke:

- Registrering av innkommende anrop.
- Bruk av `CallScreeningService`.
- Avspilling gjennom alarmlydkanalen.
- Bakgrunnstjenester.
- Android-kompatibilitet.
- Avslutning av lyd når anrop stopper.

Gjenbruk bare kildekode dersom lisensen tillater det, og overhold alle lisensvilkår.

Ikke kopier GPL-lisensiert kode inn i et prosjekt med en inkompatibel lisens.

## 19. Testing

Lag en testplan som dekker alle viktige funksjoner.

### Lydmodus

Test:

1. Normal lydmodus.
2. Vibrasjonsmodus.
3. Lydløsmodus.
4. Ikke forstyrr.
5. Ikke forstyrr med alarmer tillatt.
6. Ikke forstyrr med alarmer blokkert.
7. Låst skjerm.
8. Skjerm avslått.

### Gjentatte anrop

Test:

1. Første anrop gir ikke ekstra lyd når to anrop kreves.
2. Andre anrop innenfor tidsintervallet gir lyd.
3. Andre anrop etter tidsintervallet gir ikke ekstra lyd.
4. Anrop fra to forskjellige numre telles separat.
5. Flere hendelser fra samme anrop telles bare én gang.
6. Telleren nullstilles korrekt etter et prioritert anrop.
7. Endring av systemtid ødelegger ikke tidsberegningen.

### Tidsstyring

Test:

1. Aktiv stilleperiode hindrer ekstra lyd.
2. Utenfor stilleperioden fungerer ringelyd normalt.
3. Stilleperioder som går over midnatt fungerer.
4. Ulike ukedager fungerer.
5. Flere stilleperioder kan overlappe.
6. Individuelle kontaktregler fungerer.
7. Overgang mellom sommer- og vintertid håndteres.
8. Anrop under stilleperioden teller ikke mot gjentatte anrop.

### System

Test:

1. Appen fungerer etter omstart.
2. Appen fungerer når brukergrensesnittet er lukket.
3. Appen fungerer med låst skjerm.
4. Appen håndterer manglende tillatelser.
5. Appen håndterer ukjent eller skjult nummer.
6. Alarmlyden stopper etter besvart anrop.
7. Alarmlyden stopper etter avvist anrop.
8. Alarmlyden stopper når innringeren legger på.
9. Appen bruker minimalt med batteri i hvilemodus.
10. Vanlige anrop påvirkes ikke av appen.

Test på en fysisk Android-telefon, spesielt en OnePlus-enhet med fysisk lydløsbryter.

## 20. Begrensninger og pålitelighet

Denne appen skal kunne brukes til viktige anrop, og derfor er pålitelighet viktigere enn unødvendige funksjoner.

Ikke påstå at nødkontakter garantert vil kunne overstyre alle former for lydløsmodus.

Android-versjoner og telefonprodusenter kan ha begrensninger som hindrer dette.

Skill mellom:

- Funksjonalitet som er bekreftet gjennom testing.
- Funksjonalitet som Android-dokumentasjonen støtter.
- Funksjonalitet som ikke kan garanteres.
- Produsentavhengige begrensninger.

Hvis en funksjon ikke er teknisk mulig, skal den ikke implementeres som en falsk eller upålitelig løsning.

Dokumenter begrensningene og foreslå eventuelle offisielt støttede alternativer.

## 21. Utviklingsrekkefølge

### Fase 1 – Teknisk undersøkelse

Start med å undersøke den tekniske gjennomførbarheten.

Finn ut:

- Hvordan Android registrerer innkommende samtaler.
- Om appen kan identifisere innringeren.
- Hvordan alarmlyd startes i bakgrunnen.
- Hvordan ringelyden stoppes.
- Hvordan gjentatte anrop kan registreres.
- Hvordan tidsstyring kan implementeres.
- Hvilke begrensninger Android 14, 15, 16 og 17 har.
- Hvilke tillatelser som er nødvendige.

Skriv en kort teknisk rapport med anbefalt løsning.

### Fase 2 – Minimal prototype

Lag en enkel prototype som:

1. Lar brukeren registrere ett telefonnummer.
2. Oppdager innkommende anrop fra dette nummeret.
3. Spiller av alarmlyd.
4. Stopper lyden når anropet avsluttes.
5. Fungerer uten root og uten å erstatte standard telefonapp.

Test prototypen fysisk.

### Fase 3 – Ringeregler

Implementer:

- Umiddelbar ringelyd.
- Krav om to anrop.
- Valgbart tidsintervall.
- Lokal registrering og nullstilling av anrop.
- Sentral regelmotor.

### Fase 4 – Tidsstyring

Implementer:

- Stilleperioder.
- Ukedager.
- Perioder over midnatt.
- Flere tidsplaner.
- Individuelle kontaktregler.
- Overstyring av globale regler.

### Fase 5 – Brukergrensesnitt

Bygg et komplett, moderne norsk brukergrensesnitt med Jetpack Compose.

Implementer kontaktliste, hovedinnstillinger, lydvalg, tidsstyring og diagnostikk.

### Fase 6 – Ferdigstilling

Gjennomfør tester, feilretting og optimalisering.

Lag:

- Installerbar APK.
- Kildekode.
- README.
- Byggeinstruksjoner.
- Oversikt over nødvendige tillatelser.
- Testplan.
- Dokumentasjon av kjente begrensninger.

## 22. Sluttmål

Den ferdige appen skal gi Android-brukere en funksjon som ligner iPhones Emergency Bypass, men med flere tilpasningsmuligheter.

Brukeren skal selv kunne bestemme:

- Hvem som får ringe gjennom lydløsmodus.
- Om kontakten får ringe gjennom på første anrop.
- Om kontakten må ringe to ganger.
- Hvor lang tid det kan gå mellom anropene.
- Når på døgnet kontakten får aktivere ekstra ringelyd.
- Om enkelte kontakter skal ha egne regler.
- Hvilken ringetone som skal brukes.
- Om vibrasjon også skal brukes.

Appen skal fungere uten root, uten ekstern server, uten abonnement og uten å erstatte eksisterende telefonapp.

**Viktig instruksjon til Codex:**

Start med å undersøke den tekniske gjennomførbarheten og bygg deretter en minimal fungerende prototype. Det er spesielt viktig å bevise at innkommende anrop kan registreres og at alarmlyd kan spilles av på en fysisk Android-telefon som står på lydløs.

Ikke bruk tid på å utvikle hele brukergrensesnittet før hovedfunksjonen fungerer pålitelig.

Prioriter korrekt Android-integrasjon, sikkerhet, lavt batteriforbruk og stabilitet fremfor unødvendig kompleksitet.

Dersom Androids begrensninger gjør at en ønsket funksjon ikke kan leveres pålitelig, dokumenter dette tydelig og foreslå den beste praktiske løsningen før videre implementering.