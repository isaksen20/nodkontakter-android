# Lydregresjon og nye valg i 0.6

1. Oppdater over 0.5 uten å slette appdata. Uten endringer skal telefonens ringetone, 100 % av gjeldende alarmvolum og vibrering på være valgt. Kontroller gamle kontakter, regler og batteriunntak.
2. Test ekte anrop i lydløsmodus med appen lukket og skjermen låst. Besvar, avvis og la innringeren legge på i separate tester; både lyd og vibrering skal stoppe.
3. Endre telefonens ringetone når appen ikke har egen standard. Neste test/anrop skal følge den nye telefonringetonen.
4. Velg egen standard fra ringetonevelger og deretter dokumentvelger. Avbryt begge velgere uten endring. Prøv utilgjengelig/ugyldig fil og fil over 20 MB; tidligere valg skal beholdes.
5. Fjern egen standard og bekreft at telefonens ringetone brukes igjen. Ingen taus standard eller tilfeldig alarmlyd skal erstatte den.
6. Legg egen tone på én kontakt; en annen skal arve globalt valg. Velg telefonens ringetone eksplisitt på en kontakt mens globalt valg er en egen lyd. Test alle tre.
7. Test kontaktens lyd fra kontaktdialogen. Endre nummer og bekreft at valgt tone følger med. Fjern kontakten og kontroller at andre valg beholdes.
8. Slå vibrering av/på og test både med knappen og ekte anrop. Normal telefonvibrering skal ikke endres av appen.
9. Prøv 0, 50 og 100 % lydstyrke. Systemets alarmvolum skal være likt før/under/etter. 0 % og vibrering av skal gi ingen ekstra varsling. Systemalarm på null skal fremdeles hindre hørbar lyd.
10. Prøv etter omstart og første opplåsing. Flytt/slett den opprinnelige lydfilen; den private kopien skal fortsatt spille.
11. Simuler bortfalt privat lydfil eller dekoderfeil. Telefonens ringetone skal prøves én gang med samme valgt styrke. Stopp under forberedelse/reserve skal hindre forsinket gjenoppstart.
12. Prøv femsekundersgrensen og manuell stopp. Gjenta med valgt egen tone, dempet lyd og bare vibrering.

Ingen fysisk telefon er koblet til utviklingsmiljøet, så disse testene må bekreftes på enheten. Enhetstestene dekker kodek, arv og livssyklus, ikke faktisk hørbarhet.

---

# Oppdateringstest for 0.5

- Installer 0.5 over eksisterende APK. Kontakter, regler, batteriunntak og signering skal være beholdt. Test ekte anrop i lydløsmodus før og etter.
- Åpne Innstillinger → Appoppdateringer. Manuell sjekk skal vise at 0.5 er nyeste utgave. Ingen nedlastingsknapp for samme eller eldre versjonskode.
- Slå av automatisk sjekk. Ved neste åpning skal ingen automatisk forespørsel sendes. Slå på igjen og prøv manuell sjekk.
- Prøv uten internett og med tidsavbrudd. Oppdateringssjekken skal vise feil uten å påvirke anrop, lyd eller innstillinger.
- Ved en senere versjon: Last ned skal starte systemnedlasting. Åpne filen, godkjenn installasjon, og kontroller data og ekte anrop igjen.
- Utgiveren skal ikke laste opp en prerelease/draft som vanlig oppdatering. Feil metadata, feil APK-navn, URL fra annet prosjekt eller manglende APK skal avvises.

Fysisk Android-test av DownloadManager og installasjon krever en tilkoblet telefon og er ikke erstattet av parser-/publiseringstester.

---

# Regresjonstest ved oppdatering til 0.4

## Start med dagens funksjon

1. Installer over 0.3 uten å slette data. Kontroller eksisterende kontakter, aktivering, tillatelser, anropsfiltrering og batteriunntak.
2. Før du aktiverer nye regler: test ekte anrop i lydløsmodus, Ikke forstyrr av, app lukket og skjerm låst. Bekreft den samme ringetonen og vibreringen som før.
3. Test besvart, avvist og innringer legger på. Begge varslinger skal stoppe. «Stopp ekstra lyd nå» og femsekundersknappen prøves også.
4. Først når dette består, prøv de nye reglene nedenfor. Ved regresjon kan «Tilbakestill nye regler» gjenopprette standardoppførselen uten å slette kontakter. 0.3-APK/kildearkiv beholdes, men Android kan kreve egne nedgraderingssteg; vanlig oppdatering anbefales fremfor avinstallering.

## Nye regler på telefonen

- Velg to anrop innen tre minutter. Første uten ekstra lyd; andre med ekstra lyd. Tredje skal være første i nytt par. Test utenfor vinduet og med to ulike numre.
- Kontroller at Android ikke registrerer ett anrop som to. Duplikathendelser skal ikke stoppe aktiv lyd.
- Prøv en aktiv stilleperiode, en deaktivert periode, flere perioder og en periode over midnatt. Bekreft at et førsteanrop i stilleperioden ikke gir et prioritert neste anrop utenfor perioden.
- Sett én kontakt til første anrop og «Tillatt hele døgnet», en annen til to anrop og egne stilleperioder. Prøv global arv for ringemodus, intervall og tidsplan hver for seg.
- Sett en kontakt på pause; slå den på igjen; rediger navn/nummer; avbryt redigering; forsøk duplikatnummer; slett en periode som brukes av en kontakt.
- Slå på manuell overstyring av stilleperioder og slå den av igjen. Bekreft synlig status i oversikten.
- Prøv etter omstart og første opplåsing, og etter at Android gjenskaper appens prosess. Gamle anrop fra forrige oppstart skal ikke telle.
- Kontroller at den vanlige telefonappen alltid får anropet uendret.

Automatiske tester erstatter ikke disse testene på fysisk telefon. Fyll inn modell, Android-versjon, batterivalg, tidspunkt og bestått/feilet i egen testregistrering.

---

# Testplan – fysisk godkjenning før fase 3

Brukeren har bekreftet hørbar lyd i lydløsmodus med 0.1 og manglende lyd med Ikke forstyrr. Øvrige betingelser er ikke oppgitt. Senere logg fra 0.2 viser feil før lydtjenesten starter, med en tilsvarende tidligere feil i 0.1. Versjon 0.3 og resten av matrisen må verifiseres på nytt. Ikke forstyrr prioriteres senere. Automatiske resultater føres i VERIFISERING.md. Simulator eller grønt bygg er ikke bevis på hørbar alarmlyd på en telefon.

## Utstyr og registrering

Bruk en mottaker med én aktiv SIM, særlig OnePlus med fysisk lydløsbryter, og en annen telefon som innringer. Noter modell, Android-/OxygenOS-versjon, appversjon, SIM-oppsett, alarmvolum, DND-regler, valgt screeningrolle og batteribegrensning. Test både et lagret og et ulagret innringernummer. Ikke legg reelle telefonnumre i en delt testrapport.

Registrer for hver test: **bestått / feilet / ikke utført**, faktisk hørbarhet, om systemets ordinære ringetone også høres, stopptid og lokal diagnose. Målet er stopp straks ved besvart/avvist/avsluttet anrop; mål forsinkelsen på enheten. Reservekontrollen er 500 ms, men systemets leveringsforsinkelse kommer i tillegg. 90-sekundersvakten er et siste vern og kan avbryte et svært langt ringende anrop.

## Feilsøking etter oppdatering til 0.3

1. Installer oppdateringen uten å slette data. Kontroller nødkontakter, av/på og valgt screeningrolle.
2. Trykk «Tillat oppstart ved anrop», godkjenn systemdialogen og kontroller at batteriunntaket vises som gitt. Prøv også å avslå: appen skal vise at unntaket fortsatt mangler.
3. Test lyd/vibrering med knappen. Utfør så et ekte anrop med appen lukket, låst skjerm, lydløs på og Ikke forstyrr av.
4. Testloggen skal skille mellom forespurt tjenestestart og at tjenesten faktisk kjører. Ved feil skal den skille foreground-start, tilgang og tidsavbrudd. Ikke hevde hørbarhet ut fra loggen alene.
5. Besvar, avvis og la innringeren legge på. Kontroller at både lyd og vibrering stopper.
6. Prøv med utilgjengelig ringetone: vibrering skal fortsatt forsøkes og stoppe ved anropsslutt eller sikkerhetsgrensen. Ingen gjentatt lydstart etter manuell stopp.
7. Hvis bakgrunnsstart fortsatt feiler med batteriunntak gitt, noter den presise nye feilmeldingen og telefonens produsentspesifikke bakgrunnsvalg. Ikke legg til flere funksjoner før dette er avklart.

## Kontroller for kontaktvalg og ringetone fra 0.2

- Installer som oppdatering uten å slette appdata. Kontroller at tidligere nummer og aktivering beholdes.
- Velg to forskjellige personer fra kontaktvelgeren; begge skal ligge i listen og kunne utløse ekstra ringetone ved separate anrop.
- Velg to numre fra samme kontakt. Begge skal kunne prioriteres. Samme nummer valgt på nytt skal ikke lage duplikat.
- Avbryt kontaktvelgeren: eksisterende liste skal være uendret. Prøv også kontaktvalg uten tillatelse og manglende kontaktapp; appen skal håndtere feil.
- Fjern én kontakt: øvrige beholdes og det fjernede nummeret gir ingen ekstra lyd. Fjern siste kontakt: funksjonen slås av og det gamle 0.1-nummeret gjenoppstår ikke etter omstart.
- Endre telefonens standardringetone. Neste lydtest/anrop skal bruke det nye valget, gjennom alarmvolumet.
- Bekreft pulserende vibrering i lydløsmodus. Besvar, avvis, la innringeren legge på og trykk Stopp: både lyd og vibrering skal avsluttes. Femsekunderstesten stopper begge.
- Test manglende/taus standardringetone og enhet uten vibrator. Feil skal håndteres uten hengende avspilling.

## Fase 2: øvrig matrise

| Test | Forventet resultat |
| --- | --- |
| Normal ringemodus, DND av | Bare ordinær ringetone |
| Vibrasjon | Ekstra alarmlyd fra valgt nummer dersom enheten tillater det |
| Lydløs via systemmeny | Samme som over |
| OnePlus fysisk lydløsbryter | Faktisk hørbarhet registreres; ingen antakelse om støtte |
| DND med alarmer tillatt | Ekstra lyd forsøkes; noter eventuell dobbeltlyd |
| DND med alarmer blokkert / ingen avbrudd | Begrensning vises; appen endrer ikke DND |
| Alarmvolum null | Ingen garanti for lyd; volum null vises og endres ikke |
| Lydtest i fem sekunder | Hørbar lyd og automatisk stopp; testen gjør ikke ekte anropstest overflødig |
| Innringer i kontaktlisten, kontakttillatelse gitt | Screening og matching virker |
| Kontakttillatelse avslått | Begrensning vises; kontaktanrop kan utebli |
| Ukjent/skjult nummer | Ingen ekstra lyd; ingen falske treff |
| Annet nummer med like sluttsifre | Ingen ekstra lyd |
| Utgående anrop til nødkontakten | Ingen ekstra lyd |
| Funksjon slått av / ingen valgt kontakt | Ingen ekstra lyd |
| Besvar mens ekstra lyd spiller | Ekstra lyd stopper |
| Avvis mens ekstra lyd spiller | Ekstra lyd stopper |
| Innringer legger på | Ekstra lyd stopper |
| Anrop besvares svært raskt | Ingen hengende lyd eller forsinket oppstart |
| Ingen RINGING innen fem sekunder | Ingen lyd, tjenesten avslutter |
| Ringetid over 90 sekunder | Sikkerhetsstopp |
| Andre innkommende anrop og samtale venter | Ingen gammel hengende lyd; prioritering av andre anrop er ikke støttet |
| To aktive SIM | Tydelig diagnose, ingen anropslyd fra prototypen |
| Bytt/fjern SIM under testen | Lyden stopper |
| Trekk tilbake telefonstatus/rolle | Lyden stopper; nye anrop gir ikke ekstra lyd |
| Lydfil mangler eller kan ikke dekodes | Fast feilmelding, ingen hengende tjeneste |
| Trykk «Stopp ekstra lyd nå» | Lyden stopper; ingen ny start fra foreldet arbeid |
| Appens grensesnitt lukket | Screening og eventuell bakgrunnsstart prøves; registrer faktisk resultat |
| Låst skjerm / skjerm av | Samme funksjon og stopp som med åpen skjerm |
| Etter omstart og første opplåsing | Innstillinger bevart; systemet leverer ny screening uten appstart hvis tillatt |
| Etter omstart før første opplåsing | Ikke støttet: credential-lagring og Direct Boot er ikke implementert |
| Etter tvangsstopp | Ikke pålitelig før appen åpnes igjen; begrensning dokumenteres |
| Lang hvile / Doze / batterisparing | Test reelt anrop, ikke bare lydtestknappen |
| Batterioptimalisering aktiv / manuelt unntak | Sammenlign FGS-start; noter behov for OnePlus-spesifikke valg |
| Bluetooth, hodetelefoner og tilkoblet bil | Registrer faktisk lydruting; ingen tvungen høyttalerruting implementert |
| Personvern | Ingen numre/navn i logg/varsler; ingen nettverkstillatelse i APK |
| Hvileforbruk | Ingen egen kontinuerlig tjeneste, lytter eller polling mellom anrop |

Test på API 29/30 for gammel statuslytter og API 31+ for ny callback. API 34, 35 og 36 må inngå i kompatibilitetsmatrisen før støtte oppgis. Android 17/API 37 testes separat med standard lydbegrensninger; bruk `dumpsys audio` og `AudioHardening`-oppføringer ved stille feil. Utviklerkommandoen `adb shell cmd audio set-enable-hardening enable` er en ekstra streng test, ikke en løsning. Gjenopprett enhetens testoppsett etterpå.

## Godkjenningsport

Fortsett til fase 3 først når valgt telefon gir hørbar lyd ved ekte valgt innringer i lydløsmodus, også med grensesnitt lukket og skjerm låst, og alle tre avslutninger stopper lyden uten å endre globale lydinnstillinger. Gjenta minst fem ganger per avslutning. Dokumenter eventuelle nødvendige batterivalg. Ved feil må bakgrunnsstart, lydruting, DND og produsentbegrensninger avklares først.

## Fase 3–6: status etter versjon 0.4

To-anropsregler, stilleperioder, individuelle regler og kontaktredigering er nå implementert og har automatiske tester. Den følgende listen brukes også som fysisk akseptansetest. Individuelle lydvalg, valgfri vibrering og egen avspillingsstyrke er fortsatt ikke implementert fordi lydkjernen er låst:

- To anrop: første er stille; andre innen 3/5/10/15 minutter kvalifiserer; etter vinduet starter ny periode; ulike numre telles separat; duplikathendelser telles én gang; nullstilling etter treff; endret systemtid påvirker ikke monotont intervall; omstart rydder midlertidige registreringer.
- Stilleperioder: start inklusiv/slutt eksklusiv, ukedager, midnatt, overlapp, individuell plan/ignorering, manuell overstyring, sommertid og vintertid. Anrop i stilleperioden skal ikke bidra til et senere par.
- Individuelle regler: uavhengig arv for modus, intervall og plan; deaktivert kontakt; flere nummer per kontakt uten sammenblanding i gjentaksregler; individuell ringetone; redigering.
- Lyd: valgt fil, varig URI-lesetilgang, slettet fil, valgfri vibrering, avspillingsforsterkning og alarmvolum uten permanent systemendring.
- Full UI: kontaktvelger, tilgjengelighet, store skrifter, mørk/lys, diagnostikk, sletting av lokale data og bekreftet kompatibilitetsstatus.

## Oppdateringsflyt fra 0.7

1. Installer 0.7 over 0.6 og kontroller beholdte kontakter, regler, ringetoner og vibrering. Gjenta ekte anrop i lydløsmodus med låst skjerm; DND av.
2. Tillat varsler og automatisk sjekk. Med en senere kompatibel release: kontroller ett varsel per versjon også uten appåpning. Android kan utsette døgnjobben. Test også nett av/på, omstart og lavt batteri.
3. Trykk varsel fra lukket og allerede åpen app. Innstillinger skal vises med nedlastingskortet synlig.
4. Trykk Last ned og behold appen åpen. Etter kontroll skal Androids tillatelse for installasjon fra Nødkontakter vises ved behov, deretter pakkeinstallasjon. Godkjenn/avslå kildetillatelse hver for seg. Avslag og Avbryt skal ikke åpne dialogen om igjen automatisk.
5. Start ny nedlasting, gå til hjemskjerm/lås telefonen. Pakkeinstallasjonen skal ikke åpnes over andre apper. Trykk «Klar til installasjon» for å fortsette. Gjenta etter at appens prosess er avsluttet under nedlasting.
6. Avbryt nett/nedlasting; prøv Last ned igjen. Endret/ufullstendig APK må aldri tilbys til installasjon. Installer-knappen kan brukes etter avbrutt pakkeinstallasjon.
7. Slå av automatisk sjekk og varsler hver for seg; manuell sjekk skal fortsatt fungere. Anropsvarsling må fungere uavhengig av nett og oppdateringsfeil.

Bakgrunnsvarsling kan først observeres i normal bruk når en nyere versjon enn den installerte er publisert. Ingen testversjon med høyere versjonskode publiseres kun for å utløse varselet.

## Kontaktens eget stille tidsrom fra 0.8

1. Oppdater over tidligere versjon. Ingen kontakt skal ha fått et eget tidsrom automatisk; gamle navn, numre, lydvalg og regler skal være beholdt.
2. På kontakt A: Rediger og velg regler → Eget tidsrom uten ekstra lyd. Velg et tidsrom som gjelder nå, og lagre. Åpne redigeringen igjen og kontroller klokkeslettene.
3. Med telefonen lydløs og DND av: ring fra A og fra en annen aktiv kontakt B uten stilleperiode. A skal komme frem uten ekstra lyd/vibrering, B skal fortsatt varsles som før. Gjenta med låst skjerm og appen lukket.
4. Kontroller ved periodens start og slutt: start er med, slutt er ikke med. Prøv 22:00–07:00 over midnatt, og like klokkeslett for hele døgnet.
5. Slå av eget tidsrom og lagre; A skal igjen følge sine øvrige regler. Prøv også med to-anropsregelen: anrop under stilleperioden skal ikke telle som første anrop etter slutt.
6. Kontroller at eksisterende globale/valgte perioder fortsatt gjelder i tillegg. Manuell overstyring i Innstillinger skal fortsatt overstyre alle perioder; kontaktredigeringen skal forklare dette når den er på.

## Språk og appnavn i 1.0

1. Nyinstallasjon: språkvelgeren skal vises på engelsk, også med norsk systemspråk. Norske telefoner skal ha norsk bokmål forhåndsvalgt. Velg språk, trykk Continue, lukk og åpne appen; valget skal huskes. Ikke bruk avinstallering på en telefon med kontakter som skal beholdes.
2. Oppgradering over 0.8: kontakter, regler, egne stilleperioder og lydvalg skal beholdes uten ny førstegangsveiviser. Norske systemvarianter skal gi norsk som utgangspunkt; andre støttede systemer følger sitt språk. Ustøttede språk bruker engelsk.
3. Prøv alle tolv språk under Innstillinger → Språk. Gå gjennom faner, kontaktredigering, ukedager, egne klokkeslett, ringetonevalg, feilmeldinger og oppdateringskort. Lange tyske/finske tekster må kunne rulles og må ikke skjule knappene; kinesiske/japanske tegn må vises riktig.
4. Norsk systemspråk + engelsk grensesnitt: startskjermen og appoverskriften skal hete Nødkontakter. Engelsk systemspråk + norsk grensesnitt: navnet skal være Emergency contacts. Gjenta etter endring av systemspråk og appomstart. Kontroller også nynorsk/no-systemvarianter.
5. Test språkbytte tilbake til Følg telefonens språk, inklusive ukedagsnavn etter flere bytter. Navn brukeren har skrevet for kontakter og stilleperioder skal ikke oversettes eller endres.
6. Utløs lydtest på valgt språk: varseltekst skal følge grensesnittspråket, uten endret lyd/vibrering. Gjenta reelt nødkontaktanrop i lydløsmodus med DND av og låst skjerm, og kontroller stopp ved svar/avvisning/avslutning.
7. Kontroller at gamle diagnostikklogger vises på valgt språk og at prototype ikke vises i aktive skjermer, varsler eller systemets appnavn. Oppdateringsvarsler og pakkeinstallasjon skal fortsatt fungere som før.

Brukeren har rapportert fungerende anropsvarsling på to Samsung-telefoner, OnePlus og Google Pixel. Modell-, Android- og APK-versjoner er ikke oppgitt. Dette er ikke en ny fysisk gjennomgang av samtlige oversettelser eller 1.0-grensesnittet.

## Varslingsalarmer 1.1 – fysisk gjennomgang

1. Oppdater over 1.0 og bekreft at anropskontakter, stilleperioder, lyd og språk beholdes. Overvåk varsler skal være av og listen tom ved første bruk.
2. Åpne Alarmer og opprett to regler fra installert Home Assistant-app: `EC_FIRE_A4C9` og `EC_INTRUSION_B8D1`, med ulike alarmtekster. Avbryt en redigering og sjekk at den ikke ble lagret. Åpne lagrede regler igjen, endre og slett en regel.
3. Gi varseltilgang manuelt i Android. Ved «Begrenset innstilling»: les forklaringen, åpne Androids appinformasjon, tillat begrensede innstillinger hvis du stoler på appen, og gi deretter varseltilgang. Kontroller tilkoblingsstatus, appens egne varsler, bakgrunnsstart og alarmvolum. Slå på overvåking først når oppsettet er klart.
4. Prøv femsekunderstesten og stoppknappen. Dette tester ikke Home Assistant-levering. Send deretter ekte Home Assistant-varsel med koden i synlig message, `priority: high`, `ttl: 0` og en unik tag, som vist i README.
5. Test skjerm på, skjerm låst, app lukket og etter lengre hvile. Bekreft faktisk lyd og korrekt egen tekst. Godkjenn/avslå fullskjermtillatelse hver for seg: vanlig varsel/lyd skal fortsatt kunne virke ved avslag. Ingen fullskjermvisning kan loves uavhengig av Androids kanalregler.
6. Send feil kode, feil store/små bokstaver og samme kode fra en annen app: ingen alarm. Kode som bare finnes i skjult data/tag eller fordelt over to tekstfelt skal ikke matches. Prøv gruppevarsler: bare det konkrete barnevarselet skal utløse.
7. Utløs brann og innbrudd samtidig; begge egne tekster skal beholdes. Utløs et ekte varsel under en test, også for samme regel: det ekte varselet skal fortsette som vanlig alarm, ikke stoppes etter fem sekunder.
8. Stopp alarmen fra egen skjerm, oversikt, alarmfane og varsel. Prøv gammel varselhandling etter en nyere alarm; den gamle skal ikke stoppe den nye. Roter alarmskjermen og kontroller at aktiv tekst/stoppknapp bevares. Stopptasten skal være tilgjengelig selv med lange/flere alarmtekster.
9. Bekreft ordinær tidsgrense på 10 minutter uten nye meldinger og at nye meldinger i samme økt ikke forlenger fristen. Alarmen skal stå igjen for kvittering, og «Spill alarmen igjen» skal kunne starte lyd på nytt. Ikke vent ti minutter under femsekunderstesten.
10. Avslutt appens prosess under en aktiv alarm og start appen igjen. Ventende alarm skal vises, men ingen automatisk gammelt-alarm-avspilling uten ny hendelse eller eksplisitt replay. Etter omstart/opplåsing, send et nytt ekte varsel og kontroller at systemets lytter kobler seg til.
11. Trekk tilbake varseltilgang/batteriunntak/egne varsler, slå av kildeappen eller nett, og sett alarmvolum null/DND på hver for seg. Oppsettet skal vise manglene. Appen kan ikke varsle om meldinger Home Assistant ikke leverer. Gjenopprett riktige innstillinger etterpå.
12. Test et ekte nødkontaktanrop før, under og etter en varslingsalarm. Bekreft at stopping av varslingsalarmen ikke stopper telefonens ekstra lyd eller vibrering, og at stopping av anropslyd ikke endrer varslingsalarmer. Gjenta på de aktuelle Samsung-/OnePlus-/Pixel-enhetene.
13. Kontroller de nye tekstene på alle tolv språk og at brukerdefinert alarmtekst ikke oversettes. Ingen innkommende notification-body skal dukke opp i lokale logger eller oppdateringsforespørsler.

Dette er tilleggsvarsling. Fysiske røykvarslere må fortsatt fungere selv om telefonen, Home Assistant, nett eller Android-tilganger svikter. Denne funksjonens ende-til-ende-kjede er ikke fysisk testet i utviklingsmiljøet uten tilkoblet telefon.

## Lyd og volum for varslingsalarmer i 1.2

1. Oppdater over 1.1.1. Gamle utløsere og alarmtekster skal være beholdt, med telefonens alarmlyd og 100 % som standard. Kontroller også at anropsringetone og anropsvolum er uendret.
2. Alarmer → Alarmlyd og volum: velg en alarmtone fra telefonen. Kontroller femsekunderstest, lagret navn, appomstart og faktisk Home Assistant-varsel med låst skjerm.
3. Velg lydfil (lydfil under 20 MB), kontroller samme test og omstart. Fjern eller flytt kildefilen etter import; den private kopien skal fortsatt spilles. Prøv tom, ugyldig og for stor fil: forrige lagrede valg skal bevares, og feilmelding vises.
4. Prøv 25 %, 50 % og 100 % med fast system-alarmvolum. Kontroller at telefonens systemvolum ikke endres. Prøv appvolum 0 og systemvolum 0 hver for seg, og at riktig advarsel vises. Gjenopprett hørbart volum etterpå.
5. Bruk telefonens alarmlyd for å fjerne eget valg, men beholde valgt appvolum. Endre telefonens standardalarmtone og kontroller at neste alarm følger det nye systemvalget.
6. Endre volum mens en alarm spiller; den aktive alarmen skal fortsette med startprofilen. Etter stopp/neste alarm eller eksplisitt replay skal nye innstillinger brukes. Reell alarm som kommer under en test skal ta over med nåværende profil og ordinær varighet.
7. Gjør en privat lydkopi utilgjengelig i en testinstallasjon: neste alarm skal prøve telefonens alarmtone med valgt appvolum og vise reservebeskjed. Stopp under klargjøring/reserveovergang; ingen forsinket lyd skal starte etter stopp.
8. Prøv lydtesten uten opprettede regler og uten aktivert overvåking. Den skal vare fem sekunder og ikke opprette noen permanent utløser. Den må ikke kjøre over en allerede aktiv alarm.
9. Gjenta ekte anropsvarsling under/etter varslingsalarm, også med egne lydvalg. Stopping/filrydding av den ene må ikke endre avspilling eller innstillinger for den andre. Gå gjennom de nye kontrollene på de støttede språkene.
