#!/usr/bin/env python3
"""
Turn the pose library into what the app reads.

Writes:
  remote/site/                  -> the static site deployed to Cloudflare Pages
                                   (poses/images, poses/outlines, poses/ghosts)
  remote_config/poses.json      -> paste as the Remote Config parameter "poses" (JSON)
  app/src/main/assets/poses/    -> the small offline bundle (BUNDLED poses + their files)

Every pose in the JSON carries its own image, outline and ghost URL per variant.
Deploy the site with:  npx wrangler pages deploy remote/site --project-name <PAGES_PROJECT>

Usage:
  python3 export_remote.py
"""
import json
import shutil
from pathlib import Path
from urllib.parse import quote

import export_templates

HERE = Path(__file__).resolve().parent
CATALOG = HERE / "catalog.json"
LIBRARY = HERE / "library"
REMOTE = HERE / "remote"
SITE = REMOTE / "site"
REMOTE_CONFIG = HERE.parents[1] / "remote_config"
APP_ASSETS = HERE.parents[1] / "app/src/main/assets/poses"

# Cloudflare Pages site that serves the library (free, global CDN, no card needed).
PAGES_BASE = "https://posely-poses.pages.dev"
SITE_ROOT = "poses"

# Poses shipped inside the app so it never looks empty offline (2 women, 2 men).
BUNDLED = ["mirror_face_cover", "mirror_face_cover_m", "cafe_chin_rest", "street_pole_lean_m"]

# Fields the app reads; prompts and research stay in the pipeline.
POSE_FIELDS = ["id", "category", "name", "genders", "type", "framing", "tags", "hints", "steps"]
CATEGORY_FIELDS = ["id", "name", "color", "season"]


def storage_url(folder: str, file_name: str) -> str:
    """Public URL of a library file on the Pages site."""
    return f"{PAGES_BASE}/{SITE_ROOT}/{folder}/{quote(file_name)}"


def has_files(file_id: str) -> bool:
    return all((LIBRARY / folder / f"{file_id}{ext}").exists()
               for folder, ext in [("images", ".webp"), ("outlines", ".json"), ("ghosts", ".webp")])


def slim_pose(pose: dict, media: dict) -> dict:
    out = {k: pose[k] for k in POSE_FIELDS if k in pose}
    if media:
        out["media"] = media
    return out


def main() -> None:
    catalog = json.loads(CATALOG.read_text())
    categories = [{k: c[k] for k in CATEGORY_FIELDS if k in c} for c in catalog["categories"]]

    # ---- remote catalog: every pose whose files exist, with explicit URLs per variant
    remote_poses, missing = [], []
    for pose in catalog["poses"]:
        media = {}
        for variant in pose["genders"]:
            fid = f"{pose['id']}__{variant}"
            if has_files(fid):
                media[variant] = {
                    "image": storage_url("images", f"{fid}.webp"),
                    "outline": storage_url("outlines", f"{fid}.json"),
                    "ghost": storage_url("ghosts", f"{fid}.webp"),
                }
            else:
                missing.append(fid)
        if media:
            remote_poses.append(slim_pose(pose, media))
    used = {p["category"] for p in remote_poses}
    remote = {"version": 2, "categories": [c for c in categories if c["id"] in used], "poses": remote_poses}
    REMOTE_CONFIG.mkdir(exist_ok=True)
    text = json.dumps(remote, ensure_ascii=False, separators=(",", ":"))
    (REMOTE_CONFIG / "poses.json").write_text(text)

    # ---- the static site for Cloudflare Pages: library files under /poses/
    if SITE.exists():
        shutil.rmtree(SITE)
    for folder in ["images", "outlines", "ghosts"]:
        shutil.copytree(LIBRARY / folder, SITE / SITE_ROOT / folder)
    # Files never change at a URL (a redo gets a new upload), so CDNs and phones may keep them.
    (SITE / "_headers").write_text(
        f"/{SITE_ROOT}/*\n"
        "  Cache-Control: public, max-age=31536000, immutable\n"
        "  Access-Control-Allow-Origin: *\n"
    )
    export_templates.build(SITE)
    # Static pages (privacy policy) from tools/site, served as /privacy/ and so on.
    shutil.copytree(HERE.parent / "site", SITE, dirs_exist_ok=True)
    with open(SITE / "_headers", "a") as headers:
        headers.write("\n/privacy/*\n  Cache-Control: public, max-age=300\n")

    # ---- offline bundle inside the app: bundled poses with local asset paths
    if APP_ASSETS.exists():
        shutil.rmtree(APP_ASSETS)
    for folder in ["images", "outlines", "ghosts"]:
        (APP_ASSETS / folder).mkdir(parents=True, exist_ok=True)
    bundle_poses = []
    for pose in catalog["poses"]:
        if pose["id"] not in BUNDLED:
            continue
        for variant in pose["genders"]:
            fid = f"{pose['id']}__{variant}"
            for folder, ext in [("images", ".webp"), ("outlines", ".json"), ("ghosts", ".webp")]:
                shutil.copy2(LIBRARY / folder / f"{fid}{ext}", APP_ASSETS / folder / f"{fid}{ext}")
        bundle_poses.append(slim_pose(pose, {}))
    bundle_cats = {p["category"] for p in bundle_poses}
    bundle = {"version": 2, "categories": [c for c in categories if c["id"] in bundle_cats], "poses": bundle_poses}
    (APP_ASSETS / "poses.json").write_text(json.dumps(bundle, indent=2, ensure_ascii=False) + "\n")

    print(f"poses JSON: {len(remote['categories'])} categories, {len(remote_poses)} poses, {len(text) / 1024:.0f} KB")
    print(f"site: {sum(1 for _ in SITE.rglob('*') if _.is_file())} files in {SITE}")
    print(f"bundle: {len(bundle['categories'])} categories, {len(bundle_poses)} poses")
    if missing:
        print(f"skipped (no files yet): {len(missing)}")


if __name__ == "__main__":
    main()
