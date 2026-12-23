# Testing Report — SriRamKunamsetty

- **GitHub Username:** `SriRamKunamsetty`
- **Device / Emulator:** `vivo V2318`
- **Android Version:** `Android 16 (API 36)`
- **App Version:** `Save.it v1.0`
- **Tested Commit:** `f915fcd`

## Features Explored
- [x] Built and launched `save_it`
- [x] Created expense: ₹120, title `Coffee`, category `Food`
- [x] Created expense: ₹250, title `SriRamKunamsetty`
- [x] Recorded income: ₹5,000 (`Salary`)
- [x] Checked Transaction History list
- [x] Checked Calendar view
- [x] Checked Analytics screen
- [x] Switched between Light and Dark themes
- [x] Tested Delete confirmation dialog (both Cancel and Delete)

## Testing Results

| Feature / Scenario | Result (Pass / Fail) | Notes |
|---|---|---|
| Build & Launch | Pass | App installed and launched cleanly on `vivo V2318` (Android 16). |
| Add Expense (`Coffee`, ₹120, Food) | Pass | Shown in History as `Coffee`, category `Food · 5:31 PM`, `-120 INR`. |
| Add Expense (`SriRamKunamsetty`, ₹250) | Pass | Shown in History as `SriRamKunamsetty`, category `Other · 5:31 PM`, `-250 INR`. |
| Add Income (₹5,000) | Pass | Shown as `Salary`, `Other · 5:31 PM`, `+5,000 INR`. Home showed Spent `₹370`, Income `₹5,000`, Net `+₹4,630`, Balance `₹4,630`, and snackbar `"Salary" added`. |
| Transaction History | Pass | List shows search bar, type/time/category/min-max/sort filters, and all 3 entries under `Wednesday, 23 Dec 2026`. |
| Calendar View | Pass | Shows `December 2026` grid with date `23` selected and a dot marker indicating transactions on that day. |
| Analytics Screen | Pass (with UI issues) | Displays `Avg Monthly Expenses: 370 INR`, `Avg Monthly Income: 5,000 INR`, and donut chart (`68% Other`, `32% Food`), but has dark-mode contrast and axis overlap issues noted below. |
| Light / Dark Mode Switch | Pass | Switching between Light and Dark worked across Home and Settings (`Light` / `Dark` / `System Default`). |
| Delete Dialog — Cancel | Pass | Swiped left on `Coffee`, tapped `Cancel` on `Delete Transaction` dialog; `Coffee` remained in the list. |
| Delete Dialog — Delete | Pass | Swiped left on `Coffee` again, tapped `Delete`; `Coffee` (`-120 INR`) was removed. `Salary` (`+5,000 INR`) and `SriRamKunamsetty` (`-250 INR`) remained. |

## Bugs Encountered (if any)
1. **Spending cap decimal truncation (Settings → Spending Caps):** Entering `150.75` in `Daily cap (INR)`, saving, and reopening Settings shows `150` instead of `150.75`.
2. **Dark mode contrast on Analytics:** In Dark Mode, the chart legend text (`Income`, `Expense`, `(68%) Other`, `(32%) Food`, `(100%) Other`) renders in dark text on a dark card background, making it hard to read.
3. **Chart axis label overlap on Analytics:** In `Income vs Expenses`, the x-axis labels (`0.0`, `1250.0`, `2500.0`, `3750.0`, `5000.0`) are drawn inside the blue Income bar.

## Screenshots

### Home (Light Mode)
![Home Light Mode](assets/SriRamKunamsetty/home-light.png)

### Home (Dark Mode)
![Home Dark Mode](assets/SriRamKunamsetty/home-dark.png)

### Transaction History
![Transaction History](assets/SriRamKunamsetty/history.png)

### Calendar View
![Calendar View](assets/SriRamKunamsetty/calendar.png)

### Analytics Screen
![Analytics Screen](assets/SriRamKunamsetty/analytics.png)

### Settings (Light Mode)
![Settings Light Mode](assets/SriRamKunamsetty/settings-light.png)

### Delete Confirmation Dialog
![Delete Confirmation Dialog](assets/SriRamKunamsetty/delete-dialog.png)

### After Deleting Transaction
![After Delete](assets/SriRamKunamsetty/after-delete.png)

### Screen Recording
Attached to the PR description (`issue56_full_demo.mp4`).

## Personal Feedback

### 1. Which feature did you find most useful and why?
The quick-entry bar on the Home screen (for example typing `Coffee 120 #food`) felt very useful because I could add expenses quickly in one line with title, amount, and category without going through a separate form. The filters and Calendar view in Transaction History were also helpful for checking entries added on a specific date.

### 2. What is one improvement you would suggest?
Improve Dark Mode readability on the Analytics screen by using light text for the chart legends (`Income`, `Expense`, `(68%) Other`, `(32%) Food`, `(100%) Other`) and moving the x-axis labels outside the `Income vs Expenses` bar so they don't overlap. Also, keeping decimal digits in Spending Caps instead of cutting `150.75` down to `150` would make the caps more reliable.

### 3. Did you encounter any unexpected behaviour while using the application?
Yes — saving a decimal daily spending cap (`150.75`) showed `150` after reopening Settings, and the Analytics legend text in Dark Mode was hard to read against the dark background with axis numbers inside the bar.
