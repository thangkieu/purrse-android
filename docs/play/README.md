# Purrse on Google Play

Checked against Google's pages on 2 January 2027. Google changes these rules, so check the linked pages again before a closed test or production.

## Done in the repo

- **Bundle:** every GitHub build now makes `purrse.aab` as well as `purrse.apk`, both signed with the same Purrse key. The latest release has both.
- **Target API:** `targetSdk = 36` (Android 16), which Play has required since 31 Aug 2026.
- **Version:** `versionCode` is the GitHub run number, so it goes up on every build.
- **Release build:** minified, resources shrunk, not debuggable.
- **Permissions:** INTERNET (exchange rates, and Google Drive backup when turned on), POST_NOTIFICATIONS, and the notification listener service. No SMS, call log, contacts, location or QUERY_ALL_PACKAGES. Bank apps are listed with a launcher `<queries>` intent, which needs no permission.
- **In-app:** Settings > About shows Privacy policy, the version and the credit line.
- **Website:** a homepage, privacy policy and terms are in `website/`, a Cloudflare Worker static site set up like Purrdo's. It isn't online yet. The app and listing expect the privacy policy at https://purrse.purrspective.uk/privacy.
- **Store pictures:** `icon-512.png` (512 x 512, 32-bit PNG) and `feature-graphic.png` (1024 x 500, no alpha). The test phone now has a Pixel 6 screen (1080 x 2400), so the screenshots on the screenshots branch are big enough for the listing.

## Store listing text

**App name:** Purrse

**Short description** (71 characters):
Reads your bank alerts to track accounts, money moves and spending

**Full description:**
Purrse puts all your accounts, money moves and spending in one place, without bank logins.

It reads the notifications your bank and card apps already send. You pick which apps it reads, and it ignores every other app. From each alert it picks out the amount, the shop and the card digits, and files the transaction under the right account and category.

- See every account's balance, in Singapore dollars or its own currency
- Follow money as it moves between your accounts, month by month
- See spending by category, with a monthly plan and goals
- Teach Purrse a new alert wording in a few taps
- Daily exchange rates from the Monetary Authority of Singapore, for accounts in other currencies
- Save a backup file or export your transactions as CSV

Everything stays on your phone. No account, no sign-in, no ads, no analytics and no subscription. The only thing Purrse fetches from the internet is the daily exchange rates.

Purrse doesn't connect to your bank and can't move money. Its totals follow the alerts you get, so they can differ from your bank's own balance.

Made with love by thangkieu in Singapore.

**Category:** Finance
**Contact email:** purrspectivestudiosg@gmail.com
**Privacy policy URL:** https://purrse.purrspective.uk/privacy

## App content answers (Play Console > App content)

These are my reading of Google's forms. Check each one as you fill it in.

- **Privacy policy:** the URL above, once it's online.
- **Ads:** No.
- **App access:** nothing is behind a sign-in, so all functions are available without special access.
- **Target audience:** 18 and over (it's a money app; stay out of the Families policy).
- **Content rating:** fill in the questionnaire. Nothing in the app should raise the rating.
- **Data safety:** Google counts data as "collected" when it leaves the phone. The exchange rate request sends only currency codes. Google Drive backup sends all of Purrse's data, but only to the user's own Drive, when they turn it on. I couldn't confirm how Google wants a backup to the user's own Drive declared, so read the form's notes on that before you answer. If you declare it, the data is financial info (transactions and balances) and photos, sent only at the user's choice, encrypted in transit (Drive uses HTTPS), and the user can delete it in their Drive.
- **Financial features:** every app must fill this in. Purrse doesn't move money, lend, or give financial advice. I couldn't confirm whether Google lists budgeting or expense tracking as a feature to declare, so read the options on the form and pick what matches. https://support.google.com/googleplay/android-developer/answer/13849271
- **Government app, news, health:** No.

## Things Play may look at closely

- **Notification access:** Purrse reads other apps' notifications. That isn't on Play's list of permissions with a declaration form, but Play's User Data policy expects a clear in-app explanation before the user turns it on. The setup screen and Settings > Notification access already say what Purrse reads and why. Reviewers may still ask, so the full description says it plainly too.
- **Bank logos:** the icon set includes bank logos (DBS, UOB, OCBC, HSBC and others). Google can treat other companies' logos as an intellectual property or impersonation problem, above all in store screenshots. It's safer to take the listing screenshots with letter icons, or leave out the logo icons from the Play build.
- **Bank names in screenshots:** the sample data uses real bank names like UOB One and Trust. That describes what the app does, but the same caution applies.

## Google Drive backup (Google Cloud, once)

Purrse uses the shared Purr Drive library, backup and restore only, with the `drive.file` permission.

1. In Google Cloud, use your Purr project or make one for Purrse, and turn on the **Google Drive API**.
2. **OAuth consent screen:** set it to **In production**. In Testing, Google ends the permission after seven days. With only the `drive.file` scope, Google shouldn't need a security review.
3. **Credentials > Create OAuth client ID > Android:** package name `com.thangkieu.purrse`, SHA-1 `5F:9F:1A:DA:01:29:9B:2D:B1:B9:38:10:E2:76:A5:5F:6D:24:F2:18`. That is the Purrse key's certificate, printed in build 19's log (CN=Purrse).
4. If Play ever signs with a key other than this one, add a second Android client with Play's app signing SHA-1 from Play Console > App integrity.

Until the client exists, Connect Google Drive shows Google's error and nothing else changes.

## Your steps in Play Console

1. Create the app "Purrse" with package name `com.thangkieu.purrse` under Purrspective Studio, as an app (not a game), free.
2. **Developer verification:** register the package name and the signing key's certificate in Play Console. Singapore has required this since 30 Sep 2026, and it also covers the APKs you install from GitHub. https://developer.android.com/developer-verification/guides/faq
3. **App signing:** when Play asks about the app signing key, choose to use your own key and upload the same Purrse key the GitHub builds use, so Play and GitHub installs can update each other. Don't let Google make a new key. Play Console shows the steps and its own encryption tool for this. https://support.google.com/googleplay/android-developer/answer/9842756
4. Fill in every App content item above.
5. Fill in the store listing with the text, icon, feature graphic and 4 screenshots.
6. **Internal testing:** Testing > Internal testing > Create release, upload `purrse.aab` from the latest GitHub release, add yourself as a tester, then install from the test link on your Pixel.
7. Before a closed test, check the Publishing overview page and fix anything marked critical.

For production later, if Purrspective Studio is a personal developer account, Google needs a closed test with at least 12 testers opted in for 14 days in a row.
