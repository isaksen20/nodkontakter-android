# Regler, lagring og regresjonsvern i 0.4

## Det som ikke endres

Sju kildefiler er låst til eksakt innhold fra kildearkivet for 0.3: de tre filene i `audio/`, `RingingGate.kt`, `IncomingCallRule.kt`, `SystemStatus.kt` og AndroidManifest.xml. Kontrollsummer er lagret i CORE-0.3-SHA256.properties. Gradles `verifyStableCore` feiler ved avvik og kjøres før bygging. APK-oppgavene avhenger også av enhetstestene og Lint.

Uten nye regler brukes den opprinnelige `IncomingCallRule` og den samme leseveien for innstillinger. Ingen ekstra diskbasert anropstelling innføres på denne standardveien. Nye funksjoner avgjør bare om eksisterende lydtjeneste skal startes. Tjenestens foreground-start, alarmkanal, ringetone, vibrering, telefonstatuslytter, batteriunntak og stoppmekanismer er beholdt.

Anropsscreening svarer fortsatt straks med tillatelse og alle blokkerings-/dempingsflagg avslått før asynkront lagringsarbeid. Det opprettes ikke en ny telefonapp, boot-tjeneste, bakgrunnsovervåking eller alarmjobb.

## Prioritet

1. Global aktivering og lesbare innstillinger.
2. Tilgjengelig og normalisert nummer som finnes blant nødkontaktene.
3. Kontakt aktivert.
4. Individuell ringemodus og intervall, med separat arv fra globale valg.
5. Stilleperioder. Kontaktens «Tillatt hele døgnet» eller manuell overstyring kan ignorere disse.
6. Umiddelbar ringelyd eller to unike anrop innen valgt intervall.
7. Ordinær ringelyd brukes i normal lydmodus for å unngå dobbel lyd.
8. Eksisterende tekniske kontroller av rolle, telefonstatus/SIM og foreground-start.

En første oppringing eller stilleperiode endrer ikke telefonappens håndtering av samtalen. Androids egen gjentaksregel kan gi vanlig ringelyd uavhengig av appen.

## Gjentatte anrop

`SystemClock.elapsedRealtime()` måler intervallet mellom mottatte screeninghendelser. Systemets dato/klokke brukes ikke til intervallet. Standard er ti minutter, med valg tre/fem/ti/femten. Endepunktet er inklusivt: nøyaktig ti minutter er innenfor et ti-minuttersvindu. Når vinduet er passert starter neste anrop en ny periode. Et kvalifiserende anrop nullstiller paret.

Hvert normalisert E.164-nummer har sin egen teller. To numre fra samme person kombineres ikke. En hash av nummer og Androids `creationTimeMillis` identifiserer screeninghendelsen uten å lagre dette i loggen. Duplikater filtreres før de kan stoppe en allerede aktiv lydtjeneste, og i den vedvarende regelmotoren. Hvis Android ikke gir gyldig anropsidentitet, kvalifiserer ikke hendelsen til en to-anropsregel. Umiddelbar ringemodus påvirkes ikke av manglende identitet.

Tilstanden lagres atomisk i DataStore sammen med et boot-nummer og en deterministisk signatur av regeloppsettet. Prosessgjenskaping i samme oppstart kan beholde et gyldig par. Omstart, endrede regler, av/på eller endring av kontakter nullstiller tellere. Hvis boot-identifikator ikke kan leses brukes bare prosessminne, slik at gamle par ikke overlever en ukjent omstart.

Utløpte poster ignoreres og fjernes ved neste vurdering eller åpning/oppdatering av appen. Ingen jobb vekker telefonen bare for sletting; utløpte byte kan derfor ligge i privat lagring til neste tilgang. Listen over observerte hendelser er begrenset til 128 og har maksimalt 15 minutters gyldighet. Telefonnumrene i tellerens nøkler ligger i appens private lagring, ikke i diagnostikkloggen. Ingen tilgang til systemets anropslogg brukes.

Hvis bakgrunnsstart avvises etter at andreanropet er kvalifisert, vises feilen i loggen. Ekstra lyd kan ikke garanteres av regelmotoren. Ingen automatisk besvaring, ny oppringing eller endring av lydmodus brukes for å kompensere.

Kilder: [SystemClock](https://developer.android.com/reference/android/os/SystemClock), [CallScreeningService](https://developer.android.com/reference/android/telecom/CallScreeningService).

## Stilleperioder

Planene vurderes ved anropsstart i telefonens lokale tidssone. Start er inklusiv, slutt eksklusiv. Dersom slutt er før start fortsetter perioden neste dag. Dagen er dagen perioden begynner: mandag 22:00–06:00 gjelder også tirsdag morgen. Like klokkeslett betyr 24 timer. Overlappende perioder tillates; én aktiv periode er nok til å hindre ekstra lyd.

Ved vårens klokkehopp flyttes en ikke-eksisterende grense til selve overgangen til gyldig tid. Ved høstens gjentatte time brukes første forekomst for start og siste for slutt, slik at stilleperioden varer sammenhengende over tilbakeflyttingen. Dette er et bevisst, konservativt valg. Tidssone og kalender evalueres ved hvert anrop uten å flytte systemklokken.

Anrop i stilleperioder registreres ikke som førsteanrop og rydder tidligere førsteanrop for det nummeret. To anrop på hver sin side av en stilleperiode kobles heller ikke sammen selv om ingen ringte i selve stilleperioden. En kontakt kan velge en egen delmengde av periodene, også når global tidsstyring er av. Manuell overstyring gjelder alle planer og blir stående til brukeren slår den av igjen.

Kilde: [ZonedDateTime og overgangstilfeller](https://docs.oracle.com/javase/8/docs/api/java/time/ZonedDateTime.html).

## Migrering og feil

Kontaktformatet fra 0.2/0.3 og enkeltnummeret fra 0.1 beholdes. Nye regeldata ligger under en separat nøkkel. Manglende nye data betyr første anrop, ti minutters gjentaksvindu hvis det velges, ingen stilleperioder og alle eksisterende kontakter aktive.

Skadde nye regeldata slår av prioritert ringelyd i den eksponerte tilstanden, i stedet for å late som stilleperioder ikke finnes. Appen viser en forklaring og tilbyr eksplisitt tilbakestilling. Sletting av en kontakt løser ikke automatisk opp en slik feil. Endring av kontaktens nummer og tilhørende regler skjer i én DataStore-transaksjon. Duplikatnummer avvises ved redigering.

## Bevisste avgrensninger

Det er ikke lagt til egen ringetone per kontakt, valgbar vibrering eller egen avspillingsstyrke. Disse punktene fra opprinnelig beskrivelse ville krevd endringer i lydkjernen som brukeren ba om å bevare. Telefonens valgte ringetone, fast vibrering og eksisterende alarmvolum brukes fortsatt.

Ikke forstyrr, flere aktive SIM, samtale venter, VoIP, før første opplåsing og produsentspesifikke begrensninger har samme status som før. Ingen fysisk telefon var koblet til under denne utviklingen; kodevernet og testene kan ikke erstatte praktisk regresjonstest på brukerens enhet.

## Tillegg i 0.8 – kontaktens eget daglige tidsrom

`ContactRules.dailyQuiet` er et valgfritt fra–til-vindu for én kontakt. Det opprettes ingen delt periode i Innstillinger; andre kontakter kan ikke arve vinduet. `periodsFor` kombinerer eksisterende delte perioder med kontaktens eget vindu, og den uendrede regelmotoren/tidsmotoren vurderer dem med samme regler for midnatt, sommertid og gjentatte anrop. Det valgte tidsrommet gjelder hver dag. Ved samme fra/til gjelder det hele døgnet.

Den manuelle `ignoreQuiet`-overstyringen fortsetter å overstyre alle stilleperioder, også det egne vinduet. Redigeringen viser en advarsel når denne er på. Valget som tidligere het «Tillatt hele døgnet» heter nå «Ingen andre stilleperioder» fordi det bare gjelder de delte periodene; kontaktens eget vindu er et separat valg.

Det eksisterende v1-formatet er byte-identisk når ingen kontakt har et eget vindu. Når et vindu lagres, brukes v2 i den samme lokale regelnøkkelen, med klokkeslett på minuttnivå per kontakt. Begge formatene leses. En fixture produsert med faktisk kompilerte klasser fra publisert 0.7 kontrollerer at eksisterende globale valg, kontaktvalg og perioder beholdes, og gir nøyaktig samme v1-byte ved lagring uten endring. V2 bevarer også null-vindu for andre kontakter. Tilbakeinstallasjon av eldre appversjoner med v2-data er ikke støttet; vanlig oppgradering er støttet.

Ingen endring i anropsscreening, lyd-/vibreringsspillere, stoppmekanismer eller selve tidsvurderingen. Kontaktens regler følger med ved eksisterende atomiske nummerendring, og slettes sammen med kontakten. Anropet blokkeres ikke; telefonappens normale lyd følger fortsatt systemets innstillinger.
