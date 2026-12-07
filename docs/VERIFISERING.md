# Verifisering – versjon 0.6

## Resultat før publisering

**92 enhetstester bestått, 0 feil. APK-bygg, kjernetest og Android Lint bestått.** Dette er de tidligere 66 testene, 15 tester for lydvalg/kodek/arv og 11 tester for spillerlivssyklus og reserve.

De nye testene dekker:

- Uten nye lydinnstillinger brukes telefonens ringetone, 100 % av gjeldende alarmvolum og vibrering på.
- Kontaktarv, eksplisitt valg av telefonens tone, fjerning av standard/overstyring og flytting ved endret nummer.
- Lagrede valg etter prosessgjenskaping, norske tegn, skadde lyddata og ugyldige filnavn.
- Av/på for vibrering, 0/50/100 % spillerforsterkning, gyldige volumgrenser og eksplisitt full stillhet.
- Venting på klargjøring, maksimalt én reserve til telefonens ringetone, beholdt lydstyrke ved reserve, tidsavbrudd, stopp under klargjøring og reserve, gamle callbacks etter stopp og overgang til ny avspillingssesjon.

## Vern av eksisterende funksjon

EmergencyRingtonePlayer og EmergencyVibrationPlayer er uendret fra 0.3. Standardprofilen velger fortsatt originalspilleren. RingingGate, IncomingCallRule, SystemStatus og manifestet (med det tidligere tillatte INTERNET-unntaket) har fremdeles de opprinnelige kontrollsummene.

RingingService er uttrykkelig utvidet for lydvalgene brukeren ba om. Foreground-start/tidsgrenser, registerMonitor, onState, showNotification og finish ble sammenlignet mot v0.5 og er uendret bortsett fra innlesing av et privat kontaktfelt i Intent. play velger profil, og cleanup stopper i tillegg den valgfrie spilleren. Anropsfiltrering har bare fått dette ekstra kontaktfeltet; prioritering og startbetingelser er beholdt.

Den gjennomgåtte lydutvidelsen er låst i CORE-AUDIO-0.6-SHA256.properties. Byggekontrollen nekter å overstyre andre filer i den gamle baselinen enn RingingService. Negativ kontroll med en midlertidig ekstra kommentar i tjenesten ble avvist; originalfilen ble gjenopprettet, og kontrollen besto igjen.

Ingen nye Android-tillatelser eller biblioteker er lagt til. Det er ingen endring av global ringemodus, systemringetone, alarmvolum eller Ikke forstyrr. Lydfiler kopieres til privat lagring og lastes ikke opp.

## Artefakt og signering

- APK: nodkontakter-0.6.apk, 27176373 byte.
- Versjonskode 6, versjonsnavn 0.6, minSdk 29.
- SHA-256: `157897bc35efe53d9b9d6a4b6c92e2cc23dcf8a2d0e4f967d65999d2e0f75ccb`.
- Signaturen er verifisert med samme sertifikat som tidligere utgivelser. Publiseringsskriptet kontrollerer dette før opplasting.
- update.json bruker samme format som oppdateringssjekken i 0.5, slik at eksisterende brukere kan finne 0.6 i appen.

## Gjenstående fysisk test

Ingen telefon er koblet til utviklingsmiljøet. Androids ringetone-/dokumentvelgere, import, faktisk avspilling og vibrering, relativ lydstyrke og ekte anrop må prøves på telefonen. Første test etter oppdatering skal ha ingen egen standard, 100 % volum og vibrering på, slik at dagens oppførsel kontrolleres før nye valg aktiveres. Deretter testes standardtone, kontakttone, arv, vibrering av, lavere volum og alle stoppmåter. Se TESTPLAN.md og LYD-0.6.md.

Dette er fortsatt prosjektets eksisterende utviklingssignering. Ikke forstyrr, flere aktive SIM og samtale venter har ikke fått utvidet støtte. Den praktiske betydningen av alarmvolum/andre lydregler er den samme som før.

## Etter publisering

Release v0.6 er publisert som ordinær Latest-utgivelse på GitHub med APK, update.json og SHA256SUMS. Den offentlige APK-en ble lastet ned uten innlogging, og er byte-identisk med det lokale verifiserte bygget. Størrelse, SHA-256 og signeringssertifikat er kontrollert.

Appens faktiske kompilerte oppdateringsparser ble kjørt mot de offentlige release- og metadatafilene. Den gjenkjenner kode 6 som nyere enn kode 5 og tilbyr ikke kode 6 til seg selv.

[GitHub Actions 47561789916](https://github.com/isaksen20/nodkontakter-android/actions/runs/47561789916) fullførte med **success**: kjerneregresjon, enhetstester, APK-bygg og Lint besto også på GitHubs separate Ubuntu-miljø. Denne rapportoppdateringen endrer ingen appkode. Fysisk test av velgere og faktisk lyd/vibrering gjenstår som beskrevet ovenfor.

## Versjon 0.7 – 5. desember 2026

Bakgrunnssjekk med WorkManager, oppdateringsvarsler, navigasjon til nedlastingskortet og kontrollert overlevering til Androids pakkeinstallasjon er lagt til. Ingen filer i audio/, telecom/ eller domain/ er endret fra 0.6. Eksisterende kontakt-/lydlagring og regler er uendret. Manifestet er gjennomgått som et avgrenset tillegg for oppdateringsfunksjonen og har en separat full SHA-256-baseline; de tidligere kjernereglene og lydhashene er beholdt.

Lokal `scripts/verify.sh` består: 109 enhetstester (92 eksisterende + 17 nye), null feil i Android Lint, beskyttet kjerne godkjent og debug-APK bygget. De nye testene dekker kompatibilitet og deduplisering av varsler, nedlastings-ID/token, lagring etter prosessrestart, installasjon én gang i forgrunnen, kansellering ved bakgrunn, eksakt størrelse, endret/trunkert APK, avbrutt kontroll og pakke-/versjons-/signeringsidentitet.

Sammenslått manifest er kontrollert: WorkManager tilføyer nettstatus, omstartsrettighet og AndroidX sin interne signaturtillatelse. Ingen ny mikrofon-, anropslogg-, lagrings- eller eksakt-alarmtillatelse. FileProvider er ikke eksportert og deler kun den begrensede private APK-mappen. Mottakeren starter arbeid, aldri en aktivitet.

Ingen fysisk telefon eller emulator er tilkoblet her. Androids varselvisning, rulling til kortet, pakkeinstallasjon, kildetillatelse, bakgrunnskjøring og reelle anrop er derfor ikke fysisk verifisert. Testplanen beskriver disse sjekkene. Bygg/test av koden erstatter ikke test av Androids dialoger og telefonprodusentens bakgrunnsregler.

Offentlig v0.7 er publisert fra commit `5a81ad9`. Release-API, `update.json`, `SHA256SUMS` og APK er hentet tilbake uten innlogging og sammenlignet med de lokale utgivelsesfilene. APK-en er 28 650 034 byte, SHA-256 `3f7b29aa9fbf64155ea64f36f56f272d4d2f32117f107d6e59f681081ed0a5ed`, og har det samme opprinnelige signeringssertifikatet. Den faktisk kompilerte produksjonsparseren godtar de offentlige metadataene: 0.6 tilbys oppdatering, 0.7 tilbys ikke samme versjon på nytt. Den faktiske produksjonskontrollen av størrelse/SHA-256 godtar hele APK-en hentet fra GitHub. Dette tester publiseringskontrakten og filkontrollen, ikke Androids faktiske installasjonsdialog.

GitHub Actions for utgivelsescommitten består også: [Android checks 47564939073](https://github.com/isaksen20/nodkontakter-android/actions/runs/47564939073), inkludert beskyttet kjerne, enhetstester, APK-bygg og Lint på en ren runner.

## Versjon 0.8 – kontaktens eget tidsrom

`ContactRules` har fått et valgfritt daglig fra–til-vindu. Kontaktredigeringen har egen bryter og Androids 24-timers klokkevelger. Det eksisterende oppslaget av stilleperioder legger bare til kontaktens eget vindu; den eksisterende regelmotoren, tidsmotoren, anropsscreening, lyd-/vibreringskode og manifest er uendret fra 0.7. Standard er ingen nytt tidsrom. Eksisterende manuell overstyring gjelder fortsatt og forklares i redigeringen.

Lokal `scripts/verify.sh` består med 121 tester, ingen Lint-feil og godkjente kontrollsummer. Tolv nye tester dekker separate kontaktvinduer, dag/natt, start/slutt, alle ukedager, like klokkeslett, kombinasjon med delte perioder, manuell overstyring, to-anropsregelen etter stilleperioden, fjerning av eget tidsrom, vedvarende lagring og gamle regeldata. Fixture `rules-0.7-v1.txt` er laget med de faktisk kompilerte produksjonsklassene fra publisert 0.7 før det nye bygget og viser at gamle data leses og gjenlagres med samme bytes når egne vinduer ikke brukes. V2-data leses tilbake med øvrige kontaktvalg intakte.

Ingen fysisk telefon er koblet til. Klokkevelger, redigering/lagring i Android og ekte anrop med låst skjerm er ikke fysisk verifisert her; se TESTPLAN.md. Ingen nye tillatelser eller avhengigheter er innført.

Offentlig v0.8 er publisert fra commit `30a314a`. Latest-API, metadata, kontrollsumfil og APK er hentet uten innlogging og stemmer byte for byte med lokale utgivelsesfiler. APK: 28 272 820 byte, SHA-256 `f2559af0f920bec0480b2e4cff2f934ef23815eb54a2ccd033269f8e02c84fdf`, med samme opprinnelige signeringssertifikat. Den faktisk kompilerte produksjonsparseren godtar utgivelsen, tilbyr oppdatering fra 0.7 og tilbyr ikke 0.8 på nytt. Produksjonskontrollen av størrelse og SHA-256 godtar den offentlige APK-en. Dette verifiserer utgivelsen og oppdateringsprotokollen, ikke fysisk visning av varsler eller installasjonsdialog.

GitHub Actions for utgivelsescommitten består også: [Android checks 47566156825](https://github.com/isaksen20/nodkontakter-android/actions/runs/47566156825), inkludert beskyttet kjerne, alle enhetstester, APK-bygg og Lint på en ren runner.

## Versjon 1.0 – språk og fjerning av prototype-merket

Alle tolv forespurte språk er lagt inn som Android-ressurser. Språksjekken kontrollerer komplette nøkler, formateringsargumenter, systemavhengige appnavn og synkron generering. Lokalt bygg består med 134 enhetstester, inkludert 13 nye tester av språkvalg, norske systemvarianter, språk/appnavn uavhengig av hverandre, første installasjon mot oppgradering, systemfølge og visning av gamle diagnostikk-/loggmeldinger. Android Lint har ingen feil, og APK bygges.

Beskyttet kjerne består. De fire eksakte ressurskallene for varseltekst i RingingService reverseres til de opprinnelige tekstliteralene før den eksisterende lydhashen sjekkes. Manifestets appnavn-referanse reverseres til opprinnelig etikett før den eksisterende manifesthashen sjekkes. Ingen andre avvik godtas. Anropsscreening, spillere, vibreringslogikk, telefonovervåking, stopp, regelmotor, tidsmotor og lydinnstillinger er ellers uendret fra 0.8.

Brukeren rapporterer fungerende varsling på to Samsung-telefoner, OnePlus og Google Pixel. Eksakte modeller, Android-versjoner og testet APK-versjon er ikke oppgitt. Det er grunnlaget for å fjerne prototype-betegnelsen etter brukerens ønske, uten å endre dokumenterte Android-/SIM-/DND-begrensninger. Ingen fysisk telefon er tilkoblet utviklingsmiljøet nå. Språkvelger, tekstflyt, startskjermnavn og native dialoger i 1.0 må fortsatt gjennomgås på enhetene. Oversettelsene er ikke profesjonelt språkvasket.

Offentlig v1.0 er publisert fra commit `70ef8cd`. Latest-API, update.json, SHA256SUMS og APK er hentet uten innlogging og stemmer byte for byte med lokale utgivelsesfiler. APK: 29 271 705 byte, SHA-256 `597a96fddb7ca4e1262b78ba300b3da9f7e72f1d80c07654f8914b679836e951`. Opprinnelig signeringssertifikat er bekreftet. Den faktisk kompilerte oppdateringsparseren godtar metadataene, tilbyr oppdatering fra kode 8 og tilbyr ikke kode 10 på nytt. Produksjonskontrollen godtar APK-ens størrelse og SHA-256. AAPT bekrefter versjonskode 10, navn 1.0 og ressursbaserte appetiketter: Nødkontakter for nb/nn/no, Emergency contacts for øvrige språk. Dette bekrefter pakkeinnholdet, ikke startskjermvisningen på en fysisk enhet.

GitHub Actions for utgivelsescommitten består: [Android checks 47570169251](https://github.com/isaksen20/nodkontakter-android/actions/runs/47570169251), forsøk 2. Første forsøk stoppet under nedlasting av Maven-avhengigheter med HTTP 429, før kodekontrollene kunne kjøres. Uendret kode ble kjørt på nytt; oversettelsessjekk, beskyttet kjerne, alle enhetstester, APK-bygg og Lint består på GitHubs runner.

## Versjon 1.1 – varslingsutløste alarmer

Nye komponenter for regelmatching, privat lagring, varseltilgang, separat alarmlyd og låseskjermvisning er lagt til. Manifestet har en avgrenset ny baseline i CORE-NOTIFICATION-ALARMS-1.1-SHA256.properties. Eksisterende beskyttede lyd-/anropsfiler og lagringsformat for nødkontakter, regler og lydvalg er uendret. Appen krever fortsatt ingen ny mikrofon-, anropslogg-, generell appoversikt- eller eksakt-alarmtillatelse.

160 enhetstester består lokalt, inkludert 26 nye tester av eksakt app/kode, store/små bokstaver, regex-tegn som ren tekst, kodegrenser per felt, Unicode, egne/grupperte/andre profilers varsler, aktivering, flere samtidige alarmer, egendefinert tekst, duplikater, ny postingstid, gamle stoppknapper, test-til-ekte-alarm, prosessrestart, skadde data og datagrenser. Språksjekken omfatter også nye alarmressurser på alle tolv språk. APK-bygg, Android Lint og kontrollsummer for den eksisterende kjernen består.

Ingen fysisk telefon er koblet til. Androids NotificationListener-binding, systemtillatelser, Home Assistant-levering, låseskjerm/fullskjerm og faktisk lyd/tidsgrense på enheter er derfor ikke fysisk verifisert her. Disse må testes med en ekte Home Assistant-notifikasjon og låst skjerm; femsekunderstesten er ikke ende-til-ende-bevis. Tidligere brukerrapporter om fungerende telefonanrop på Samsung/OnePlus/Pixel gjelder ikke som fysisk test av denne nye varslingskjeden.

### Sluttgjennomgang: 1.1.1

En egen tidsgrensebeslutning håndterer at lageret kan ha mottatt en ekte alarm akkurat idet femsekunderstesten utløper, før neste service-start er behandlet. I dette tilfellet startes overgangen til ekte alarm fremfor å stoppe. Foreldede tidsgrenser for andre alarmøkter ignoreres. Fem nye tester dekker dette kappløpet, vanlig testutløp, ordinært alarmutløp, foreldet alarmøkt og tidsgrense etter brukerens stopp. Totalt 165 tester. Live alarmer/stopp beholdes også i minnet ved både returnert feil og unntak fra lagring. Ingen endring i eksisterende anropskode eller manifest fra den nye 1.1-baselinen.

Offentlig v1.1.1 er publisert fra commit `a49c74d`. Latest-API, update.json, SHA256SUMS og APK er hentet uten innlogging og stemmer byte for byte med lokale utgivelsesfiler. APK: 29 021 823 byte, SHA-256 `bbb079c396d9d10ebb07bf0bb4d9f0cc15b96580f6fd1f963e6b2ccc2a77529a`. Opprinnelig signeringssertifikat er bekreftet. Den faktisk kompilerte parseren godtar utgivelsen, tilbyr oppdatering fra kode 10 og tilbyr ikke kode 12 på nytt. Produksjonskontrollen godtar APK-ens størrelse/SHA-256. AAPT bekrefter versjonskode 12/navn 1.1.1, listenerens systembinding, den egne alarmtjenesten/-skjermen og fullskjermtillatelsen, uten QUERY_ALL_PACKAGES. Dette tester pakkeinnhold og oppdateringsprotokoll, ikke fysisk levering eller avspilling.

GitHub Actions for sluttrevisjonen består: [Android checks 47770469110](https://github.com/isaksen20/nodkontakter-android/actions/runs/47770469110), inkludert 165 tester, språkressurser, beskyttet kjerne, APK-bygg og Android Lint på GitHubs runner.

## Versjon 1.2 – alarmlyd og appvolum

En separat lydprofil og privat filimport for varslingsalarmer er lagt til, med lydvelger/dokumentvelger, volumskyver og test uten behov for en ferdig varslingsregel. Oppdateringens standard er telefonalarm og 100 %, med uendrede regler og anropsinnstillinger. Manifestet, anrops-/lydkjernen og den generiske avspillingskontrolleren er uendret. Ny varslingslydspiller bruker den eksisterende testede kontrolleren med egen alarmtonefabrikk og valgt gain.

175 tester består lokalt, inkludert ti nye tester for standard ved oppgradering, vedvarende lydnavn/volum, gain og volumgrenser, trygge private filnavn, skadde/ukjente/fractionelle lydpreferanser, kopieringsgrense, tom/for stor fil og avbrutt import. Eksisterende livssyklustester kontrollerer reserve med nøyaktig valgt gain og avviser foreldede/avbrutte avspillingshendelser. Språksjekk for alle tolv språk, kontrollsummer, APK-bygg og Android Lint består.

Ingen fysisk telefon er tilkoblet. Androids alarmtonevelger, ulike lydformater/providere, faktisk volum og ende-til-ende Home Assistant-kjede er derfor ikke fysisk testet her. Testplanen beskriver nødvendige kontroller.

Offentlig v1.2 er publisert fra commit `46f0b0a`. Latest-API, update.json, SHA256SUMS og APK er hentet uten innlogging og er byte-identiske med de lokale utgivelsesfilene. APK: 29 281 981 byte, SHA-256 `41809fe2bc5521176c4bffd204e27ac04451673e1c26de13b5ecc75e7a834cb9`. Opprinnelig signeringssertifikat er bekreftet. Den faktisk kompilerte produksjonsparseren godtar utgivelsen, tilbyr oppdatering fra kode 12 og tilbyr ikke kode 13 på nytt. Produksjonskontrollen godtar den publiserte APK-ens størrelse og SHA-256. Dette bekrefter utgivelsen og oppdateringskontrakten, ikke fysisk lydvalg/volum på telefonen.

GitHub Actions for utgivelsescommitten består også: [Android checks 47777732033](https://github.com/isaksen20/nodkontakter-android/actions/runs/47777732033), inkludert alle 175 tester, komplette språkressurser, beskyttet kjerne, APK-bygg og Android Lint på GitHubs runner.
