"""Sanatan offline Panchang prototype.
Engine: Astronomy Engine (MIT) - same API exists in Kotlin/JVM for Android.
No network, no data files. Lahiri ayanamsa computed from a closed formula.
"""
import math, datetime as dt
import astronomy as ae

TITHI = ["Pratipada","Dwitiya","Tritiya","Chaturthi","Panchami","Shashthi","Saptami","Ashtami",
         "Navami","Dashami","Ekadashi","Dwadashi","Trayodashi","Chaturdashi","Purnima"]
NAKSHATRA = ["Ashwini","Bharani","Krittika","Rohini","Mrigashirsha","Ardra","Punarvasu","Pushya",
  "Ashlesha","Magha","Purva Phalguni","Uttara Phalguni","Hasta","Chitra","Swati","Vishakha",
  "Anuradha","Jyeshtha","Mula","Purva Ashadha","Uttara Ashadha","Shravana","Dhanishta",
  "Shatabhisha","Purva Bhadrapada","Uttara Bhadrapada","Revati"]
YOGA = ["Vishkambha","Priti","Ayushman","Saubhagya","Shobhana","Atiganda","Sukarma","Dhriti",
  "Shula","Ganda","Vriddhi","Dhruva","Vyaghata","Harshana","Vajra","Siddhi","Vyatipata",
  "Variyana","Parigha","Shiva","Siddha","Sadhya","Shubha","Shukla","Brahma","Indra","Vaidhriti"]
KARANA_MOV = ["Bava","Balava","Kaulava","Taitila","Garaja","Vanija","Vishti"]
MONTHS = ["Chaitra","Vaishakha","Jyeshtha","Ashadha","Shravana","Bhadrapada","Ashvin",
          "Kartika","Margashirsha","Pausha","Magha","Phalguna"]
VARA = ["Somavara","Mangalavara","Budhavara","Guruvara","Shukravara","Shanivara","Ravivara"]  # Python weekday 0=Mon
RAHU_SEG = {0:2, 1:7, 2:5, 3:6, 4:4, 5:3, 6:8}  # 1-based eighth of daytime, by Python weekday

# ---------- astronomy ----------
def T(t):   # julian centuries TT from J2000
    return t.tt / 36525.0

def ayanamsa(t):
    """Lahiri (Chitrapaksha) ayanamsa, mean, degrees. Value at J2000 + IAU2006 general precession."""
    c = T(t)
    return 23.857092 + (5028.796195*c + 1.1054348*c*c) / 3600.0  # calibrated constant, see report

def sun_lon(t):   # apparent tropical, true ecliptic of date
    return ae.SunPosition(t).elon

def moon_lon(t):  # geocentric, true ecliptic of date
    return ae.EclipticGeoMoon(t).lon

def nutation_lon(t):
    """Nutation in longitude, degrees (Meeus ch.22 short series, ~0.5 arcsec)."""
    c = T(t)
    om = math.radians(125.04452 - 1934.136261*c)
    L  = math.radians(280.4665 + 36000.7698*c)
    Lm = math.radians(218.3165 + 481267.8813*c)
    return (-17.20*math.sin(om) - 1.32*math.sin(2*L) - 0.23*math.sin(2*Lm) + 0.21*math.sin(2*om)) / 3600.0

def sid(lon, t): return (lon - nutation_lon(t) - ayanamsa(t)) % 360.0
def elong(t):    return (moon_lon(t) - sun_lon(t)) % 360.0
def nak_arc(t):  return sid(moon_lon(t), t)
def yoga_arc(t): return (sid(moon_lon(t), t) + sid(sun_lon(t), t)) % 360.0

def find_next_boundary(f, t, step, speed_deg_day):
    """Time after t when f() reaches the next multiple of `step` degrees. Newton-style on angle."""
    v = f(t); target = (math.floor(v/step)+1)*step
    for _ in range(30):
        d = ((target - f(t) + 180) % 360) - 180
        if abs(d) < 1e-7: break
        t = t.AddDays(d / speed_deg_day)
    return t

# ---------- local time helpers ----------
class City:
    def __init__(self, name, lat, lon, tz_hours, elev=0):
        self.name, self.lat, self.lon, self.tz, self.elev = name, lat, lon, tz_hours, elev
        self.obs = ae.Observer(lat, lon, elev)
    def local(self, t):
        return (t.Utc() + dt.timedelta(hours=self.tz)).replace(tzinfo=None)
    def t_from_local(self, d):  # naive local datetime -> Time
        u = d - dt.timedelta(hours=self.tz)
        return ae.Time.Make(u.year,u.month,u.day,u.hour,u.minute,u.second+u.microsecond/1e6)

def rise(city, t, set_=False, body=ae.Body.Sun):
    r = ae.SearchRiseSet(body, city.obs, ae.Direction.Set if set_ else ae.Direction.Rise, t, 2)
    return r

def fmt(city, t):  # round to nearest minute
    return (city.local(t) + dt.timedelta(seconds=30)).strftime("%d %b %H:%M")

# ---------- panchang for a civil day ----------
def panchang(city, date):
    midnight = city.t_from_local(dt.datetime(date.year,date.month,date.day))
    sr = rise(city, midnight); ss = rise(city, sr, set_=True)
    sr2 = rise(city, ss)                    # next sunrise
    day = ss.ut - sr.ut; night = sr2.ut - ss.ut
    # tithi
    e = elong(sr); ti = int(e//12)          # 0..29
    t_end = find_next_boundary(elong, sr, 12, 12.19)
    paksha = "Shukla" if ti < 15 else "Krishna"
    tname = TITHI[ti % 15] if ti != 29 else "Amavasya"
    n = nak_arc(sr); ni = int(n // (360/27))
    n_end = find_next_boundary(nak_arc, sr, 360/27, 13.18)
    y = yoga_arc(sr); yi = int(y // (360/27))
    y_end = find_next_boundary(yoga_arc, sr, 360/27, 14.17)
    k = int(e//6)                           # 0..59
    if k == 0: kname = "Kimstughna"
    elif k >= 57: kname = ["Shakuni","Chatushpada","Naga"][k-57]
    else: kname = KARANA_MOV[(k-1) % 7]
    k_end = find_next_boundary(elong, sr, 6, 12.19)
    wd = date.weekday()
    seg = RAHU_SEG[wd]
    rk0 = sr.AddDays(day*(seg-1)/8); rk1 = sr.AddDays(day*seg/8)
    ab0 = sr.AddDays(day*7/15); ab1 = sr.AddDays(day*8/15)
    prev_ss = rise(city, sr.AddDays(-1), set_=True)
    pnight = sr.ut - prev_ss.ut
    bm0 = sr.AddDays(-pnight*2/15); bm1 = sr.AddDays(-pnight/15)
    mname, adhik = lunar_month(sr)
    # North Indian (Purnimanta): month ends on Purnima, so in Krishna paksha it is the next amanta month
    pname = MONTHS[(MONTHS.index(mname)+1) % 12] if paksha == "Krishna" else mname
    return dict(city=city.name, date=date.isoformat(), vara=VARA[wd],
        sunrise=fmt(city,sr), sunset=fmt(city,ss),
        tithi=f"{paksha} {tname} upto {fmt(city,t_end)}",
        nakshatra=f"{NAKSHATRA[ni]} upto {fmt(city,n_end)}",
        yoga=f"{YOGA[yi]} upto {fmt(city,y_end)}",
        karana=f"{kname} upto {fmt(city,k_end)}",
        paksha=paksha,
        month=("Adhika " if adhik else "")+pname+" (Purnimanta)",
        amanta_month=("Adhika " if adhik else "")+mname,
        rahu_kaal=f"{fmt(city,rk0)[-5:]}-{fmt(city,rk1)[-5:]}",
        abhijit=f"{fmt(city,ab0)[-5:]}-{fmt(city,ab1)[-5:]}" + (" (Wed: not observed)" if wd==2 else ""),
        brahma_muhurta=f"{fmt(city,bm0)[-5:]}-{fmt(city,bm1)[-5:]}")

# ---------- lunar month ----------
def new_moon_before(t):
    return ae.SearchMoonPhase(0, t.AddDays(-30), 30.0) if True else None

def prev_new_moon(t):
    nm = ae.SearchMoonPhase(0, t.AddDays(-31), 31.0)
    # want the last new moon <= t
    while True:
        nxt = ae.SearchMoonPhase(0, nm.AddDays(1), 31.0)
        if nxt.ut > t.ut: return nm
        nm = nxt

def lunar_month(t):
    """Amanta month containing t. Name from sidereal sun sign at the starting new moon; adhik if no sankranti."""
    nm0 = prev_new_moon(t); nm1 = ae.SearchMoonPhase(0, nm0.AddDays(1), 31.0)
    r0 = int(sid(sun_lon(nm0), nm0)//30); r1 = int(sid(sun_lon(nm1), nm1)//30)
    return MONTHS[(r0+1) % 12], r0 == r1

# ---------- festivals (rule = month, tithi index 1..30, kala) ----------
def kala_time(city, date, kala):
    midnight = city.t_from_local(dt.datetime(date.year,date.month,date.day))
    sr = rise(city, midnight); ss = rise(city, sr, set_=True); sr2 = rise(city, ss)
    day = ss.ut - sr.ut; night = sr2.ut - ss.ut
    return {"sunrise": sr, "madhyahna": sr.AddDays(day*0.5),  # mid of 3rd fifth ~ noon
            "aparahna": sr.AddDays(day*0.7), "pradosh": ss.AddDays(night*0.05),
            "nishita": ss.AddDays(night*0.5)}[kala]

def tithi_at(t): return int(elong(t)//12) + 1   # 1..30

def find_festival(city, year, month, tithi, kala):
    d = dt.date(year,1,1)
    while d.year == year:
        t = kala_time(city, d, kala)
        ta = tithi_at(t)
        # tithi prevails at the kala, or was skipped over (kshaya at that kala): take this day
        if ta == tithi or (ta == tithi % 30 + 1 and tithi_at(kala_time(city, d - dt.timedelta(days=1), kala)) == (tithi - 2) % 30 + 1):
            m, adh = lunar_month(t)
            if m == month and not adh: return d
        d += dt.timedelta(days=1)

def makar_sankranti(city, year):
    t = city.t_from_local(dt.datetime(year,1,10))
    f = lambda x: sid(sun_lon(x), x)
    while not (269 < f(t) < 270): t = t.AddDays(0.5) if f(t) < 269 or f(t) > 300 else t.AddDays(0.02)
    tt = find_next_boundary(f, t, 30, 1.0185)
    local = city.local(tt); d = local.date()
    ss = rise(city, city.t_from_local(dt.datetime(d.year,d.month,d.day)), set_=True)
    if tt.ut > ss.ut: d += dt.timedelta(days=1)
    return d, local

def is_bhadra(t):            # Vishti karana in force
    k = int(elong(t)//6)
    return 0 < k < 57 and (k-1) % 7 == 6

def bhadra_shift(city, d, kala, tithi):
    """Purnima festivals avoid Bhadra: if Bhadra covers the kala on day d and the tithi
    is still running at next sunrise, observe on the next day."""
    if d and is_bhadra(kala_time(city, d, kala)):
        nxt = d + dt.timedelta(days=1)
        if tithi_at(kala_time(city, nxt, "sunrise")) == tithi: return nxt
    return d

FESTIVALS = [  # (name, amanta month, tithi 1..30, kala, day offset)
 ("Maha Shivaratri", "Magha", 29, "nishita", 0),
 ("Holika Dahan", "Phalguna", 15, "pradosh", 0),
 ("Holi (Dhulandi)", "Phalguna", 15, "pradosh", 1),
 ("Ram Navami", "Chaitra", 9, "madhyahna", 0),
 ("Raksha Bandhan", "Shravana", 15, "aparahna", 0),
 ("Krishna Janmashtami", "Shravana", 23, "nishita", 0),
 ("Ganesh Chaturthi", "Bhadrapada", 4, "madhyahna", 0),
 ("Vijayadashami", "Ashvin", 10, "aparahna", 0),
 ("Diwali (Lakshmi Puja)", "Ashvin", 30, "pradosh", 0),
]

def festivals(city, year):
    out = [("Makar Sankranti", makar_sankranti(city, year)[0])]
    for name, m, ti, k, off in FESTIVALS:
        d = find_festival(city, year, m, ti, k)
        if ti == 15: d = bhadra_shift(city, d, k, ti)
        out.append((name, d + dt.timedelta(days=off) if d else None))
    return out
