Nødkontakter 0.7

- Sjekker GitHub i bakgrunnen omtrent én gang per døgn, når nett og batteri tillater det. Android kan utsette sjekken.
- Varsler om en ny versjon. Trykk for å åpne Innstillinger ferdig rullet til nedlastingskortet.
- Last ned åpner Androids pakkeinstallasjon etter at APK-en er ferdig lastet ned og kontrollert, så lenge appen er i forgrunnen.
- Hvis appen er i bakgrunnen, vises «Klar til installasjon». Trykk på varselet for å fortsette.
- Første gang kan Android be om å tillate installasjon fra Nødkontakter. Selve installasjonen må alltid bekreftes.
- Filstørrelse, SHA-256, pakkenavn, versjon og signeringssertifikat kontrolleres før installasjon.
- Automatisk sjekk kan slås av. Oppdateringsvarsler krever at varsler er tillatt.

Alle anropsregler, ringetoner, lydstyrke og vibrering er beholdt fra 0.6. Kontakter og innstillinger beholdes ved vanlig oppdatering; ikke avinstaller først.

Bygg, enhetstester, Android Lint og kontrollsummer for anrops-/lydkjernen kontrolleres før publisering. Varsler, navigasjon og Androids installasjonsdialog må også testes på en fysisk telefon.
