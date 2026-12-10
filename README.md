# cleantv

Small apps for a home Android TV (32FSV22, Android 14, userdebug build). They are built without Gradle and
installed over wireless ADB. The on-screen texts are in Uzbek.

| Folder | What |
|---|---|
| `launcher/` | `uz.tv.home` home screen: wallpaper carousel, clock, Hijri date, Tashkent prayer times, app row. `com.android.qorovul`: a daily YouTube limit for the kids (30 minutes). `uz.tv.home/.Masala`: math sets that earn extra YouTube minutes |
| `pdfviewer/` | `uz.tv.pdf`: a simple PDF viewer (PDFs in Download, or opened from other apps) |

## Build and install

Needs JDK 21 (`javac`, `keytool`), Android SDK `build-tools/34.0.0` and `platforms/android-34` in `~/Android/Sdk`,
and `adb` in `tools/platform-tools/`.

```sh
cd launcher
sh build.sh                 # tests, home.apk, qorovul.apk
sh deploy.sh TV_IP:PORT     # PORT: the _adb-tls-connect line of `adb mdns services`
```

`build.sh` creates `key.jks` on the first run. Keep it: an installed app can only be updated with the same key.

`pdfviewer/build.sh` builds `pdfviewer/pdf.apk`; install it with `adb install -r`.

## YouTube limit

- `com.android.qorovul` is an accessibility service that wakes up only when the YouTube window changes. It sums
  today's YouTube time from the usage log (counted from midnight).
- At the limit it goes to the home screen and opens the math sets.
- The limit is `LIMIT` in `launcher/src/uz/tv/home/Qorovul.java`. Change it, then run `build.sh` and `deploy.sh`.
- The package and process names (`com.android.qorovul`, `com.hisilicon.explorer`) keep the TV's vendor memory
  cleaner from killing the service. See `launcher/qorovul/AndroidManifest.xml`.
- `deploy.sh` also blocks youtube.com in Chrome, so YouTube is only in the app.
- To turn the limit off, see the rollback lines at the end of `launcher/deploy.sh`.

## Math sets

When the limit is reached, the child can solve a grade 5 math set for extra minutes:

| Level | Tasks | Reward |
|---|---|---|
| Easy | 5 | +10 min |
| Medium | 10 | +20 min |
| Hard | 5 | +40 min |

- The set is picked at random from the chosen level.
- A hint costs `reward / tasks` minutes.
- Minutes are added only when every answer is correct. Correct answers turn green and lock; wrong ones turn red
  and can be fixed.
- `win.ogg` plays when the whole set is correct, `lose.ogg` when any answer is wrong.
- Earned minutes expire at midnight.

Content: `launcher/res/raw/masala.txt`, 100 sets (1-20 easy, 21-60 medium, 61-100 hard). The file is UTF-8 and
line-based:

```
# <id> <oson|orta|qiyin>      new set (easy, medium, hard)
? <text>                       new task (one line, at most 320 characters)
t <misol|masala|geo>           type: exercise, word problem, geometry
= <answer>                     the correct answer
~ <expression>                 how the answer is calculated: numbers (decimal point), + - * / ( )
u <unit>                       optional: sm, kg, so'm, soat...
f x,y x,y ... | l1;l2;...      optional, repeatable: a polygon (y up) with one label per edge (may be empty)
! <hint>                       1-3 sentences, at most 300 characters
// comment; empty lines are ignored
```

- Answers are one non-negative number: integer `123`, decimal `12,75`, fraction `7/4` or mixed number `1 3/4`, at
  most 15 characters. Answers are compared by value.
- `build.sh` checks every task:
  - the `=` answer equals the `~` expression, computed with exact fractions;
  - the answer can be typed on the on-screen keypad;
  - the hint does not give away the answer;
  - each figure label matches the length of its edge;
  - no two tasks have the same text.
- `java -cp launcher/out/test Check check FILE` checks another file in the same way.
- To add a set, append it with the next id and update the "expected 100" check in `launcher/test/Check.java`.
- Level samples: sets 1 (easy) and 61 (hard) in `launcher/test/masala-namuna.txt`.
- Reset today's bonus and the solved sets: `adb shell pm clear com.android.qorovul`, `adb shell pm clear uz.tv.home`,
  then `sh deploy.sh` again.

## Wallpapers

`launcher/fon/` is copied to `/sdcard/Pictures/Fon` on the TV. Each image may have a `.txt` file with the same name
holding its caption and credit. Sources and licenses of all images: `launcher/fonlar/MANBALAR.txt`.
