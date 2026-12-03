# Publishing on Google Play

What is in the repository, and what has to be entered by hand in Play Console.

## In the repository

| What | Where |
| --- | --- |
| Listing texts (title, short and full description, release notes), English and Croatian | `fastlane/metadata/android/<locale>/` |
| Store icon (512 x 512), feature graphic (1024 x 500), six phone screenshots (1080 x 2160) | `fastlane/metadata/android/en-US/images/` |
| Privacy policy | [`PRIVACY.md`](../PRIVACY.md), linked from Settings in the app |

The folder layout is the one `fastlane supply` reads, so the listing can be uploaded with it later.
Until then the files are the source to copy from.

## Building the upload

```bash
./gradlew bundleRelease      # app/build/outputs/bundle/release/app-release.aab
```

The bundle is signed with the upload key named in `keystore.properties` (see the README). Enrol in
Play App Signing when creating the app: Google then holds the app signing key and the upload key can
be replaced if it is ever lost. Raise `versionCode` for every upload.

## Play Console forms

**App content**

- *Privacy policy:* `https://github.com/Varzden/gym-tracker/blob/main/PRIVACY.md`
- *App access:* all functionality is available without special access.
- *Ads:* no ads.
- *Content rating:* questionnaire, category Utility / Productivity; no violence, no user-generated
  content shared with others, no purchases.
- *Target audience:* 18 and over (or 13 and over); not designed for children.
- *Data safety:* the app does not collect or share any user data. Nothing leaves the device through
  the app: it has no internet permission. Data is not encrypted in transit because it is not
  transmitted. Users can delete their data in the app or by uninstalling it.
- *Health apps:* the app has health features, category *Activity and fitness*: it records the
  workouts and the body weight the user types in, and Google's definition of that category includes
  measuring weight. *Nutrition and weight management* does not apply: there are no diets, meal plans
  or weight goals. It reads no sensors, does not use Health Connect and shares nothing.
- *Government, financial, news:* none of these.

**Foreground service permission** (the app declares `FOREGROUND_SERVICE_SPECIAL_USE`)

- *Use case:* other, described as: "Rest timer between two sets of a workout. The user starts it by
  saving a set; a notification shows the countdown with 'Add 30 s' and 'Skip' actions. The service
  runs for one to three minutes, only while the countdown is active, and stops when the rest ends or
  the user skips it."
- *Why it cannot be deferred or interrupted:* "The countdown has to end at the exact second and
  vibrate with the screen locked, because the user is resting between two sets with the phone put
  away. A deferred or interrupted task would end the rest late or not at all."
- *Video:* a short screen recording that shows switching the rest timer on in Settings, saving an
  entry, the countdown in the app and in the notification, locking the screen, and the alert when the
  rest is over. Upload it anywhere that gives a link (an unlisted YouTube video is the usual choice).

**Store settings**

- *Category:* Health & Fitness.
- *Contact details:* an email address is required and is shown publicly on the listing.

## Before production

A personal developer account created after 13 November 2023 has to run a closed test with at least
12 testers opted in for 14 days in a row before it can apply for production access. Internal testing
(up to 100 testers, available at once) does not count towards that, but it is the quickest way to get
the Play build onto your own phone.

Moving an existing log into the Play build: in the old install choose *Settings > Export backup*,
install the app from Play, then *Settings > Restore backup*.
