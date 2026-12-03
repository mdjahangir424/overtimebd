# Google Play Store listing assets

| File | Play Console field | Size |
| --- | --- | --- |
| `app-icon-512.png` | App icon | 512 x 512 |
| `feature_graphic.png` | Feature graphic | 1024 x 500 |
| `screenshots/screenshot_01..06_*.png` | Phone screenshots (min 2, max 8) | 1080 x 1920 |

All PNGs are 24-bit sRGB without transparency, as Play Console requires.

## Screenshot order

1. Dashboard (`dashboard`) - everything at a glance
2. Attendance calendar (`calendar`)
3. Overtime (`overtime`)
4. Monthly salary calculator (`salary`)
5. Hisab Khata, shop credit and loans (`hisab`)
6. Reports, PDF and backup (`reports`)

## Important

- The phone screens are **illustrations drawn from the app's real layouts, labels and colours**
  (see `app/src/main/java/.../ui`), filled with **sample data**. They are not device captures.
  Play policy expects screenshots to represent the app accurately, so before publishing consider
  replacing them with real captures from a device or emulator (use the same captions and frame
  if you like: edit `source/compose.py`).
- If the UI changes, update `source/ui.py` and re-run `python3 source/compose.py`
  (needs `rsvg-convert`, ImageMagick `convert`, and the app's Noto Sans Bengali font installed).
- Tablet (7"/10") screenshots are optional and not included.

## Suggested listing text (Bangla)

**Short description (max 80):** বেতন, ওভারটাইম, দোকানের বাকি ও ধার-দেনার সহজ হিসাব খাতা

**Full description:**
Overtime BD গার্মেন্টস শ্রমিকদের জন্য সহজ বাংলা হিসাব খাতা।

- মাসিক বেতন ক্যালকুলেটর: মূল বেতন, ভাতা, ওভারটাইম, বোনাস ও কর্তনসহ
- ওভারটাইম হিসাব: ঘণ্টা লিখুন, আয় দেখুন
- হাজিরা ক্যালেন্ডার: উপস্থিত, অনুপস্থিত, ছুটি
- দোকানের বাকি ও ধার-দেনার খাতা
- ব্যক্তিগত আয়-খরচ
- রিপোর্ট ও পিডিএফ, ব্যাকআপ ও পুনরুদ্ধার
- রিমাইন্ডার, অ্যাপ লক, বাংলা ও ইংরেজি ভাষা

তথ্যমূলক সতর্কতা: এই অ্যাপ কোনো সরকারি বা আইনি কর্তৃপক্ষের সিদ্ধান্ত প্রদান করে না।
