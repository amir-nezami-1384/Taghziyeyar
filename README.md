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
plugins/kaloriyab-reminders/      Native Android plugin: AlarmManager reminders, boot restore, channels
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
cp node_modules/@capacitor/core/dist/capacitor.js www/capacitor.js   # Capacitor JS runtime (the page needs it to detect Android)
npx cap add android
npx cap sync android   # also picks up plugins/kaloriyab-reminders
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

Always sign updates with the same keystore and the same `appId`. Android only installs an update over an existing app when both match, and this is what keeps user data after an update. The version name (what users see) comes from `version` in `package.json`; change it by hand for each release. The version code (the internal number the store compares) is set automatically from the workflow run number and always increases. Never commit the keystore to the repository and keep several backups of it.

## Food data

Built-in foods live in `www/data/foods.json` and are loaded at startup, so the app can ship thousands of items without bloating `index.html`. Every item has a stable `id`. Never change or reuse an id, because favorites and other user data refer to it. See `www/data/README.txt` for the format. To preview in a browser, serve the `www` folder with a local web server, because browsers block `fetch` on `file://` pages.

## Backup files

Settings, then "Save and restore data", can export all user data (custom foods, favorites, diary, goal) to a JSON file and restore from one. On Android it uses the Capacitor Filesystem and Share plugins and opens the system share sheet. In a browser it downloads the file.


### Data sources

About 100 generic foods come from USDA FoodData Central (SR Legacy, public domain / CC0). Source: U.S. Department of Agriculture, Agricultural Research Service. FoodData Central. fdc.nal.usda.gov. Each item keeps its FDC id in `src`. Iranian dishes are calculated from typical home recipes using USDA ingredient data and an estimated final cooked weight, so their values are approximate and are marked as such in `src`.

## Display modes

Settings, then "Display mode", switches between two looks: Modern (default) and Classic. Classic uses four bottom tabs (Foods, Today, Favorites, Settings), emoji icons on food cards, a heart for favorites, two summary cards and a 7-day chart on the Today page. The choice is stored on the device.

## Recipe calculator

On the Foods screen, "Build a dish from a recipe" lets the user search ingredients, enter amounts (grams, spoons, bowls, glasses or pieces), the final cooked weight, the number of servings and any added salt. The app shows values per 100 g and per serving and saves the dish as a custom food that can be edited later. Ingredient values are copied into the recipe when it is saved, so later changes to a food do not alter old recipes. Recipes are included in backups.

## Add menu, meals, water and weight

The floating "+" button opens a circular menu: weight, water, "build from a recipe", the four meals (breakfast, lunch, dinner, snack) and "new food". Choosing a meal opens an add sheet with quick entry (calories only), a search box, tabs (all, favorites, frequent, mine) and an accordion grouped by food type. Each diary entry stores its meal; the Today page groups entries by meal with subtotals and shows a water counter (glasses) and a weight log. Water and weight are stored in `localStorage` and included in backups.

## Water reminders and goal animation

Settings has a "water reminder" switch with a morning and an evening time. Reminders are **native Android scheduled notifications**: the app only *defines* them, and Android's `AlarmManager` delivers them, so they appear with the app closed, in the background, and after a reboot. See `docs/REMINDERS_ANDROID.md` for how it works and how to test it on a device. Reaching 8 glasses plays a short confetti animation and skips the rest of today's reminders (un-logging a glass brings them back). In a plain browser there are no reminders, because a web page cannot schedule system notifications.

## Categories

Food categories: dishes, fruit, vegetables, legumes, protein products, nuts and dried fruit, drinks and snacks. They are used by the filter chips, the add-food form and the recipe builder.

## Packaged products

Category "packaged products" is separate from generic foods. A branded product stores `brand`, `pn` (product name), `pkw` (package size), `srv` (serving size), values per 100 g/ml and values per serving (`ps`). The add-food form converts between per-100 and per-serving entry. Units "serving" and "package" are available when logging. No branded data is bundled; entries come from the product label.
