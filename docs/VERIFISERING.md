# Verifisering – 0.5, 5. desember 2026

## Resultat før publisering

**66 enhetstester bestått, 0 feil. APK-bygg, kjerneregresjonskontroll og Android Lint bestått.** Dette omfatter de 54 tidligere testene og 12 nye tester for GitHub-utgivelser, metadata og oppdateringsavgjørelser.

Testene sjekker nyere/samme/eldre versjonskode, 0.10 mot 0.9, draft/prerelease, feil prosjekt/HTTP-adresse, manglende eller dupliserte APK-er, feil tag, størrelse og SHA-256-felt, ugyldig JSON/skjema/versjonskode og høyere minSdk. Testene bruker lokale eksempler og trenger ikke nettverk.

## Bevaring av anropsfunksjonen

Lydavspiller, vibrering, RingingService, ringestatusport, opprinnelig nummerregel og SystemStatus er byte-identiske med kontrollsummene fra 0.3. Anropsfiltrering, regelmotor og lagringskode er ikke endret i 0.5. Manifestet har kun fått INTERNET. Kjernetesten normaliserer akkurat denne ene linjen før sammenligning; øvrige manifestendringer avvises fortsatt.

Oppdateringskoden brukes fra ViewModel for det åpne grensesnittet. Den kalles ikke av screening eller lydtjeneste og endrer ingen kontakt-/regeldata. Ingen nye produksjonsbiblioteker er lagt til. JSON-java er kun en JVM-testavhengighet.

## Signering

Standard debug-keystore på maskinen var endret siden APK-ene i november. Den opprinnelige nøkkelen ble funnet i en eksisterende lokal kopi, sertifikatet ble kontrollert mot tidligere APK, og nøkkelen ble sikret lokalt med filrettigheter for brukeren. Ingen nøkkel er tatt inn i Git eller overført til GitHub.

`prepare-release.py` verifiserer APK-signaturen og krever sertifikatet i release/signing-certificate.sha256 før opplasting. Den faktiske APK-versjonen kontrolleres også mot byggkonfigurasjonen. Den nye APK-en er verifisert med samme sertifikat som 0.1–0.4.

## Utgivelsesfiler

- APK: `nodkontakter-0.5.apk`, 27250001 byte.
- Versjonskode: 5; visningsversjon: 0.5; minSdk: 29.
- SHA-256: `ddae920c427f8df18bc6341eeb6e83e9707eb6fffc8d35489efb17bda53a70f7`.
- `update.json` og `SHA256SUMS` genereres sammen med APK-en.
- Bare kildekode, dokumentasjon, arbeidsflyt og offentlig sertifikatfingeravtrykk tas inn i Git. APK-er leveres som release-assets. Nøkler, lokal SDK-sti, cacher og tidligere kildearkiver ignoreres.

## Praktiske grenser

Ingen fysisk telefon er tilkoblet under utviklingen. Oppdateringskontrollens Android-UI, DownloadManager og faktisk installasjon må prøves på telefonen. Parser- og signaturkontroller erstatter ikke fysisk oppdatering og regresjonstest med ekte anrop.

Appen verifiserer metadataformat, APK-navn/størrelse og prosjektets HTTPS-adresser før nedlasting. APK-filen leses ikke tilbake fra DownloadManager for egen SHA-256-kontroll. Androids installasjon krever samme signering ved oppdatering, og publiseringsskriptet kontrollerer at riktig nøkkel brukes. Dette er fortsatt prosjektets eksisterende utviklingssignering.

GitHub Actions er satt opp for samme bygg og tester uten signeringsnøkler. API, offentlige nedlastingslenker og workflow-status kontrolleres også etter at prosjekt og release er publisert.

## Kontroll av offentlig utgivelse

Prosjektet er offentlig på `https://github.com/isaksen20/nodkontakter-android`; GitHub identifiserer lisensen som Apache-2.0. Release v0.5 er publisert som ordinær Latest-utgave med nodkontakter-0.5.apk, update.json og SHA256SUMS.

Den offentlige latest-API-en og metadatafilen ble hentet uten innlogging. APK-en ble lastet ned fra den offentlige release-lenken: størrelse, SHA-256 og samtlige byte er identiske med lokalt kontrollert APK. Signaturen til den nedlastede filen ble også verifisert mot tidligere sertifikat.

Appens faktiske, kompilerte GitHubReleaseParser ble kjørt på JVM mot de faktiske offentlige API-/metadatafilene. Den aksepterte utgivelsen og vurderte kode 5 som nyere enn kode 4, samtidig som kode 5 ikke tilbyr oppdatering til seg selv. Androids DownloadManager og installasjon på fysisk telefon er fortsatt ikke testet her.

GitHub Actions-kjøring `47558181645` fullførte med **success**: [Android checks](https://github.com/isaksen20/nodkontakter-android/actions/runs/47558181645). Bygg, kjerneregresjon, enhetstester og Lint besto også på GitHubs separate Ubuntu-miljø, uten tilgang til den private signeringsnøkkelen. Denne dokumentasjonsoppdateringen endrer ingen appkode.
