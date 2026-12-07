Emergency contacts 1.1.1 / Nødkontakter 1.1.1

- Handles a real alert arriving exactly at the end of a five-second test: the real alarm is promoted instead of timing out.
- New Alarms tab: choose a source app, an exact notification code and your own alarm message.
- Multiple independent triggers, for example fire and intrusion alerts from Home Assistant. Rules can be enabled or disabled individually.
- Matches the actual source package and case-sensitive visible title/message text. Hidden data and images are not read. Monitoring is off by default.
- Separate looping alarm audio using the phone's alarm tone and alarm volume. Stop from the notification, lock-screen alarm or app. Sound stops after 10 minutes; the alert remains for acknowledgement. Tests last 5 seconds.
- Optional full-screen alarm permission on newer Android; sound and standard notifications can work without it.
- Notification-access and background-setup guidance, including restricted settings for downloaded APKs. Original notification content is not stored or uploaded.
- Duplicate callbacks are suppressed. Multiple alarm messages remain visible together, and an actual alert takes priority over a test.
- Existing phone-call alerts, contacts, rules, quiet hours and audio settings are preserved.

165 unit tests pass, with localization checks, protected-core checks, APK build and Android Lint. Real Home Assistant delivery, notification access, lock-screen presentation and alarm audibility still require testing on physical phones.

This is an additional warning path. The source app must deliver a notification, and Android settings must allow the alarm. Keep physical smoke alarms operational. See the README for a Home Assistant example.
