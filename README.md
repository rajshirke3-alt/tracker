# NoteSheet — Spreadsheet-style Note & Record App (Android)

A simple Android app for keeping records in a rows-and-columns (Excel-like) format,
searching them instantly, and printing or exporting to PDF.

## Features
- Create multiple named "sheets" (e.g. Contacts, Inventory, Expenses)
- Each sheet has editable columns (add/rename/delete) and rows (add/delete)
- Tap any cell to edit — data is saved automatically as you type
- Live search box filters rows by matching text in any column
- Print button opens Android's system print dialog — choose a physical
  printer, or pick "Save as PDF" to export the sheet as a PDF file
- All data stored locally on the device (no internet/account needed)

## How to build the APK (no Android Studio required)

1. Create a new **public or private GitHub repository**.
2. Upload every file/folder from this project to that repository, keeping
   the folder structure exactly as-is (including the hidden `.github` folder).
   - Easiest way: on github.com, use "Add file → Upload files" and drag
     the whole extracted folder in, OR use `git` from a computer:
     ```
     git init
     git add .
     git commit -m "Initial commit"
     git branch -M main
     git remote add origin https://github.com/<your-username>/<repo-name>.git
     git push -u origin main
     ```
3. Go to the **Actions** tab of your repository on GitHub.
   A workflow called "Build APK" will run automatically after the push
   (takes ~3-5 minutes).
4. When it finishes (green checkmark), click on the workflow run, scroll
   to **Artifacts**, and download **NoteSheet-debug-apk** — this is a zip
   containing `app-debug.apk`.
5. Transfer the APK to your Android phone (e.g. via Google Drive, email,
   or USB), then tap it to install.
   - You'll need to allow "Install unknown apps" for whichever app you
     use to open the file (Settings → Apps → Special access → Install
     unknown apps).

You can re-run the build anytime from the Actions tab
("Run workflow" button) or by pushing new changes.

## Editing the app later
If you want to change anything (colors, default column names, app name,
icon, etc.), the project can also be opened directly in **Android Studio**
(File → Open → select the extracted `NoteSheet` folder) if you ever want a
full IDE. That's optional — the GitHub Actions build works without it.

Key files:
- `app/src/main/java/com/notesheet/app/MainActivity.kt` — sheet list screen
- `app/src/main/java/com/notesheet/app/SheetActivity.kt` — the spreadsheet grid
- `app/src/main/java/com/notesheet/app/print/GridPrintAdapter.kt` — PDF/print rendering
- `app/src/main/res/values/strings.xml` — app name
- `app/src/main/res/values/colors.xml` — theme colors

## Notes
- Minimum Android version supported: Android 7.0 (API 24)
- This build produces a **debug APK**, which is fine for installing on
  your own phone. If you ever want to publish it on the Play Store, that
  requires generating a signed release build with your own keystore —
  ask if you'd like help setting that up later.
