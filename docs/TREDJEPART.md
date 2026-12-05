# Tredjepart

Ingen appkode eller ressurser er hentet fra referanseprosjektene Priority Caller eller SOS Ring. Se teknisk rapport for undersøkte commits og lisenser.

Bygget bruker følgende hovedavhengigheter:

| Komponent | Versjon | Lisens / kilde |
| --- | --- | --- |
| Gradle wrapper/distribusjon | 8.11.1 | Apache-2.0; LICENSE og NOTICE ved wrapperen; https://github.com/gradle/gradle |
| Android Gradle Plugin | 8.10.1 | Apache-2.0; https://android.googlesource.com/platform/tools/base/ |
| Kotlin / Compose compiler | 2.1.20 | Apache-2.0; https://github.com/JetBrains/kotlin |
| AndroidX Compose BOM | 2025.04.01 | Apache-2.0; https://developer.android.com/jetpack/androidx |
| AndroidX Activity | 1.10.1 | Apache-2.0; samme kilde |
| AndroidX Lifecycle | 2.9.0 | Apache-2.0; samme kilde |
| AndroidX WorkManager | 2.10.1 | Apache-2.0; https://developer.android.com/jetpack/androidx/releases/work |
| AndroidX DataStore | 1.1.4 | Apache-2.0; samme kilde |
| libphonenumber | 9.0.3 | Apache-2.0; https://github.com/google/libphonenumber |
| JUnit, kun tester | 4.13.2 | EPL-1.0; https://github.com/junit-team/junit4 |
| JSON-java, kun JVM-tester | 20240303 | Public Domain; https://github.com/stleary/JSON-java/blob/20240303/LICENSE |

Transitive komponenter følger av Gradles avhengighetsgraf. Prosjektets egen kode er fra 0.5 publisert under Apache-2.0, se LICENSE og NOTICE. Ingen GPL-kode er kopiert. APK-en beholder prosjektets opprinnelige utviklingssignering for å kunne oppdatere eksisterende installasjoner.
