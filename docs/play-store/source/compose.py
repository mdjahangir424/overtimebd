import ui, subprocess, base64, os
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, 'out'); os.makedirs(OUT, exist_ok=True)  # raw SVG/PNG; flatten alpha before upload
ICON_B64 = base64.b64encode(open(os.path.join(HERE, '..', 'app-icon-512.png'),'rb').read()).decode()
FONT = ui.FONT

BG_DEFS = '''<defs>
 <linearGradient id="bgmain" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4B8DFF"/><stop offset=".5" stop-color="#2563EB"/><stop offset="1" stop-color="#1B3FA8"/></linearGradient>
 <radialGradient id="glow" cx=".2" cy=".05" r=".9"><stop offset="0" stop-color="#fff" stop-opacity=".28"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>
 <linearGradient id="bezel" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#1F2937"/><stop offset="1" stop-color="#0B1220"/></linearGradient>
 <filter id="shadow" x="-20%" y="-10%" width="140%" height="130%"><feGaussianBlur in="SourceAlpha" stdDeviation="22"/><feOffset dy="26"/><feComponentTransfer><feFuncA type="linear" slope=".38"/></feComponentTransfer><feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge></filter>
</defs>'''

def t(x, y, s, size, w, fill, anchor="middle", op=1):
    from xml.sax.saxutils import escape
    return f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" font-weight="{w}" fill="{fill}" text-anchor="{anchor}" fill-opacity="{op}">{escape(s)}</text>'

def phone(screen_svg, x, y, sc, bez=14, clip_h=None):
    """Phone whose screen is 360x740 units drawn at scale sc, top-left at (x,y). clip_h crops the bottom."""
    sw, sh = 360 * sc, 740 * sc
    pw, ph = sw + 2 * bez, sh + 2 * bez
    rr, sr = 64 * sc / 2.0, 52 * sc / 2.0
    cid = f"scr{int(x)}{int(y)}"
    body = (f'<g filter="url(#shadow)"><rect x="{x}" y="{y}" width="{pw}" height="{ph}" rx="{rr}" fill="url(#bezel)"/></g>'
            f'<clipPath id="{cid}"><rect x="{x+bez}" y="{y+bez}" width="{sw}" height="{sh}" rx="{sr}"/></clipPath>'
            f'<g clip-path="url(#{cid})"><g transform="translate({x+bez} {y+bez}) scale({sc})">{screen_svg}</g></g>'
            f'<circle cx="{x+pw/2}" cy="{y+bez+13*sc}" r="{5.2*sc}" fill="#0B1220"/>')
    return body, pw, ph

SHOTS = [
 ("dashboard", "এক নজরে আপনার সব হিসাব", "বেতন, ওভারটাইম, বাকি ও ধার — একসাথে"),
 ("calendar",  "প্রতিদিনের হাজিরা সহজে লিখুন", "উপস্থিত, অনুপস্থিত, ছুটি — ক্যালেন্ডারে দেখুন"),
 ("overtime",  "ওভারটাইমের টাকা নিজেই হিসাব হয়", "ঘণ্টা লিখুন, আয় দেখে নিন"),
 ("salary",    "মাসের বেতন এক নজরে", "মূল বেতন, ভাতা, ওভারটাইম ও কর্তনসহ"),
 ("hisab",     "দোকানের বাকি ও ধার-দেনা", "কার কাছে কত পাবেন, কাকে কত দেবেন"),
 ("reports",   "রিপোর্ট, পিডিএফ ও ব্যাকআপ", "এক ক্লিকে পিডিএফ, নিরাপদ ব্যাকআপ"),
]

def shot(i, name, head, sub):
    W, H = 1080, 1920
    sc = 2.0
    ph_, pw_ = None, None
    body, pw, ph = phone(ui.SCREENS[name](), (W - (360*sc + 28)) / 2, 372, sc)
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
{BG_DEFS}
<rect width="{W}" height="{H}" fill="url(#bgmain)"/><rect width="{W}" height="{H}" fill="url(#glow)"/>
<circle cx="980" cy="1640" r="330" fill="#fff" fill-opacity=".06"/><circle cx="90" cy="1200" r="190" fill="#fff" fill-opacity=".05"/>
<clipPath id="ic1"><rect x="60" y="62" width="64" height="64" rx="15"/></clipPath><image x="60" y="62" width="64" height="64" clip-path="url(#ic1)" xlink:href="data:image/png;base64,{ICON_B64}"/>
{t(142, 108, "Overtime BD", 38, 700, "#FFFFFF", "start")}
{t(W/2, 236, head, 70, 700, "#FFFFFF")}
{t(W/2, 306, sub, 36, 400, "#DCE9FF")}
{body}
</svg>'''
    p = f"{OUT}/screenshot_{i:02d}_{name}"
    open(p + ".svg", "w").write(svg)
    subprocess.run(["rsvg-convert", p + ".svg", "-o", p + ".png"], check=True)
    return p + ".png"

def feature():
    W, H = 1024, 500
    sc = 0.98
    body, pw, ph = phone(ui.SCREENS["dashboard"](), 640, 56, sc, bez=10)
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
{BG_DEFS}
<clipPath id="all"><rect width="{W}" height="{H}"/></clipPath>
<g clip-path="url(#all)">
<rect width="{W}" height="{H}" fill="url(#bgmain)"/><rect width="{W}" height="{H}" fill="url(#glow)"/>
<circle cx="900" cy="470" r="260" fill="#fff" fill-opacity=".07"/><circle cx="40" cy="480" r="150" fill="#fff" fill-opacity=".05"/>
<clipPath id="ic2"><rect x="64" y="96" width="112" height="112" rx="26"/></clipPath><image x="64" y="96" width="112" height="112" clip-path="url(#ic2)" xlink:href="data:image/png;base64,{ICON_B64}"/>
{t(204, 170, "Overtime BD", 58, 700, "#FFFFFF", "start")}
{t(64, 276, "আপনার কাজ, আপনার সাথী", 36, 400, "#DCE9FF", "start")}
{t(64, 352, "বেতন  •  ওভারটাইম  •  দোকানের বাকি  •  ধার-দেনা", 25, 700, "#FFFFFF", "start")}
{t(64, 392, "গার্মেন্টস শ্রমিকদের জন্য সহজ বাংলা হিসাব খাতা", 22, 400, "#DCE9FF", "start")}
{body}
</g></svg>'''
    open(f"{OUT}/feature_graphic.svg", "w").write(svg)
    subprocess.run(["rsvg-convert", f"{OUT}/feature_graphic.svg", "-o", f"{OUT}/feature_graphic.png"], check=True)

for i, (n, h, s) in enumerate(SHOTS, 1): shot(i, n, h, s)
feature()
print(sorted(os.listdir(OUT)))
