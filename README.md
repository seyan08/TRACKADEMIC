<div align="center">

# 🎓 Trackademic

### Know your standing. Plan your success.

A GWA tracker built for Filipino students. Log your grades, watch your GWA update instantly, and check your Latin honors progress, on your phone and in your browser.

[![Live website](https://img.shields.io/badge/Website-trackademic--7150b.web.app-C2245C?style=for-the-badge&logo=firebase&logoColor=white)](https://trackademic-7150b.web.app)
![Android](https://img.shields.io/badge/Android-Java%2017-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20Hosting-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)
![Material 3](https://img.shields.io/badge/Material-3-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white)

[**Open the website**](https://trackademic-7150b.web.app) · [**Privacy policy**](https://trackademic-7150b.web.app/privacy.html) · [**Download the latest APK**](../../actions)

</div>

---

## ✨ Features

| | |
|---|---|
| 📊 **Instant GWA** | Add every course and grade, and your GWA updates right away. |
| 🗓️ **Term by term** | See each term's GWA and a trend line that shows whether you are improving. |
| 🏅 **Latin honors** | Check where you stand on Cum Laude, Magna and Summa, and what it takes to reach the next level. |
| 🏫 **Your school's rules** | Set honors levels, failing grade, INC and dropped rules, extra requirements, and which courses are left out of your GWA (NSTP and PATHFIT by default). |
| 🧮 **Transmuted grade formula** | Use the default formula, your school's own `base + (raw % × multiplier)`, or show the raw grade only. |
| 🎯 **Project planner** | Enter a raw score and see the transmuted grade it becomes. |
| 🔄 **Phone and web in sync** | Sign in once and your courses, school rules, settings and profile picture follow you. |
| 🔐 **Safe sign-in** | Google, or email and password with email verification. Change password, add a password to a Google account, forgot password, and delete account are all built in. |
| 🌙 **Dark mode** | Easy on the eyes at night. |
| 🧑‍🎨 **Profile** | Pick a cute avatar or use your own photo. |

## 🎬 Demo

<!-- After uploading the video on GitHub, replace the line below with the link GitHub gives you (https://github.com/user-attachments/assets/...) -->
https://github.com/user-attachments/assets/b01948c2-a825-437b-85f0-d060ff3d8e11

## 🚀 First time using it

1. **Create an account** with Google or with your email.
2. **Set up your school rules.** Use the defaults, or enter the rules from your student handbook.
3. **Add your courses** in the Grades tab and watch your GWA appear.
4. Open the **Honors** tab to see how close you are to each level.

## 🧰 Built with

| Part | Technology |
|---|---|
| Android app | Java 17, Android Gradle Plugin 8.2.2, Material 3, SQLite |
| Website | HTML, CSS and plain JavaScript (no framework) |
| Accounts | Firebase Authentication (Google and email/password) |
| Cloud data | Cloud Firestore |
| Hosting | Firebase Hosting |
| Builds | GitHub Actions |

## 🗂️ Project structure

```
TrackademicAndroid/
├── app/                     Android app (package com.trackademic.app)
│   └── src/main/java/com/trackademic/app/
│       ├── data/            SQLite, Firebase sync, settings, school rules storage
│       ├── logic/           GWA, honors, transmutation and grade calculations
│       ├── model/           Course, User and other data classes
│       └── ui/              Screens: Home, Grades, Terms, Honors, Project, Settings
├── web/
│   └── public/              The website
│       ├── index.html
│       ├── privacy.html
│       ├── css/styles.css
│       └── js/              config, stores, logic, ui and app files
├── firestore.rules          Database security rules
└── .github/workflows/       Builds the APK on every push
```

## 🛠️ Run it yourself

### Android app

1. Install **Android Studio** and open the `TrackademicAndroid` folder.
2. Add your own `google-services.json` to the `app/` folder (see Firebase setup below).
3. Press **Run**, or build from the terminal:

```bash
./gradlew assembleDebug
```

The APK is saved in `app/build/outputs/apk/debug/`.

### Download a ready-made APK

Every push to `main` builds an APK. Open the **Actions** tab, choose the latest green run, and download the `trackademic-debug-apk` file.

### Website

Run it locally by serving the `web/public` folder, for example with the **Live Server** extension in VS Code. To publish it:

```bash
firebase deploy --only hosting
```

## 🔥 Firebase setup

1. Create a project in the [Firebase console](https://console.firebase.google.com).
2. Turn on **Authentication** with the **Google** and **Email/Password** providers.
3. Create a **Firestore** database and publish the rules from `firestore.rules`. They let a signed-in student with a verified email read and write only their own data.
4. Add an **Android app** with the package name `com.trackademic.app`, then add your signing key's **SHA-1** fingerprints. Google sign-in fails with code 10 without them.
5. Download `google-services.json` and place it in `app/`.
6. Add a **Web app** and paste its config into `web/public/js/config.js`.

> The project uses a fixed debug key (`app/debug.keystore`) so that the APK built by GitHub works with Google sign-in. Do not use it for a Play Store release. Make a separate release key for that.

## 🔒 Privacy

Trackademic only keeps what it needs to work: your account details, your courses and grades, your settings, and a small copy of your profile picture. Read the full [privacy policy](https://trackademic-7150b.web.app/privacy.html).

## 🤝 Questions or feedback

Use the contact form linked in the privacy policy.

---

<div align="center">

Made with 💗 for students who want to stop guessing their grades.

</div>
