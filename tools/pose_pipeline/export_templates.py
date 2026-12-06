#!/usr/bin/env python3
"""Publishes the AI templates to the Pages site.

Source of truth: remote_config/templates.json (the catalog you paste into Remote Config) and the
scene images in tools/template_thumbs/<category>/<id>.jpg.

Writes, under remote/site/templates/:
  <category>/<id>.jpg   480x640 previews and scene references (about 40 KB each)
  templates.json        the same catalog, so the Posely AI Worker knows every template

To add a template: put <category>/<id>.jpg in tools/template_thumbs, add it to
remote_config/templates.json, run this, deploy Pages, then paste the JSON into the Remote Config
parameter "templates". The app and the Worker pick it up with no app or Worker update.

Run alone:  python3 export_templates.py        (adds to remote/site without touching /poses)
export_remote.py also calls build() when it rebuilds the site.
Deploy:     npx wrangler pages deploy remote/site --project-name <PAGES_PROJECT>
"""
import json
import shutil
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
SITE = HERE / "remote" / "site"
SOURCE = HERE.parent / "template_thumbs"
CATALOG = HERE.parents[1] / "remote_config" / "templates.json"
RULE = "/templates/*\n  Cache-Control: public, max-age=31536000, immutable\n  Access-Control-Allow-Origin: *\n"


def build(site: Path = SITE) -> int:
    catalog = json.loads(CATALOG.read_text())
    count = 0
    for category in catalog["categories"]:
        for t in category["templates"]:
            if t["scene"].startswith("http"):
                continue  # pose-photo templates point at the already-published /poses/ images
            src = SOURCE / t["scene"]
            if not src.exists():
                raise SystemExit(f"missing scene image for {t['id']}: {src}")
            out = site / "templates" / t["scene"]
            out.parent.mkdir(parents=True, exist_ok=True)
            with Image.open(src) as im:
                im.convert("RGB").resize((480, 640), Image.LANCZOS).save(out, "JPEG", quality=82, optimize=True)
            count += 1
    shutil.copy2(CATALOG, site / "templates" / "templates.json")
    headers = site / "_headers"
    current = headers.read_text() if headers.exists() else ""
    if "/templates/*" not in current:
        headers.write_text(current + ("\n" if current else "") + RULE)
    return count


if __name__ == "__main__":
    print(f"{build()} template images and templates.json written to {SITE / 'templates'}")
