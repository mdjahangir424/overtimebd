# Shared drawing helpers + app screens, in a 360 x 740 "screen unit" coordinate space.
from xml.sax.saxutils import escape
FONT = "Noto Sans Bengali"
INK, MUTED, OUTLINE = "#111827", "#64748B", "#E2E8F0"
BG, SURF, PRIMARY, CONTAINER = "#F8FAFC", "#FFFFFF", "#2563EB", "#DBEAFE"
EMERALD, CORAL, GOLD, TEAL, ORANGE = "#10B981", "#F97316", "#D97706", "#0D9488", "#EA580C"
BNDIG = str.maketrans("0123456789", "০১২৩৪৫৬৭৮৯")

def bn(n):
    if isinstance(n, int):
        return f"{n:,}".translate(BNDIG)
    return str(n).translate(BNDIG)

def taka(n): return "৳ " + bn(n)

def T(x, y, s, size=12, w=400, fill=INK, anchor="start", extra=""):
    return (f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" font-weight="{w}" '
            f'fill="{fill}" text-anchor="{anchor}" {extra}>{escape(s)}</text>')

def R(x, y, w, h, r=0, fill="none", stroke=None, sw=1, extra=""):
    st = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}"{st} {extra}/>'

def C(cx, cy, r, fill="none", stroke=None, sw=1, extra=""):
    st = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"{st} {extra}/>'

def P(d, fill="none", stroke=None, sw=1.6, extra=""):
    st = f' stroke="{stroke}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round"' if stroke else ""
    return f'<path d="{d}" fill="{fill}"{st} {extra}/>'

def card(x, y, w, h, r=16, fill=SURF):
    return R(x, y, w, h, r, fill, OUTLINE, 1)

def defs():
    return f'''<defs>
  <linearGradient id="hero" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#0D47A1"/><stop offset=".5" stop-color="#1565C0"/><stop offset="1" stop-color="#2196F3"/>
  </linearGradient>
  <linearGradient id="btn" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#3B82F6"/><stop offset="1" stop-color="#2563EB"/></linearGradient>
</defs>'''

def status_bar(dark=False):
    c = INK
    return (T(20, 17, "9:41", 11, 700, c) + R(300, 8, 22, 10, 3, "none", c, 1) + R(302, 10, 15, 6, 1.5, c)
            + R(323, 11, 2, 4, 1, c) + P("M270 17 l4 -7 l4 7z", c) + P("M281 17 v-8", None, c, 1.4))

ICON = {
 "home": lambda cx, cy, c, f: P(f"M{cx-9} {cy+1} L{cx} {cy-8} L{cx+9} {cy+1} V{cy+9} H{cx+3} V{cy+3} H{cx-3} V{cy+9} H{cx-9}Z", c if f else "none", c, 1.6),
 "cal": lambda cx, cy, c, f: R(cx-9, cy-8, 18, 17, 3, c if f else "none", c, 1.6) + P(f"M{cx-9} {cy-2} H{cx+9}", None, "#FFFFFF" if f else c, 1.6) + P(f"M{cx-4} {cy-10} V{cy-6} M{cx+4} {cy-10} V{cy-6}", None, c, 1.6),
 "wallet": lambda cx, cy, c, f: R(cx-10, cy-7, 20, 16, 4, c if f else "none", c, 1.6) + C(cx+5, cy+1, 1.8, "#FFFFFF" if f else c),
 "chart": lambda cx, cy, c, f: R(cx-9, cy, 5, 9, 1.5, c, None) + R(cx-2.5, cy-8, 5, 17, 1.5, c, None) + R(cx+4, cy-4, 5, 13, 1.5, c, None),
 "user": lambda cx, cy, c, f: C(cx, cy-4, 4.5, c if f else "none", c, 1.6) + P(f"M{cx-9} {cy+9} C{cx-9} {cy+2} {cx+9} {cy+2} {cx+9} {cy+9}", c if f else "none", c, 1.6),
}

def bottom_nav(active):
    tabs = [("home", "হোম"), ("cal", "ক্যালেন্ডার"), ("wallet", "হিসাব"), ("chart", "রিপোর্ট"), ("user", "প্রোফাইল")]
    s = [R(0, 676, 360, 64, 0, SURF), P("M0 676.5 H360", None, OUTLINE, 1)]
    for i, (ic, label) in enumerate(tabs):
        cx = 36 + i * 72
        on = i == active
        if on:
            s.append(R(cx - 24, 684, 48, 28, 14, CONTAINER))
        s.append(ICON[ic](cx, 698, PRIMARY if on else MUTED, on))
        s.append(T(cx, 728, label, 9.5, 700 if on else 400, PRIMARY if on else MUTED, "middle"))
    return "".join(s)

def topbar(title, back=False, y=50):
    s = []
    x = 16
    if back:
        s.append(P("M26 40 L18 48 L26 56", None, INK, 2)); x = 40
    s.append(T(x, y + 6, title, 17, 700, INK))
    return "".join(s)

def screen(body, nav):
    return defs() + R(0, 0, 360, 740, 0, BG) + body + bottom_nav(nav) + status_bar()

# ------------------------------------------------------------------ screens
def quick_icon(kind, cx, cy, col):
    s = [C(cx, cy, 14, col)]
    w = "#FFFFFF"
    if kind == "ot":   s += [C(cx, cy, 6.5, "none", w, 1.6), P(f"M{cx} {cy-3.5} V{cy} L{cx+3} {cy+2}", None, w, 1.6)]
    if kind == "shop": s += [R(cx-5.5, cy-7, 11, 14, 2, "none", w, 1.6), P(f"M{cx-2.5} {cy-2.5} H{cx+2.5} M{cx-2.5} {cy+1} H{cx+2.5}", None, w, 1.5)]
    if kind == "calc": s += [R(cx-6, cy-7, 12, 14, 2.5, "none", w, 1.6), R(cx-3.2, cy-4.6, 6.4, 3, 0.8, w), C(cx-2.6, cy+1.5, 1, w), C(cx+2.6, cy+1.5, 1, w), C(cx-2.6, cy+4.3, 1, w), C(cx+2.6, cy+4.3, 1, w)]
    if kind == "lend": s += [P(f"M{cx-5} {cy+5} L{cx+5} {cy-5} M{cx-1} {cy-5} H{cx+5} V{cy+1}", None, w, 1.8)]
    if kind == "borrow": s += [P(f"M{cx+5} {cy-5} L{cx-5} {cy+5} M{cx+1} {cy+5} H{cx-5} V{cy-1}", None, w, 1.8)]
    if kind == "exp":  s += [P(f"M{cx-6} {cy} H{cx+6}", None, w, 2)]
    if kind == "inc":  s += [P(f"M{cx-6} {cy} H{cx+6} M{cx} {cy-6} V{cy+6}", None, w, 2)]
    return "".join(s)

SALARY_TOTAL = 20245
def dashboard():
    s = [T(16, 50, "আসসালামু আলাইকুম, ওয়েলকাম", 10.5, 400, MUTED), T(16, 71, "শ্রমিক", 19, 700, INK),
         C(328, 58, 17, CONTAINER), P("M322 62 h12 M324 62 v-5 a4 4 0 0 1 8 0 v5 M326.5 65.5 h3", None, PRIMARY, 1.6)]
    # hero card
    s += [R(16, 90, 328, 156, 26, "url(#hero)"), R(28, 102, 112, 20, 10, "#FFFFFF", None, 1, 'fill-opacity=".2"'),
          T(84, 116, "বকেয়া / আনুমানিক", 9.5, 700, "#FFFFFF", "middle"),
          T(30, 146, "আনুমানিক মাসিক বেতন", 11, 400, "#D6E4F5"), T(30, 181, taka(SALARY_TOTAL), 31, 700, "#FFFFFF"),
          T(30, 210, "পরিশোধিত / নিশ্চিত বেতন", 9.5, 400, "#D6E4F5"), T(30, 230, taka(0), 14, 700, "#FFFFFF"),
          T(330, 210, "আনুমানিক হাতে থাকা টাকা", 9.5, 400, "#D6E4F5", "end"), T(330, 230, taka(15200), 14, 700, "#FFFFFF", "end")]
    # quick actions
    s.append(T(16, 270, "দ্রুত হিসাব যোগ করুন", 13, 700))
    acts = [("ot", "ওভারটাইম", GOLD), ("shop", "দোকানের বাকি", PRIMARY), ("lend", "ধার দিন", TEAL),
            ("borrow", "ধার নিন", ORANGE), ("exp", "খরচ যোগ", CORAL), ("inc", "আয় যোগ", EMERALD)]
    for i, (k, lab, col) in enumerate(acts):
        x, y = 16 + (i % 3) * 112, 282 + (i // 3) * 70
        s += [card(x, y, 104, 62, 14), quick_icon(k, x + 52, y + 22, col), T(x + 52, y + 54, lab, 10, 700, INK, "middle")]
    # summary
    for x, t, v in ((16, "মোট ওভারটাইম", "৪৬ ঘণ্টা ৩০ মিনিট"), (184, "দোকানের বাকি", taka(2450))):
        s += [card(x, 428, 160, 56, 14), T(x + 12, 447, t, 9.5, 400, MUTED), T(x + 12, 470, v, 13.5, 700, INK)]
    # chart
    s += [T(16, 512, "মাসিক আর্থিক চিত্র", 13, 700), card(16, 524, 328, 142, 16)]
    bars = [("মোট আয়", 5000, EMERALD), ("ওভারটাইম আয়", 4185, GOLD), ("মোট খরচ", 12300, CORAL), ("দোকানের বাকি", 2450, PRIMARY)]
    for i, (lab, v, col) in enumerate(bars):
        cx = 57 + i * 82
        h = max(10, 78 * v / 12300)
        s += [R(cx - 19, 636 - h, 38, h, 8, col), T(cx, 630 - h, bn(v), 9, 700, INK, "middle"), T(cx, 654, lab, 8.6, 400, MUTED, "middle")]
    return screen("".join(s), 0)

def calendar():
    s = [topbar("ক্যালেন্ডার"), card(16, 72, 328, 44, 14), P("M44 88 L36 94 L44 100", None, MUTED, 2), P("M316 88 L324 94 L316 100", None, MUTED, 2),
         T(180, 100, "নভেম্বর ২০২৬", 14.5, 700, INK, "middle"), card(16, 128, 328, 312, 18)]
    names = ["রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ.", "শুক্র", "শনি"]
    colw = 328 / 7
    for c, n in enumerate(names):
        s.append(T(16 + colw * (c + .5), 156, n, 9.5, 700, MUTED if c != 5 else "#94A3B8", "middle"))
    absent, leave, sel = {10, 18}, {25}, 12
    for d in range(1, 31):
        r, c = (d - 1) // 7, (d - 1) % 7
        cx, cy = 16 + colw * (c + .5), 190 + r * 50
        if c == 5: f, t = "#E2E8F0", "#475569"
        elif d in absent: f, t = "#FEE2E2", "#991B1B"
        elif d in leave: f, t = "#DBEAFE", "#1E40AF"
        else: f, t = "#D1FAE5", "#065F46"
        s.append(C(cx, cy, 17, f, PRIMARY if d == sel else None, 2.2))
        s.append(T(cx, cy + 4.6, bn(d), 12, 700, t, "middle"))
    leg = [(28, 428, "#34D399", "উপস্থিত"), (108, 428, "#F87171", "অনুপস্থিত"), (196, 428, "#60A5FA", "ছুটি"),
           (252, 428, "#94A3B8", "সাপ্তাহিক ছুটি")]
    for x, y, col, lab in leg:
        s += [C(x, y - 3.5, 4, col), T(x + 9, y, lab, 9.5, 400, MUTED)]
    s += [card(16, 454, 328, 104, 18), T(30, 478, "১২ নভেম্বর ২০২৬", 11, 400, MUTED), R(250, 464, 82, 22, 11, "#D1FAE5"),
          T(291, 479.5, "উপস্থিত", 10, 700, "#065F46", "middle"), P("M30 492 H330", None, OUTLINE, 1),
          T(30, 514, "ওভারটাইম", 11, 400, INK), T(330, 514, "২ ঘণ্টা", 11, 700, INK, "end"),
          R(30, 524, 300, 26, 13, "url(#btn)"), T(180, 541.5, "ওভারটাইম যোগ করুন", 11, 700, "#FFFFFF", "middle")]
    stats = [("উপস্থিত", 23, "#065F46", "#D1FAE5"), ("অনুপস্থিত", 2, "#991B1B", "#FEE2E2"), ("ছুটি", 1, "#1E40AF", "#DBEAFE"), ("সাপ্তাহিক ছুটি", 4, "#475569", "#E2E8F0")]
    for i, (lab, n, tc, bg) in enumerate(stats):
        x = 16 + i * 84
        s += [R(x, 572, 76, 62, 14, bg), T(x + 38, 600, bn(n), 19, 700, tc, "middle"), T(x + 38, 622, lab, 8.8, 700, tc, "middle")]
    return screen("".join(s), 1)

def overtime():
    s = [topbar("ওভারটাইম হিসাব", True), R(16, 76, 328, 62, 16, CONTAINER),
         T(30, 98, "শ্রম আইন সূত্র: (মূল বেতন + মহার্ঘ/অন্তর্বর্তী", 9.6, 400, "#1E3A8A"),
         T(30, 114, "ভাতা) ÷ ২০৮ × ২", 9.6, 400, "#1E3A8A"), T(30, 130, "ঘণ্টাপ্রতি ওটি হার: ৳ ৯০", 10.5, 700, "#1E3A8A")]
    for x, t, v, col in ((16, "মোট ওভারটাইম", "৪৬ ঘণ্টা ৩০ মিনিট", GOLD), (184, "ওভারটাইম আয়", taka(4185), EMERALD)):
        s += [card(x, 152, 160, 74, 16), R(x + 12, 164, 28, 4, 2, col), T(x + 12, 188, t, 9.8, 400, MUTED), T(x + 12, 214, v, 14.5, 700, INK)]
    s += [T(16, 252, "ওভারটাইমের তালিকা", 13, 700)]
    rows = [("২৮ নভেম্বর ২০২৬", "২ ঘণ্টা", 180), ("২৬ নভেম্বর ২০২৬", "৩ ঘণ্টা", 270), ("২৪ নভেম্বর ২০২৬", "২ ঘণ্টা ৩০ মিনিট", 225), ("২২ নভেম্বর ২০২৬", "২ ঘণ্টা", 180), ("২০ নভেম্বর ২০২৬", "৩ ঘণ্টা", 270)]
    for i, (d, h, a) in enumerate(rows):
        y = 264 + i * 62
        s += [card(16, y, 328, 54, 14), C(42, y + 27, 15, "#FEF3C7"), C(42, y + 27, 6, "none", GOLD, 1.5), P(f"M42 {y+23.5} V{y+27} L44.5 {y+29}", None, GOLD, 1.5),
              T(66, y + 23, d, 11, 700, INK), T(66, y + 40, h, 10, 400, MUTED), T(328, y + 33, taka(a), 12.5, 700, EMERALD, "end")]
    s += [R(16, 582, 328, 44, 22, "url(#btn)"), T(180, 609, "+  ওভারটাইম যোগ করুন", 12.5, 700, "#FFFFFF", "middle"),
          T(180, 650, "তথ্যমূলক সতর্কতা: এই অ্যাপ কোনো সরকারি বা আইনি", 8.8, 400, MUTED, "middle"),
          T(180, 663, "কর্তৃপক্ষের সিদ্ধান্ত প্রদান করে না।", 8.8, 400, MUTED, "middle")]
    return screen("".join(s), 2)

def salary():
    s = [topbar("মাসিক বেতন ক্যালকুলেটর", True)]
    s += [R(16, 76, 328, 100, 26, "url(#hero)"), T(32, 104, "আনুমানিক নিট বেতন", 11, 400, "#D6E4F5"),
          T(32, 148, taka(SALARY_TOTAL), 34, 700, "#FFFFFF"), R(250, 90, 80, 22, 11, "#FFFFFF", None, 1, 'fill-opacity=".2"'),
          T(290, 105, "নভেম্বর ২০২৬", 9.5, 700, "#FFFFFF", "middle")]
    s += [card(16, 190, 328, 326, 20), T(30, 216, "স্বয়ংক্রিয় বেতন হিসাব", 12.5, 700, INK)]
    rows = [("মূল বেতন (Basic)", 8000, INK), ("বাড়ি ভাড়া ভাতা", 4000, INK), ("চিকিৎসা + যাতায়াত + খাদ্য", 2450, INK),
            ("অন্যান্য / মহার্ঘ ভাতা", 1360, INK), ("ওভারটাইম (৪৬ ঘণ্টা ৩০ মিনিট)", 4185, GOLD), ("বোনাস (+)", 500, EMERALD), ("কর্তন (-)", -250, "#DC2626")]
    for i, (lab, v, col) in enumerate(rows):
        y = 244 + i * 41
        s += [T(30, y + 6, lab, 11, 400, MUTED if col == INK else col), T(330, y + 6, ("- " if v < 0 else "") + taka(abs(v)), 12, 700, col, "end"),
              (P(f"M30 {y+20} H330", None, "#EEF2F7", 1) if i < len(rows) - 1 else "")]
    s += [R(30, 506 - 0, 300, 0.1, 0, "none")]
    s += [R(16, 536, 328, 52, 18, CONTAINER), T(32, 567, "প্রাপ্ত টাকা", 11, 400, "#1E3A8A"), T(328, 568, taka(SALARY_TOTAL), 15, 700, "#1E3A8A", "end"),
          T(16, 616, "বেতন পরিশোধের অবস্থা", 12, 700, INK), R(16, 628, 100, 32, 16, "#FFEDD5", ORANGE, 1.5), T(66, 649, "বকেয়া", 11.5, 700, "#9A3412", "middle"),
          R(126, 628, 110, 32, 16, SURF, OUTLINE, 1.2), T(181, 649, "পরিশোধিত", 11.5, 700, MUTED, "middle")]
    return screen("".join(s), 2)

def hisab():
    s = [T(16, 54, "হিসাব খাতা", 19, 700, INK), T(16, 74, "বেতন, ওভারটাইম, দোকান বাকি ও ধার-দেনা পরিচালনা করুন", 9.6, 400, MUTED)]
    tiles = [("ot", "ওভারটাইম হিসাব", "৪৬ ঘণ্টা ৩০ মিনিট", GOLD), ("calc", "মাসিক বেতন ক্যালকুলেটর", taka(SALARY_TOTAL), PRIMARY),
             ("shop", "দোকানের বাকি খাতা", taka(2450), "#4F46E5"), ("lend", "ধার দিয়েছি (পাওনা)", taka(5000), TEAL),
             ("borrow", "ধার নিয়েছি (দেনা)", taka(2000), ORANGE), ("inc", "ব্যক্তিগত আয় ও খরচ", taka(5000), EMERALD)]
    for i, (k, lab, v, col) in enumerate(tiles):
        x, y = 16 + (i % 2) * 168, 92 + (i // 2) * 98
        s += [card(x, y, 160, 90, 18), quick_icon(k, x + 28, y + 28, col), T(x + 14, y + 61, lab, 9.8, 700, INK), T(x + 14, y + 79, v, 11.5, 700, col)]
    s += [T(16, 400, "দোকানের বাকি", 13, 700), T(344, 400, "মোট " + taka(2450), 11, 700, PRIMARY, "end")]
    rows = [("রহমান স্টোর", "১২ নভেম্বর ২০২৬", 1200), ("মা ফার্মেসি", "১৮ নভেম্বর ২০২৬", 850), ("পাড়ার মুদি দোকান", "২৫ নভেম্বর ২০২৬", 400)]
    for i, (n, d, a) in enumerate(rows):
        y = 412 + i * 64
        s += [card(16, y, 328, 56, 16), C(44, y + 28, 16, CONTAINER), T(44, y + 33, n[0], 13, 700, PRIMARY, "middle"),
              T(70, y + 25, n, 11.5, 700, INK), T(70, y + 42, d, 9.6, 400, MUTED), T(330, y + 34, taka(a), 12.5, 700, "#DC2626", "end")]
    s += [R(16, 612, 328, 44, 22, "url(#btn)"), T(180, 639, "+  দোকানের বাকি যোগ করুন", 12.5, 700, "#FFFFFF", "middle")]
    return screen("".join(s), 2)

def reports():
    s = [topbar("রিপোর্ট ও পিডিএফ"), card(16, 72, 328, 44, 14), P("M44 88 L36 94 L44 100", None, MUTED, 2), P("M316 88 L324 94 L316 100", None, MUTED, 2),
         T(180, 100, "নভেম্বর ২০২৬", 14.5, 700, INK, "middle")]
    s += [T(16, 142, "মাসিক আর্থিক চিত্র", 13, 700), card(16, 154, 328, 190, 18)]
    bars = [("মোট আয়", 5000, EMERALD), ("ওভারটাইম আয়", 4185, GOLD), ("মোট খরচ", 12300, CORAL), ("দোকানের বাকি", 2450, PRIMARY)]
    for i, (lab, v, col) in enumerate(bars):
        cx = 57 + i * 82
        h = max(12, 112 * v / 12300)
        s += [R(cx - 20, 308 - h, 40, h, 9, col), T(cx, 301 - h, bn(v), 9.5, 700, INK, "middle"), T(cx, 330, lab, 8.8, 400, MUTED, "middle")]
    s += [R(16, 366, 328, 50, 25, "url(#btn)"), T(180, 396, "পিডিএফ তৈরি করুন", 13.5, 700, "#FFFFFF", "middle"),
          R(16, 428, 160, 42, 21, SURF, PRIMARY, 1.6), T(96, 454, "শেয়ার করুন", 12, 700, PRIMARY, "middle"),
          R(184, 428, 160, 42, 21, SURF, PRIMARY, 1.6), T(264, 454, "সেভ করুন", 12, 700, PRIMARY, "middle")]
    s += [card(16, 490, 328, 150, 18), T(30, 516, "ডেটা ব্যাকআপ", 12.5, 700, INK),
          R(30, 530, 300, 44, 14, "#F1F5F9"), C(54, 552, 12, CONTAINER), P("M54 558 V546 M49 551 L54 546 L59 551", None, PRIMARY, 1.8),
          T(76, 556, "সম্পূর্ণ ব্যাকআপ (JSON)", 11.5, 700, INK),
          R(30, 582, 300, 44, 14, "#F1F5F9"), C(54, 604, 12, "#D1FAE5"), P("M54 598 V610 M49 605 L54 610 L59 605", None, EMERALD, 1.8),
          T(76, 608, "পুনরুদ্ধার (Restore)", 11.5, 700, INK)]
    return screen("".join(s), 3)

SCREENS = {"dashboard": dashboard, "calendar": calendar, "overtime": overtime, "salary": salary, "hisab": hisab, "reports": reports}
