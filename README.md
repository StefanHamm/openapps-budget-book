# Haushaltsbuch

A private household ledger for Android. Accounts, spending, and savings stay in a database on the phone.

The screenshots use fictional sample data.

<p align="center">
  <img src="docs/screenshots/overview.png" width="220" alt="December overview with spending donut and category budgets" />
  <img src="docs/screenshots/accounts.png" width="220" alt="Accounts, cash, savings, and a vacation pot" />
  <img src="docs/screenshots/charts.png" width="220" alt="Monthly income, expenses, and savings rate" />
</p>
<p align="center">
  <img src="docs/screenshots/categories.png" width="220" alt="Expense categories with monthly budgets" />
  <img src="docs/screenshots/planning.png" width="220" alt="Recurring payments and upcoming bills" />
  <img src="docs/screenshots/history.png" width="220" alt="Transaction history grouped by day" />
</p>

## Features

- **Overview.** Switch between day, week, month, year, or a custom range. A donut chart splits spending or income by category, and category budgets show how much of the month is already used.
- **Accounts and pots.** Checking, cash, and savings sit in the available balance. A pot (for example a vacation fund) stays out of that balance and still counts in the statistics. Move money between accounts, or schedule an automatic monthly transfer toward a goal.
- **Charts.** Compare income, expenses, and the result by year, month, week, or day. The selected period shows a savings rate, daily averages, and how much was moved into pots.
- **Categories.** Each category has an icon, a color, and an optional monthly limit. Unused categories can be removed, and bookings can be moved from one category to another.
- **Planning.** Recurring income and bills, automatic pot transfers, and reminders.
- **Privacy.** Hide the balance, or hide every amount, with a tap or a shake. While privacy mode is on, screenshots and the app switcher can be blocked.
- **Backup.** Import a Money Manager `.mmbackup` file, save or restore a JSON backup, or export bookings as CSV.

The interface is available in German, English, and French. It follows the phone language, or you can pick one in settings. The app uses a forest palette, with an optional Material You theme taken from the wallpaper, in light, dark, or system mode.

## Requirements

- Android 8.0 or newer
- JDK 17
- Android SDK

## Build and run

`deploy.ps1` builds the debug APK, installs it on a connected device, and opens the app:

```powershell
.\deploy.ps1
```

To build without installing:

```powershell
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The application id is `de.haushaltsbuch.expressive`.
