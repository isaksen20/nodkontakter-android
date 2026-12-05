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
