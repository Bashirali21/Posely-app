#!/usr/bin/env python3
"""Rebuilds remote_config/for_you.json from the review board decisions (review/decisions.json):
ticked images lead in tick order (pin 1,2,3...), undecided stay, 'change' ones are swapped for their regenerated (z) version, removed ones are gone."""
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
FY = HERE.parents[1] / "remote_config" / "for_you.json"
THUMBS = HERE.parent / "template_thumbs" / "trending"
d = json.loads((HERE / "review" / "decisions.json").read_text())
fy = json.loads(FY.read_text())
old = {i["id"]: i for i in fy["items"]}
rm, ok, no = set(d["rm"]), d["ok"], d["no"]
out, used = [], set()


def z_of(fid):
    s = fid[3:].rsplit("_", 2)
    return f"fy_{s[0]}_{s[1]}z_{s[2]}"


for pos, fid in enumerate(ok, 1):
    item = dict(old[fid]); item["pin"] = pos
    out.append(item); used.add(fid)
missing = []
for it in fy["items"]:
    fid = it["id"]
    if fid in used or fid in rm:
        continue
    if fid in no:
        z = z_of(fid)
        if not (THUMBS / f"{z}.jpg").exists():
            missing.append(fid); continue
        item = dict(it); item["id"] = z
        item["scene"] = it["scene"].replace(fid, z)
        out.append(item)
    else:
        out.append(dict(it))
fy["items"] = out
fy["version"] = 14
used_styles = {i["style"] for i in out}
fy["styles"] = {k: v for k, v in fy["styles"].items() if k in used_styles}
FY.write_text(json.dumps(fy, indent=1, ensure_ascii=False) + "\n")
print(len(out), "items,", len(fy["styles"]), "styles; pinned", len(ok), "; no regenerated image yet for:", missing)
