# TRACKADEMIC (Android, Java, OOP)

GWA tracker with Latin honors check, transmuted grades, guest mode, recently deleted grades, and dark mode in Settings.

## Run it
1. Install Android Studio Hedgehog (2023.1) or newer. It bundles JDK 17.
2. File > Open > select this `TrackademicAndroid` folder. Let Gradle sync (needs internet the first time).
3. Press Run on an emulator or phone (Android 7.0+).

Demo login: `demo@trackademic.ph` / `demo1234`. Or tap "Continue as guest".

## OOP map
- `model/`: Course, User, CourseStatus (enum with behavior)
- `logic/`: GradeScale, TransmutationFormula (Strategy: Linear, Default, RawOnly + FormulaFactory), GwaCalculator, HonorsTier/HonorsEvaluator, ProjectCalculator
- `data/`: DbHelper (SQLite), UserRepository, CourseRepository, SettingsStore, SessionManager, PhotoStore
- `ui/`: BaseFragment (Template Method), Auth/Main activities, one Fragment per tab, AvatarRenderer
- `TrackademicApp`: Application class that holds the shared services

## Notes
- Deleted courses are soft-deleted and purged after 30 days.
- GWA counts graded courses only. Failing, INC or dropped grades make Latin honors ineligible.
- Residency and load are confirmed by the user with switches on the Honors tab.
