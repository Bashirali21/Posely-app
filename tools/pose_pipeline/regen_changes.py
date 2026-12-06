#!/usr/bin/env python3
"""Regenerates the images the user marked "change" on the review board: new Gen Z casting, new ids (suffix z), user comments applied."""
import json
import sys
from pathlib import Path

import gen_foryou as gf
import gen_templates as gt

HERE = Path(__file__).resolve().parent
OUT = gf.OUT

CAST_Z = {
    "w": [
        "a cool 21-year-old Gen Z woman with a sleek dark bob, a small nose stud, silver hoop earrings and flawless glowing skin",
        "a trendy 22-year-old Black Gen Z woman with sculpted braids, gold hoops, glossy lips and a confident gaze",
        "a stylish 21-year-old Latina Gen Z woman with long wavy hair with face-framing highlights, thin gold chain and bold eyeliner",
        "a fashionable 20-year-old East Asian Gen Z woman with a curtain fringe, layered silver necklaces and clear glass skin",
        "a striking 22-year-old South Asian Gen Z woman with long straight hair, a tiny nose pin, bold brows and a cool deadpan look",
        "an effortlessly cool 21-year-old white European Gen Z woman with a messy platinum-blonde cut, a silver ear cuff and freckles",
    ],
    "m": [
        "a cool 21-year-old Gen Z man with a textured curly top and taper fade, a thin silver chain and a clean modern look",
        "a trendy 22-year-old Black Gen Z man with a sharp fade, a small hoop earring and a confident, relaxed gaze",
        "a stylish 21-year-old Latino Gen Z man with a messy middle-part, a light mustache and a cool unbothered expression",
        "a fashionable 20-year-old East Asian Gen Z man with a wolf-cut fringe, silver ear studs and clear skin",
        "a striking 22-year-old South Asian Gen Z man with thick wavy hair, light stubble, a layered chain and a calm magnetic look",
        "an effortlessly cool 21-year-old white European Gen Z man with bleached-tips hair, a silver ring and a sharp jawline",
    ],
}
GENZ = " Modern Gen Z fashion and attitude: effortlessly cool, current streetwear styling, confident and a little unbothered."
NOTE = {
    "crowd_blur": " Variation: standing completely straight and still, facing the camera with attitude, chin slightly up, hands in the jacket pockets, a natural confident stance (not awkward).",
}
RUSH = ("A modern cyberpunk-feeling subway platform at rush hour: {p} stands sharp and still in the middle of the frame in a sleek black techwear jacket, "
        "while commuters rush past as motion-blurred streaks, bathed in cold electric-blue light with a few magenta reflections on glossy tiles, "
        "clean futuristic station architecture, high-end cinematic photography, tasteful and realistic, not messy.")
PHOTO = {"crowd_blur", "studio_noir", "golden_travel", "macro_realism", "rush_hour", "night_streetwear", "afterparty_flash", "beauty_campaign"}


def main():
    dec = json.loads((HERE / "review" / "decisions.json").read_text())
    todo = [i for i in dec["no"] if i not in set(dec["rm"])]
    styles = {s["id"]: s for s in gf.load_styles()}
    by_id = {x["id"]: x for x in gf.plan()}
    jobs, k = [], {"w": 0, "m": 0}
    for fid in todo:
        sid, g = fid[3:].rsplit("_", 2)[0], fid[-1]
        num = fid[3:].rsplit("_", 2)[1]
        x = by_id.get(fid)
        style = styles[sid]
        person = CAST_Z[g][k[g] % 6]
        k[g] += 1
        variant = x["variant"] if x else ""
        if sid == "rush_hour":
            prompt = gf.PHOTO_SPEC + RUSH.format(p=person) + GENZ + " " + gf.TAIL2
        else:
            prompt = style["prompt"].format(p=person) + (f" Variation: {variant}." if variant else "") + NOTE.get(sid, "") + GENZ
            if sid in PHOTO:
                prompt = gf.PHOTO_SPEC + prompt
            prompt += " " + gf.TAIL2
        jobs.append((f"fy_{sid}_{num}z_{g}", prompt))
    print(len(jobs), "to make")
    made = 0
    for jid, prompt in jobs:
        out = OUT / f"{jid}.jpg"
        if out.exists():
            continue
        print(f"[{made + 1}] {jid}", flush=True)
        try:
            gt.generate(prompt, out)
        except gt.DailyLimit as e:
            print("daily limit:", str(e)[:80], flush=True)
            return 2
        except RuntimeError as e:
            print("  skipped:", e, flush=True)
            continue
        made += 1
    print("generated", made)


if __name__ == "__main__":
    sys.exit(main())
