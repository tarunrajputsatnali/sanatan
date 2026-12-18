"""Compare Astronomy Engine + formula Lahiri against Swiss Ephemeris (Moshier, Lahiri) over 2000-2050."""
import sys, random; sys.path.insert(0, "/tmp/proto/src")
import swisseph as swe, astronomy as ae
from panchang import *
swe.set_sid_mode(swe.SIDM_LAHIRI)
random.seed(1)
dmoon=[];dsun=[];dayan=[]
for _ in range(3000):
    y=random.randint(2000,2050); t=ae.Time.Make(y,random.randint(1,12),random.randint(1,28),random.randint(0,23),0,0)
    jd=t.ut+2451545.0
    fl=swe.FLG_MOSEPH|swe.FLG_SIDEREAL
    m=swe.calc_ut(jd,swe.MOON,fl)[0][0]; s=swe.calc_ut(jd,swe.SUN,fl)[0][0]
    d1=((sid(moon_lon(t),t)-m+180)%360-180)*3600; d2=((sid(sun_lon(t),t)-s+180)%360-180)*3600
    dmoon.append(d1); dsun.append(d2)
import statistics as st
for n,a in (("Moon sidereal",dmoon),("Sun sidereal",dsun)):
    print(f"{n}: mean {st.mean(a):+.1f}\" max abs {max(map(abs,a)):.1f}\"")
