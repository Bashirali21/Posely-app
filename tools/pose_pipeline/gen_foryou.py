#!/usr/bin/env python3
"""
Generates the "For you" template images from foryou/styles_v1.json and foryou/styles_v2.json.

20 styles ranked by the real likes of the posts they came from. Each style gets about 5 images, every one a
DIFFERENT variant (pose/angle) for either a woman or a man (never the same pose mirrored). 100 images in total.

Usage (account env as in pipeline.py):
  python3 gen_foryou.py --list                  # show the plan, no generation
  python3 gen_foryou.py --shard 0 --of 3        # generate this third of the plan (skips images that exist)
  python3 gen_foryou.py --register              # write remote_config/for_you.json and add the 'trending' templates
Stops cleanly at the daily limit or when the filter rejects a prompt (that image is skipped, not retried).
"""
import argparse
import json
import sys
from pathlib import Path

import gen_templates as gt

HERE = Path(__file__).resolve().parent
OUT = gt.THUMBS / "trending"
FOR_YOU = HERE.parents[1] / "remote_config" / "for_you.json"
EXTRA = [
    "a closer crop on the face and shoulders",
    "a wider full-body shot",
    "warm golden light",
    "cool blue light",
    "candid, caught mid-motion",
]
# ---- Image-to-image guidance (goes into for_you.json; the app sends it as the prompt) --------------------------
# Image 1 = the user's photo (identity). Image 2 = our reference picture of the look (style, setting, light only).
_G = json.loads((HERE / "foryou" / "guidance.json").read_text())
RULES = _G["rules"]  # {"swap": ..., "effect": ...}
STYLE_GUIDE = {k: v["guidance"] for k, v in _G["styles"].items()}
MODE_OF = {k: v["mode"] for k, v in _G["styles"].items()}
GROUP_OF = {k: v["group"] for k, v in _G["styles"].items()}
# Only these templates show a text box in the app. Everything else shows none.
TEXT_INPUT = {
    "genz_3d_poster": {"kind": "year", "label": "Your birth year", "hint": "e.g. 2003", "max_length": 4},
    "bw_poster": {"kind": "name", "label": "Name on the poster", "hint": "e.g. Alex", "max_length": 16},
}

# Styles whose variants are tied to one gender (variant index -> gender)
FIXED_GENDER = {"decades_grid": {0: "m", 1: "w"}}
# The two best images per style, chosen by eye from the candidates (one woman, one man, different poses).
# The feed shows both, spaced apart by the app (never the same style, or the same look group, back to back).
BEST = {
    "dark_crow": ["fy_dark_crow_3_w", "fy_dark_crow_4_m"],
    "pixel_painting": ["fy_pixel_painting_2_w", "fy_pixel_painting_1_m"],
    "crowd_blur": ["fy_crowd_blur_3_w", "fy_crowd_blur_4_m"],
    "beach_bw": ["fy_beach_bw_2_w", "fy_beach_bw_3_m"],
    "angel_wings": ["fy_angel_wings_3_w", "fy_angel_wings_4_m"],
    "bw_poster": ["fy_bw_poster_2_w", "fy_bw_poster_3_m"],
    "studio_noir": ["fy_studio_noir_5_w", "fy_studio_noir_2_m"],
    "golden_travel": ["fy_golden_travel_2_w", "fy_golden_travel_1_m"],
    "neon_smear": ["fy_neon_smear_1_w", "fy_neon_smear_2_m"],
    "macro_realism": ["fy_macro_realism_2_w", "fy_macro_realism_1_m"],
    "decades_grid": ["fy_decades_grid_2_w", "fy_decades_grid_1_m"],
    "engraved_poster": ["fy_engraved_poster_7_w", "fy_engraved_poster_1_m"],
    "ethereal_smoke": ["fy_ethereal_smoke_1_w", "fy_ethereal_smoke_4_m"],
    "chibi_doodle": ["fy_chibi_doodle_2_w", "fy_chibi_doodle_5_m"],
    "floating_spotlight": ["fy_floating_spotlight_1_w", "fy_floating_spotlight_2_m"],
    "red_laser": ["fy_red_laser_2_w", "fy_red_laser_3_m"],
    "light_leak_city": ["fy_light_leak_city_1_w", "fy_light_leak_city_4_m"],
    "red_thread": ["fy_red_thread_2_w", "fy_red_thread_3_m"],
    "red_studio": ["fy_red_studio_3_w", "fy_red_studio_2_m"],
    "genz_3d_poster": ["fy_genz_3d_poster_2_w", "fy_genz_3d_poster_5_m"],
    # added from the user's screenshots (batch 1)
    "clay_model": ["fy_clay_model_1_w", "fy_clay_model_4_m"],
    "light_beam": ["fy_light_beam_3_w", "fy_light_beam_2_m"],
    "rush_hour": ["fy_rush_hour_2_w", "fy_rush_hour_1_m"],
    "fly_high": ["fy_fly_high_3_w", "fy_fly_high_4_m"],
    "night_streetwear": ["fy_night_streetwear_2_w", "fy_night_streetwear_1_m"],
    "flash_street": ["fy_flash_street_5_w", "fy_flash_street_2_m"],
    "afterparty_flash": ["fy_afterparty_flash_2_w", "fy_afterparty_flash_3_m"],
    "jali_shadow": ["fy_jali_shadow_2_w", "fy_jali_shadow_3_m"],
    # batch 3 (from the user's second set of screenshots, new casting)
    "low_key_shadow": ["fy_low_key_shadow_3_w", "fy_low_key_shadow_4_m"],
    "color_pop_crowd": ["fy_color_pop_crowd_1_w", "fy_color_pop_crowd_4_m"],
    "watercolor_half": ["fy_watercolor_half_1_w", "fy_watercolor_half_2_m"],
    "amber_field": ["fy_amber_field_3_w", "fy_amber_field_2_m"],
    "flat_illustration": ["fy_flat_illustration_1_w", "fy_flat_illustration_2_m"],
    "gel_portrait": ["fy_gel_portrait_1_w", "fy_gel_portrait_4_m"],
    "ghost_motion": ["fy_ghost_motion_1_w", "fy_ghost_motion_2_m"],
    "golden_window": ["fy_golden_window_3_w", "fy_golden_window_2_m"],
    "giant_head": ["fy_giant_head_1_w", "fy_giant_head_2_m"],
    "triptych": ["fy_triptych_1_w", "fy_triptych_2_m"],
    "crayon_sketch": ["fy_crayon_sketch_1_w", "fy_crayon_sketch_4_m"],
    "gta_art": ["fy_gta_art_1_w", "fy_gta_art_2_m"],
    "photobooth_grid": ["fy_photobooth_grid_1_w", "fy_photobooth_grid_2_m"],
    "pool_hall": ["fy_pool_hall_1_w", "fy_pool_hall_2_m"],
    "beauty_campaign": ["fy_beauty_campaign_3_w", "fy_beauty_campaign_2_m"],
    "cobalt_blur": ["fy_cobalt_blur_1_w", "fy_cobalt_blur_2_m"],
}
# Candidates where the model drew an unwanted collage / several panels of the person: kept on disk, left out of the feed.
EXCLUDE = {"fy_amber_field_4_m", "fy_cobalt_blur_2_m"}
SELECTED = {i for ids in BEST.values() for i in ids}
COUNT = {"decades_grid": 2}
BONUS = {"dark_crow": 6, "pixel_painting": 6, "crowd_blur": 6}


# Batch 3 casting: specific, striking faces (the old generic "young woman, early twenties" gave flat, stock-looking models).
CAST = {
    "w": [
        "a stunning 24-year-old woman with high cheekbones, deep-set hazel eyes, full natural brows, a few freckles and long wavy chestnut hair",
        "a gorgeous 23-year-old Black woman with radiant dark skin, bright brown eyes, defined cheekbones and tight glossy curls",
        "a beautiful 25-year-old Latina woman with warm olive skin, large dark eyes, a soft jawline and long straight black hair with a center part",
        "a striking 22-year-old East Asian woman with porcelain skin, sharp almond eyes, a short sleek black bob and a delicate nose",
        "a lovely 24-year-old South Asian woman with golden-brown skin, big dark expressive eyes, thick eyebrows and long dark hair",
        "an elegant 26-year-old white European woman with pale skin, light green eyes, strong brows and a loose blonde updo",
    ],
    "m": [
        "a handsome 25-year-old man with a defined jaw, dark messy wavy hair, deep brown eyes and light stubble",
        "a good-looking 24-year-old Black man with smooth deep brown skin, a sharp fade haircut, strong cheekbones and kind eyes",
        "a handsome 26-year-old Latino man with olive skin, thick dark eyebrows, tousled black hair and a trimmed beard",
        "a striking 23-year-old East Asian man with fine features, a tousled black fringe, clear skin and calm eyes",
        "a handsome 27-year-old South Asian man with warm brown skin, deep-set dark eyes, a neat beard and thick black hair",
        "a rugged 25-year-old white European man with light blue eyes, a square jaw, short sandy hair and a hint of stubble",
    ],
}
PHOTO_SPEC = ("Professional editorial photograph, shot on an 85mm lens at f/1.8, beautiful natural light, extremely detailed realistic skin with "
              "visible pores, fine detailed eyes and hair strands, authentic film color grade, magazine quality. ")
TAIL2 = "Sharp focus on the face, a flattering natural expression, no text, no watermark, no logos."


def load_styles():
    styles = []
    for name in ("styles_v1.json", "styles_v2.json", "styles_v3.json", "styles_v4.json"):
        styles += json.loads((HERE / "foryou" / name).read_text())["styles"]
    styles.sort(key=lambda s: -s["source_likes"])
    for position, style in enumerate(styles, 1):
        style["rank"] = position  # ranked by the real likes of the source post
    return styles


# The gender pattern of a style's images is tied to its ORIGINAL position, so adding styles or re-ranking
# never renames (and regenerates) images that already exist. New styles continue after these.
ORIGINAL_ORDER = ["dark_crow", "pixel_painting", "crowd_blur", "beach_bw", "angel_wings", "bw_poster", "studio_noir",
                  "golden_travel", "neon_smear", "macro_realism", "decades_grid", "engraved_poster", "ethereal_smoke",
                  "chibi_doodle", "floating_spotlight", "red_laser", "light_leak_city", "red_thread", "red_studio", "genz_3d_poster"]


def plan():
    items = []
    extra = 0
    extra4 = 0
    for style in load_styles():
        if style["id"] in ORIGINAL_ORDER:
            si = ORIGINAL_ORDER.index(style["id"])
        elif style.get("photo") is not None:
            si = 100 + extra4  # batch 3: counted apart, so earlier styles keep their ids
            extra4 += 1
        else:
            si = len(ORIGINAL_ORDER) + extra
            extra += 1
        v4 = style.get("photo") is not None
        n = style.get("count", 4) if v4 else COUNT.get(style["id"], BONUS.get(style["id"], 5))
        variants = style["variants"]
        counters = {"w": 0, "m": 0}
        for i in range(n):
            vi = i % len(variants)
            lap = i // len(variants)
            fixed = FIXED_GENDER.get(style["id"], {})
            g = fixed.get(i) or (("w" if (i + si) % 2 == 0 else "m"))
            if v4:
                g = style.get("gender") or "wmwm"[i]
                person = CAST[g][(si + counters[g]) % len(CAST[g])]
            else:
                person = gt.PERSON[g][counters[g] % len(gt.PERSON[g])]
            counters[g] += 1
            prompt = style["prompt"].format(p=person)
            prompt += f" Variation: {variants[vi]}."
            if lap:
                prompt += f" Take {lap + 1}: {EXTRA[(i + si) % len(EXTRA)]}."
            prompt = (PHOTO_SPEC + prompt + " " + TAIL2) if (v4 and style["photo"]) else prompt + " " + (TAIL2 if v4 else gt.TAIL)
            tid = f"fy_{style['id']}_{i + 1}_{g}"
            items.append({"id": tid, "style": style["id"], "name": style["name"], "rank": style["rank"], "gender": g,
                          "likes": style["source_likes"], "prompt": prompt, "variant": variants[vi]})
    return items


def register(items):
    by_id = {x["id"]: x for x in items}
    # fy_engraved_poster_6..8_w were generated later than the plan (extra candidates), so build their entries here.
    for n in (6, 7, 8):
        by_id.setdefault(f"fy_engraved_poster_{n}_w", {"id": f"fy_engraved_poster_{n}_w", "style": "engraved_poster", "name": "Vintage engraved poster", "rank": 12, "gender": "w", "likes": 1178,
                         "variant": ["", "", "", "", "", "leaning on a classic car on a quiet city street", "standing on an old stone bridge looking over her shoulder", "sitting on a cafe chair with a coffee cup"][n - 1]})
    done = []
    for n, sid in enumerate(sorted(BEST, key=lambda k: by_id[BEST[k][0]]["rank"])):
        # Every generated candidate of the style goes in (not only the two best), the best two first.
        extras = sorted(i for i, x in by_id.items() if x["style"] == sid and i not in BEST[sid] and i not in EXCLUDE and (OUT / f"{i}.jpg").exists())
        pair = [i for i in BEST[sid] if (OUT / f"{i}.jpg").exists()] + extras
        # Alternate which gender leads, so the feed's first screens are not all women (no gender logic).
        done += [by_id[i] for i in (pair if n % 2 == 0 else pair[::-1])]
    used = sorted({x["style"] for x in done})
    styles = {}
    for sid in used:
        entry = {"mode": MODE_OF[sid], "group": GROUP_OF[sid], "guidance": STYLE_GUIDE[sid]}
        if sid in TEXT_INPUT:
            entry["text_input"] = TEXT_INPUT[sid]
        styles[sid] = entry
    FOR_YOU.write_text(json.dumps({
        "version": 14,
        "note": "Self-contained For you list (no other parameter needed). Ranked by the real likes of the public posts each style came from (score). Final prompt for the image-to-image model = rules[styles[style].mode] + styles[style].guidance + ' Pose and framing for this version: ' + variant. text_input exists ONLY for styles that print the user's own text (birth year, name): the app shows a text box only for those, and {text} in the guidance is replaced by what the user typed.",
        "rules": RULES,
        "styles": styles,
        "items": [{"id": x["id"], "name": x["name"], "gender": x["gender"], "style": x["style"], "score": x["likes"],
                   "scene": f"https://posely-poses.pages.dev/templates/trending/{x['id']}.jpg", "variant": x["variant"]} for x in done],
    }, indent=1, ensure_ascii=False) + "\n")
    return len(done), 0


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--list", action="store_true")
    ap.add_argument("--register", action="store_true")
    ap.add_argument("--shard", type=int, default=0)
    ap.add_argument("--of", type=int, default=1)
    args = ap.parse_args()
    items = plan()
    if args.list:
        print(len(items), "images")
        for x in items:
            print(f"{x['rank']:>2} {x['id']:<34} {x['gender']}")
        return
    if args.register:
        print("images present: %d, newly registered: %d" % register(items))
        return
    made = 0
    for k, x in enumerate(items):
        if k % args.of != args.shard:
            continue
        out = OUT / f"{x['id']}.jpg"
        if out.exists():
            continue
        print(f"[{made + 1}] {x['id']}", flush=True)
        try:
            gt.generate(x["prompt"], out)
        except gt.DailyLimit as e:
            print(f"daily limit reached: {e}", flush=True)
            break
        except RuntimeError as e:
            print(f"  skipped {x['id']}: {e}", flush=True)
            continue
        made += 1
    print(f"generated {made}", flush=True)


if __name__ == "__main__":
    sys.exit(main())
