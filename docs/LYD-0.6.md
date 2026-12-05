# Lydvalg i 0.6

## Standard og arv

Ingen egen standardringetone betyr telefonens valgte ringetone. Det lagres ingen kopi eller fast URI for dette valget, så endring av telefonens ringetone følges automatisk ved neste avspilling. Manglende lydinnstillinger fra eldre versjoner gir dette valget, 100 % spillervolum og vibrering på.

En kontakt uten overstyring følger appens standard. Kontakten kan også velge egen tone eller velge telefonens ringetone eksplisitt, uavhengig av en egen global standard. Fjerning av en individuell overstyring gjenoppretter arv. Nummerendring flytter overstyringen; kontaktsletting fjerner den.

## Valg og lagring

Androids ringetonevelger brukes for toner fra telefonen, og Storage Access Framework brukes for lydfiler. Det blir ikke bedt om generell tilgang til lyd- eller lagringsbiblioteket. Ingen valg endrer telefonens systemringetone.

Ved valg kopieres lyden til en UUID-navngitt fil i appens private files/ringtones. Kopien avgrenses til 20 MB og sjekkes for lydspor og positiv varighet. Kilden kan deretter flyttes/slettes uten å ødelegge appens kopi. Utilgjengelig kilde eller ugyldig lyd gir feilmelding, og tidligere valg beholdes. Ringetonevelgere på enkelte telefoner kan returnere en kilde appen ikke får lese; da kan brukeren velge lydfil via dokumentvelgeren.

De små lydinnstillingene lagres separat og atomisk i SharedPreferences, med en testbar versjonert kodek og en StateFlow for grensesnittet. Kontaktregler og gjentakstelling i DataStore er uendret. Ubrukte private lydkopier slettes når valg endres eller kontakter fjernes. Filnavn er begrenset til UUID-format med .sound-endelse; innstillinger kan ikke angi vilkårlige filstier. Privat filinnhold, fil-URI-er og kontaktnavn skrives ikke i diagnostikkloggen eller sendes til GitHub.

## Lydstyrke og vibrering

MediaPlayer.setVolume justerer bare forsterkning for appens avspilling, 0,0–1,0. Brukerens prosentvalg deles på 100. Det skjer ingen midlertidig eller permanent endring av AudioManager-volum, ringemodus, DND eller lydruting. 100 % bruker gjeldende alarmvolum; appen kan ikke gi lyd når systemets alarmvolum eller andre lydregler sperrer det.

Vibreringsbryteren gjelder bare appens ekstra vibrering. Den vanlige telefonappens ringing/vibrering styres fortsatt av systemet. Vibreringen bruker den eksisterende spilleren og det eksisterende mønsteret. Valg av 0 % og vibrering av vises tydelig som avslått ekstra varsling.

## Avspilling og stopp

Telefonens ringetone med 100 % bruker den opprinnelige EmergencyRingtonePlayer, som ikke er endret. Ved annen tone eller lavere spillervolum brukes ConfiguredRingtonePlayer, som spiller på samme alarmkanal. RingingService er utvidet bare til å hente valgt profil og stoppe også den valgfrie spilleren.

Den testbare RingtonePlaybackController håndterer klargjøring, avspilling, feil, reserve og stopp. Klargjøring har 2,5 sekunders tidsgrense per forsøk. Egen tone kan falle tilbake til telefonens ringetone én gang; samme spillervolum beholdes, også 0 %. Feil i reservetonen gir ingen endeløs ny oppstart. Stopp ugyldiggjør gamle callbacks og kansellerer tidsvakten. Den eksisterende 90-sekunders anropsgrensen og femsekunderstesten beholdes; forberedelse og reserve inngår i disse grensene.

Foreground-start, telefontilgang/SIM-kontroller, callback/polling, ringestatusport, varsling og finish-metode er sammenlignet mot 0.5. De er uendret, bortsett fra innlesing av et privat kontaktfelt i Intent. Oppryddingen stopper i tillegg den valgfrie spilleren. De opprinnelige to spillerne og øvrige låste kildefiler har fremdeles de gamle kontrollsummene.

Den uttrykkelig autoriserte RingingService-utvidelsen, ny spiller, livssykluskontroll og lydmodell låses med nye kontrollsummer i CORE-AUDIO-0.6-SHA256.properties. Bygget tillater bare at RingingService overstyrer en fil i den gamle kjernelisten. Dette er ikke en generell deaktivering av regresjonsvernet.

Kilder: [RingtoneManager](https://developer.android.com/reference/android/media/RingtoneManager), [MediaPlayer](https://developer.android.com/reference/android/media/MediaPlayer), [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files).

## Praktisk godkjenning

Automatiske tester sjekker modell, kodek og spillerlivssyklus. Androids velgere, faktisk lydstyrke, vibrering, omstart og virkelige anrop må fremdeles prøves på telefonen. Ingen fysisk telefon var tilkoblet under utviklingen. Ikke forstyrr er fortsatt nedprioritert.
