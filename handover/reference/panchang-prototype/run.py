"""Run: pip install astronomy-engine ; python run.py"""
import sys, os, datetime as dt, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from panchang import *
delhi = City("New Delhi", 28.6356, 77.2244, 5.5, 0)     # same coordinates Drik Panchang uses
mumbai = City("Mumbai", 19.0760, 72.8777, 5.5, 0)
for c, d in [(delhi,"2026-12-07"), (delhi,"2026-11-08"), (delhi,"2026-05-20"), (mumbai,"2026-12-07")]:
    print(json.dumps(panchang(c, dt.date.fromisoformat(d)), indent=1, ensure_ascii=False))
for y in (2026, 2027):
    for n, d in festivals(delhi, y): print(y, n, d)
