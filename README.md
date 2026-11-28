# Kaloriyab

A simple, friendly nutrition facts app for foods and drinks. Look up calories, carbohydrates, sugar, protein, fat, fiber and salt, add your own items, and keep a daily food diary. Built as a single-page web app and packaged for Android with Capacitor.

The interface is in Persian (Farsi) with right-to-left layout.

## Features

- **Food library** with common foods, drinks and snacks, including many Iranian dishes. Search and filter by category.
- **Full nutrition facts table** for every item, styled like a package label: calories, total fat, saturated fat, carbohydrates, sugar, fiber, protein, salt and sodium, with percent of daily reference values (based on a 2000 kcal diet).
- **Flexible amounts and units.** Enter grams or milliliters, teaspoons, tablespoons, bowls, glasses, or pieces. All values are recalculated instantly.
- **Daily diary.** Add what you ate today, see daily totals with progress bars, remove entries, and browse previous days.
- **Favorites.** Star the items you use most and filter by them.
- **Custom foods.** Add, edit and delete your own items, including an optional weight per piece.
- **Easy for all ages.** Large touch targets, high contrast, and three text size options.
- **Light and dark mode** that follows your device settings.
- **Works offline** after installation, apart from the web font, which falls back to a system font when offline.

## Data and privacy

Everything you add (custom foods, favorites, diary entries, text size) is stored locally on your device using the browser storage of the app. Nothing is sent to any server. Clearing the app data or the browser data removes it.

## Disclaimer

Nutrition values are approximate averages per 100 g or 100 ml and can differ by brand and recipe. Conversions from spoons, bowls and glasses to grams are rough estimates. This app is for general information only and is not medical or dietary advice. Consult a doctor or a registered dietitian for health decisions.

## Project structure

```
www/index.html                    The whole app (HTML, CSS and JavaScript)
capacitor.config.json             Capacitor configuration
package.json                      Dependencies
.github/workflows/build-apk.yml   GitHub Actions workflow that builds the APK
```

## Build the Android APK with GitHub Actions

No local Android setup is needed.

1. Push this repository to GitHub.
2. Open the **Actions** tab and select **Build APK**.
3. Click **Run workflow** (it also runs on every push to `main`).
4. When the run finishes, download the `kaloriyab-apk` artifact. It contains `app-debug.apk`.
5. Copy the APK to your phone and install it. You may need to allow installing apps from unknown sources.

The result is a debug APK. To publish on an app store, create a signed release build.

## Build locally

Requirements: Node.js (LTS), JDK 21 and Android Studio.

```
npm install
npx cap add android
npx cap sync android
npx cap open android
```

Then in Android Studio choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**. The file is created at `android/app/build/outputs/apk/debug/app-debug.apk`.

After editing `www/index.html`, run `npx cap sync android` again.

## Run in the browser

Open `www/index.html` in any modern browser. No build step is required.

## Customize

- Change `appId` and `appName` in `capacitor.config.json` before publishing.
- Add or edit built-in foods in the `SEED` array in `www/index.html`. Each entry holds name, category, unit, calories, carbohydrates, sugar, protein, salt, fat, saturated fat and fiber, all per 100 g or 100 ml.

## License

No license has been chosen yet. Add a `LICENSE` file (for example MIT) if you want others to reuse the code.

## Release signing and store publishing

The workflow always builds a debug APK. If these repository secrets exist, it also builds a signed release APK (`kaloriyab-release.apk`):

- `KEYSTORE_BASE64` (the keystore file encoded as base64)
- `KEYSTORE_PASSWORD`
- `KEY_PASSWORD`
- `KEY_ALIAS`

Always sign updates with the same keystore and the same `appId`. Android only installs an update over an existing app when both match, and this is what keeps user data after an update. The version code is set automatically from the workflow run number. Never commit the keystore to the repository and keep several backups of it.

## Food data

Built-in foods live in `www/data/foods.json` and are loaded at startup, so the app can ship thousands of items without bloating `index.html`. Every item has a stable `id`. Never change or reuse an id, because favorites and other user data refer to it. See `www/data/README.txt` for the format. To preview in a browser, serve the `www` folder with a local web server, because browsers block `fetch` on `file://` pages.

## Backup files

Settings, then "Save and restore data", can export all user data (custom foods, favorites, diary, goal) to a JSON file and restore from one. On Android it uses the Capacitor Filesystem and Share plugins and opens the system share sheet. In a browser it downloads the file.
