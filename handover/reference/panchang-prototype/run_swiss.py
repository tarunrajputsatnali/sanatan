"""Same rules, but planet positions from Swiss Ephemeris (Moshier mode, no data files, Lahiri).
pip install pyswisseph  (AGPL)"""
import sys, os, datetime as dt, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import swisseph as swe
import panchang as P
swe.set_sid_mode(swe.SIDM_LAHIRI)
JD = lambda t: t.ut + 2451545.0
P.sun_lon  = lambda t: swe.calc_ut(JD(t), swe.SUN,  swe.FLG_MOSEPH)[0][0]
P.moon_lon = lambda t: swe.calc_ut(JD(t), swe.MOON, swe.FLG_MOSEPH)[0][0]
P.nak_arc  = lambda t: swe.calc_ut(JD(t), swe.MOON, swe.FLG_MOSEPH|swe.FLG_SIDEREAL)[0][0]
_ss = lambda t: swe.calc_ut(JD(t), swe.SUN, swe.FLG_MOSEPH|swe.FLG_SIDEREAL)[0][0]
P.yoga_arc = lambda t: (P.nak_arc(t) + _ss(t)) % 360
P.sid = lambda lon, t: _ss(t) if abs(((lon - P.sun_lon(t)) + 180) % 360 - 180) < 1e-9 else (lon - swe.get_ayanamsa_ut(JD(t))) % 360
delhi = P.City("New Delhi", 28.6356, 77.2244, 5.5, 0)
print(json.dumps(P.panchang(delhi, dt.date(2026,12,7)), indent=1))
for y in (2026, 2027):
    for n, d in P.festivals(delhi, y): print(y, n, d)
