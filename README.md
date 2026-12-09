# Haushaltsbuch

A private household ledger for Android. Accounts, spending, and savings stay in a local database on your phone.

<p align="center">
  <img src="docs/screenshots/showcase.png" alt="Haushaltsbuch overview, accounts, charts, and categories" width="100%" />
</p>

<details>
<summary>More screens (Planning &amp; History)</summary>
<br />
<table>
  <tr>
    <td align="center"><img src="docs/screenshots/planning.png" width="240" alt="Recurring payments and upcoming bills" /></td>
    <td align="center"><img src="docs/screenshots/history.png" width="240" alt="Transaction history grouped by day" /></td>
  </tr>
  <tr>
    <td align="center"><sub>Planning &amp; recurring bills</sub></td>
    <td align="center"><sub>Transaction history</sub></td>
  </tr>
</table>
</details>

<sub>Screenshots use fictional sample data. A fresh install starts with an empty ledger.</sub>

## Download

Grab the latest signed APK from the [GitHub Releases](https://github.com/StefanHamm/openapps-budget-book/releases/latest) page (Android 8.0 or newer).

## Features

- **Overview.** Switch between day, week, month, year, or a custom range. A donut chart splits spending or income by category, and category budgets show how much of the month is already used.
- **Accounts and pots.** Checking, cash, and savings sit in the available balance. A pot (for example a vacation fund) stays out of that balance and still counts in the statistics. Move money between accounts, or schedule an automatic monthly transfer toward a goal.
- **Charts.** Compare income, expenses, and the result by year, month, week, or day. The selected period shows a savings rate, daily averages, and how much was moved into pots.
- **Categories.** Each category has an icon, a color, and an optional monthly limit. Unused categories can be removed, and bookings can be moved from one category to another.
- **Planning.** Recurring income and bills, automatic pot transfers, and reminders.
- **Privacy.** Hide the balance, or hide every amount, with a tap or a shake. While privacy mode is on, screenshots and the app switcher can be blocked.
- **Backup.** Save or restore a full JSON backup, or export bookings as CSV.

The interface is available in German, English, and French. It follows the phone language, or you can pick one in settings. The app uses a forest palette, with an optional Material You theme taken from the wallpaper, in light, dark, or system mode.

## Build from source

Requirements: Android 8.0+, JDK 17, Android SDK.

`deploy.ps1` builds the debug APK, installs it on a connected device, and opens the app:

```powershell
.\deploy.ps1
```

To build a release APK:

```powershell
gradle :app:assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`. The application id is `de.haushaltsbuch.expressive`.
