#!/usr/bin/env python3
"""
Merge tools/pose_pipeline/categories/*.json into tools/pose_pipeline/catalog.json
and rebuild every image-generation prompt from one shared realism template.

Each category file holds {"category": {...}, "research": "...", "poses": [...]}.
A category file replaces that category and all of its poses in the catalog, so
re-running is safe. Categories without a file are left as they are.

Usage:
  python3 build_catalog.py            # merge + rebuild prompts
  python3 build_catalog.py --print mirror_face_cover__women   # show one prompt
"""
import argparse
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
# Full catalog with prompts; export_remote.py turns it into the Remote Config JSON
# and the app's small offline bundle.
CATALOG = HERE / "catalog.json"
SOURCES = HERE / "categories"

# Target audience is the US and Europe, so the people look like it. Each pose
# picks the next look in the rotation (by its position in its category), which
# keeps a category visibly mixed. A pose can override with "person" in its prompt.
PEOPLE = {
    "women": [
        "a young white American woman, early twenties,",
        "a young Black American woman, early twenties,",
        "a young white European woman, early twenties,",
        "a young Latina woman, early twenties,",
    ],
    "men": [
        "a young white American man, early twenties,",
        "a young Black American man, early twenties,",
        "a young white European man, early twenties,",
        "a young Latino man, early twenties,",
    ],
    "couple": [
        "a young white American couple, early twenties, a woman and a man,",
        "a young couple, a Black American woman and a white American man, early twenties,",
        "a young Latino couple, early twenties, a woman and a man,",
        "a young white European couple, early twenties, a woman and a man,",
    ],
    "group_mix": [
        "four young American friends, two women and two men of mixed ethnicities, early twenties,",
    ],
}
PRONOUNS = {"women": ("She", "Her"), "men": ("He", "His"), "couple": ("They", "Their"), "group_mix": ("They", "Their")}
PLURAL = {"couple", "group_mix"}

FRAMING = {
    "full": "Whole body from head to shoes fits in the frame, shoes visible at the bottom.",
    "half": "Framed from the waist up.",
}

# What makes FLUX output read as a real phone photo instead of an AI render.
# Kept short: FLUX schnell reads only ~256 tokens, so the whole prompt must stay
# under about 170 words or the end is silently cut off (MAX_WORDS below).
REALISM = (
    "Real unedited iPhone photo, natural light, real skin texture, "
    "fabric creases, ordinary person, no text or watermark."
)
MAX_WORDS = 170


def per_variant(value, variant):
    """Prompt fields may be one string for all variants or a {variant: string} map."""
    if isinstance(value, dict):
        return value.get(variant) or next(iter(value.values()))
    return value


def build_prompt(pose: dict, variant: str, shot: str | None = None, index: int = 0) -> str:
    p = pose["prompt"]
    looks = PEOPLE.get(variant, PEOPLE["women"])
    subj, poss = PRONOUNS.get(variant, PRONOUNS["women"])
    person = per_variant(p.get("person", looks[index % len(looks)]), variant)
    framing = FRAMING.get(pose.get("framing", "full"), FRAMING["full"]).format(Poss=poss)
    parts = [
        # The category's camera setup goes first: FLUX weighs the opening words most.
        f"{shot.rstrip('.')}." if shot else "",
        f"{person[0].upper() + person[1:]} {per_variant(p['action'], variant)}.",
        # Couples and groups describe each person's clothes themselves ("she wears…, he wears…").
        f"Outfits: {per_variant(p['outfit'], variant)}." if variant in PLURAL
        else f"{subj} wears {per_variant(p['outfit'], variant)}.",
        f"{per_variant(p['scene'], variant).rstrip('.')}.",
        framing,
        REALISM,
    ]
    prompt = " ".join(x for x in parts if x)
    words = len(prompt.split())
    if words > MAX_WORDS:
        raise SystemExit(f"{pose['id']}__{variant}: prompt is {words} words, keep it under {MAX_WORDS}")
    return prompt


def merge(catalog: dict) -> list:
    """The category files are the source of truth: the catalog is rebuilt from them,
    in their "order", and categories without a file are dropped."""
    sources = [json.loads(src.read_text()) for src in SOURCES.glob("*.json")]
    sources.sort(key=lambda d: d["category"].get("order", 999))
    catalog["categories"] = []
    catalog["poses"] = []
    merged = []
    for data in sources:
        cat = data["category"]
        catalog["categories"].append(cat)
        for pose in data["poses"]:
            catalog["poses"].append({"id": pose["id"], "category": cat["id"], **{k: v for k, v in pose.items() if k != "id"}})
        merged.append(f"{cat['id']} ({len(data['poses'])})")
    return merged


def rebuild_generation(catalog: dict) -> None:
    jobs = []
    shots = {c["id"]: c.get("shot") for c in catalog["categories"]}
    position = {}
    for pose in catalog["poses"]:
        if "prompt" not in pose:
            continue
        index = position.get(pose["category"], 0)
        position[pose["category"]] = index + 1
        for variant in pose["genders"]:
            jobs.append({
                "pose_id": pose["id"],
                "variant": variant,
                "file": f"{pose['id']}__{variant}",
                "prompt": build_prompt(pose, variant, shots.get(pose["category"]), index),
            })
    catalog["generation"] = jobs


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--print", dest="show", help="print the prompt for one file id and exit")
    args = ap.parse_args()

    catalog = json.loads(CATALOG.read_text())
    merged = merge(catalog)
    rebuild_generation(catalog)
    if args.show:
        job = next(j for j in catalog["generation"] if j["file"] == args.show)
        print(job["prompt"])
        return
    CATALOG.write_text(json.dumps(catalog, indent=2, ensure_ascii=False) + "\n")
    print("merged:", ", ".join(merged) or "nothing")
    print(f"catalog: {len(catalog['categories'])} categories, {len(catalog['poses'])} poses, {len(catalog['generation'])} image jobs")


if __name__ == "__main__":
    main()
