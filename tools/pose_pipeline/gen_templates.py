#!/usr/bin/env python3
"""
Generates scene images for the second batch of AI templates (December 2026) and registers them in
remote_config/templates.json.

Each image is a person in the target scene or style. The app sends it to the image model as the
scene reference, together with the user's own photo (see docs/ai-templates-plan.md), so the style
and setting come from here and the face comes from the user.

Trend basis (web research): winter/holiday cards, 80s/90s nostalgia, anime and toy looks, "aesthetic"
cores (cottage, dark academia, coastal), travel-dream scenes, clean headshots, fantasy, sport.
Style names are generic (no brands, no living artists, no named franchises).

Usage (account env as in pipeline.py):
  python3 gen_templates.py                # generate every missing image, then update templates.json
  python3 gen_templates.py --register     # only (re)write templates.json from existing images
  python3 gen_templates.py --limit 20
Stops cleanly at the daily limit; run again with another account's CF_ACCOUNT_ID / CF_API_TOKEN.
"""
import argparse
import base64
import io
import json
import os
import sys
import time
from pathlib import Path

import requests
from PIL import Image

HERE = Path(__file__).resolve().parent
THUMBS = HERE.parent / "template_thumbs"
CATALOG = HERE.parents[1] / "remote_config" / "templates.json"
MODEL = "@cf/black-forest-labs/flux-2-klein-4b"
W, H = 768, 1024

PERSON = {
    "w": [
        "a young white American woman, early twenties,",
        "a young Black American woman, early twenties,",
        "a young Latina woman, early twenties,",
        "a young white European woman, early twenties,",
        "a young East Asian American woman, early twenties,",
        "a young South Asian American woman, early twenties,",
    ],
    "m": [
        "a young white American man, early twenties,",
        "a young Black American man, early twenties,",
        "a young Latino man, early twenties,",
        "a young white European man, early twenties,",
        "a young East Asian American man, early twenties,",
        "a young South Asian American man, early twenties,",
    ],
}
TAIL = "Sharp focus on the face, no text, no watermark, no logos."

# category id, prefix, title, [(slug, display name, gender, scene prompt with {p} for the person)]
CATS = [
    ("holiday", "hl", "Holiday", [
        ("christmas_card", "Christmas card", "w", "A classic Christmas card portrait: {p} in a red velvet dress standing beside a decorated tree with warm bokeh lights, soft studio light, smiling at the camera."),
        ("ugly_sweater", "Ugly sweater party", "w", "A fun ugly Christmas sweater party photo: {p} wearing a chunky knit sweater with a reindeer and pom-poms, holding a mug, a messy festive living room behind, flash photo, big laugh."),
        ("snow_globe", "Snow globe", "w", "{p} in a cozy winter coat and scarf standing inside a giant glass snow globe with falling snow and a tiny village behind, magical glow, portrait."),
        ("ice_rink", "Ice rink", "w", "{p} in a white knit hat and a long coat on an outdoor ice skating rink at dusk, string lights above, holding the rink rail, smiling, soft film look."),
        ("nye_gold", "New Year gold", "w", "{p} in a sparkling gold sequin dress at a New Year's Eve party, gold balloons and confetti falling, champagne glass, glamorous flash photo."),
        ("cabin_cocoa", "Cabin cocoa", "w", "{p} in a thick cream sweater holding a mug of cocoa by a cabin window with snowy pines outside, warm lamp light, cozy candid portrait."),
        ("santa_flash", "Santa hat flash", "m", "{p} wearing a Santa hat and a green knit sweater laughing at the camera, direct flash at a house party, Christmas lights behind, candid."),
        ("tux_nye", "New Year tux", "m", "{p} in a black tuxedo with a loose bow tie at a New Year's Eve party at midnight, confetti in the air, a champagne glass, warm party lights."),
        ("cabin_fire", "Cabin fireplace", "m", "{p} in a chunky grey knit sweater sitting by a stone fireplace in a log cabin, warm firelight, a mug in hand, cozy portrait."),
        ("tree_farm", "Tree farm", "m", "{p} in a red plaid jacket and beanie carrying a freshly cut Christmas tree over the shoulder at a snowy tree farm, golden afternoon light, smiling."),
        ("sweater_pair", "Matching pajamas", "m", "{p} in red tartan Christmas pajamas holding a gift box beside a tree on Christmas morning, soft daylight, happy expression."),
        ("snow_hike", "Winter summit", "m", "{p} in a bright orange winter jacket and goggles on a snowy mountain ridge at sunrise, breath visible, epic landscape, portrait."),
    ]),
    ("cartoon", "ca", "Anime & Toys", [
        ("anime_90s", "90s anime", "w", "A 90s anime style illustration of {p}, soft cel shading, big expressive eyes, pastel pink sunset city skyline behind, hand-drawn look."),
        ("clay_figure", "Claymation", "w", "A claymation stop-motion style figure of {p}, visible fingerprints in the clay, felt clothes, a tiny handmade set, warm studio light."),
        ("plush_doll", "Plush toy", "w", "A soft plush toy version of {p}, stitched seams and felt details, sitting on a bed with pastel pillows, macro photo, shallow depth of field."),
        ("brick_figure", "Brick figure", "w", "A small plastic building-brick minifigure version of {p} with simple printed face and hair piece, standing on a baseplate, toy photography."),
        ("watercolor", "Watercolor", "w", "A loose watercolor portrait of {p} with soft color bleeds, white paper texture, delicate ink lines, gentle florals."),
        ("sticker_chibi", "Chibi stickers", "w", "A sheet of cute chibi sticker versions of {p} in different expressions, white sticker borders, pastel background, flat vector style."),
        ("pixel_hero", "Pixel hero", "m", "A 16-bit pixel art video game hero version of {p} standing in a colorful pixel landscape, crisp pixels, retro game screenshot look."),
        ("rubber_hose", "Retro cartoon", "m", "A 1930s black-and-white rubber hose cartoon style version of {p}, thick outlines, big white gloves, film grain and scratches."),
        ("clay_dad", "Claymation hero", "m", "A claymation stop-motion style figure of {p} in a tiny adventure outfit, visible fingerprints in the clay, handmade set, warm light."),
        ("action_toy", "Collector figure", "m", "A boxed collector action figure of {p} with accessories, clear plastic window, blue cardboard backing, studio product photo."),
        ("comic_pop", "Comic panel", "m", "A bold comic book panel illustration of {p} with halftone dots, thick ink lines, dramatic action pose against a city skyline, primary colors."),
        ("anime_hero", "Anime hero", "m", "A modern anime key-art illustration of {p} with windswept hair, dynamic angle, dramatic sky with clouds, clean cel shading."),
    ]),
    ("editorial", "fe", "Fashion Editorial", [
        ("paris_street", "Paris street style", "w", "Street style photo of {p} in a tailored trench coat and loafers crossing a Paris street in autumn, shot from a low angle, candid fashion editorial."),
        ("y2k_cover", "Y2K cover", "w", "A glossy early-2000s style magazine cover look of {p} with butterfly clips, frosted lip gloss, silver and pink tones, direct flash, no text."),
        ("runway_walk", "Runway", "w", "{p} walking a fashion runway in an architectural black dress, strong spotlight, a blurred audience of photographers behind."),
        ("noir_editorial", "Noir editorial", "w", "A black-and-white high-contrast editorial portrait of {p} with sharp shadows from window blinds, silk blouse, 1940s film still mood."),
        ("denim_campaign", "Denim campaign", "w", "A summer denim campaign photo of {p} in a denim jacket and jeans leaning on an old truck in a golden wheat field, warm film grain."),
        ("perfume_ad", "Perfume ad", "w", "A luxury perfume advertisement style photo of {p} in a satin gown on a marble staircase, soft golden light, haze, elegant."),
        ("tailor_shop", "Tailor shop", "m", "{p} in a sharp three-piece suit in an old tailor shop with fabric rolls and mannequins, warm light, editorial portrait."),
        ("street_milan", "Milan street style", "m", "Street style photo of {p} in a long camel coat and sunglasses walking past a Milan arcade, candid fashion photo."),
        ("sport_campaign", "Sportswear campaign", "m", "A sportswear campaign photo of {p} in a technical jacket on a foggy city rooftop at dawn, dramatic backlight, cinematic."),
        ("leather_studio", "Leather studio", "m", "A studio editorial portrait of {p} in a black leather jacket against a deep red backdrop, hard side light, strong shadows."),
        ("film_set", "Fashion film set", "m", "{p} in a tailored white suit standing in a minimalist all-white film set with a single chair, soft daylight, editorial."),
        ("beach_linen", "Linen resort", "m", "A resort fashion photo of {p} in a cream linen shirt on a whitewashed Mediterranean terrace, golden hour, relaxed."),
    ]),
    ("aesthetic", "ae", "Aesthetic Cores", [
        ("cottagecore", "Cottagecore", "w", "{p} in a flowy linen dress with a wicker basket in a sunny wildflower meadow near a stone cottage, soft golden light, dreamy portrait."),
        ("dark_academia", "Dark academia", "w", "{p} in a tweed blazer and plaid skirt reading in a candlelit old library with dark wood shelves, moody warm light, portrait."),
        ("coastal_calm", "Coastal calm", "w", "{p} in a cream knit sweater and linen trousers on a quiet beach house porch with soft blue sea behind, bright airy light."),
        ("fairy_forest", "Fairy forest", "w", "{p} in a light tulle dress in a misty forest with glowing fireflies and soft green light, whimsical fantasy portrait."),
        ("balletcore", "Balletcore", "w", "{p} in a pale pink wrap cardigan and ballet flats in a sunlit dance studio with a barre and mirrors, soft film look."),
        ("vintage_picnic", "Vintage picnic", "w", "{p} in a gingham dress on a checkered blanket with a wicker basket under a blossoming tree, soft pastel color, film photo."),
        ("old_library", "Old library", "m", "{p} in a corduroy jacket and round glasses between tall wooden bookshelves in an old library, warm light through a window, portrait."),
        ("rainy_cafe", "Rainy window", "m", "{p} in a wool sweater at a café window with rain on the glass and warm yellow lights, a notebook and coffee, moody film still."),
        ("surf_dawn", "Surf dawn", "m", "{p} in a wetsuit holding a surfboard on a misty beach at dawn, soft pink light, calm sea, candid portrait."),
        ("greenhouse", "Greenhouse", "m", "{p} in a linen shirt tending plants in a sunny glass greenhouse full of ferns, warm light rays, relaxed portrait."),
        ("skate_park", "Golden skate", "m", "{p} in baggy jeans and a vintage tee holding a skateboard at a concrete skate park at golden hour, film grain, candid."),
        ("vinyl_room", "Vinyl room", "m", "{p} in a cardigan sitting by a record player in a warm room full of plants and vinyl records, soft lamp light, film look."),
    ]),
    ("travel", "tr", "Travel Dreams", [
        ("paris_cafe", "Paris café", "w", "{p} in a striped top and beret at a small Paris café table with a croissant and coffee, Eiffel Tower blurred far behind, soft morning light."),
        ("santorini", "Santorini", "w", "{p} in a flowing white dress on a whitewashed Greek island terrace with blue domes and the sea behind, bright sun, travel photo."),
        ("tokyo_neon", "Tokyo neon night", "w", "{p} in a trench coat on a rainy Tokyo alley at night with glowing neon signs reflected on the wet street, cinematic."),
        ("amalfi_vespa", "Amalfi coast", "w", "{p} in a yellow sundress and sunglasses sitting on a vintage scooter on the Amalfi coast road with lemon trees and sea behind, golden light."),
        ("swiss_train", "Alpine train", "w", "{p} in a cozy red coat at the window of a scenic Swiss mountain train with snowy peaks outside, warm light, travel portrait."),
        ("marrakech", "Marrakech market", "w", "{p} in a light linen outfit in a colorful Marrakech spice market with lanterns and textiles, warm afternoon light, candid."),
        ("nyc_taxi", "New York taxi", "m", "{p} in a dark overcoat hailing a yellow taxi on a New York avenue in winter with steam rising from the street, cinematic."),
        ("iceland_falls", "Iceland waterfall", "m", "{p} in a bright rain jacket standing before a huge Icelandic waterfall with mist and black cliffs, dramatic overcast light."),
        ("venice_canal", "Venice canal", "m", "{p} in a navy jacket on a small stone bridge over a quiet Venice canal with colorful old buildings and gondolas, soft morning light."),
        ("safari_dawn", "Safari dawn", "m", "{p} in khaki safari clothes standing next to an open jeep at sunrise on an African savanna with acacia trees, warm haze."),
        ("bali_rice", "Rice terraces", "m", "{p} in a linen shirt standing on green rice terraces in Bali at sunrise with palm trees and mist, travel photo."),
        ("lisbon_tram", "Lisbon tram", "m", "{p} in a relaxed jacket leaning on a yellow tram stop in Lisbon with tiled buildings and a steep street behind, warm sun."),
    ]),
    ("headshots", "ph", "Pro Headshots", [
        ("corp_grey", "Studio headshot", "w", "A clean professional headshot of {p} in a tailored charcoal blazer against a soft grey studio backdrop, soft key light, confident friendly smile, chest-up."),
        ("founder_office", "Founder portrait", "w", "A startup founder portrait of {p} in a white shirt and blazer in a bright modern office with glass walls and plants softly blurred, natural light."),
        ("creative_loft", "Creative director", "w", "A creative director portrait of {p} in a black turtleneck in a bright loft studio with large windows and a moodboard behind, natural light."),
        ("outdoor_clean", "Outdoor headshot", "w", "A natural outdoor headshot of {p} in a light blazer with soft green park bokeh behind, warm backlight, friendly smile, chest-up."),
        ("doctor_coat", "Doctor portrait", "w", "A friendly professional portrait of {p} in a white medical coat with a stethoscope in a bright clinic hallway softly blurred, warm smile."),
        ("author_photo", "Author photo", "w", "An author photo of {p} in a cozy knit blazer in front of a bookshelf with warm window light, thoughtful smile, shallow depth of field."),
        ("corp_blue", "Blue backdrop", "m", "A clean professional headshot of {p} in a navy suit and white shirt against a soft blue studio backdrop, soft key light, confident smile, chest-up."),
        ("tech_casual", "Tech lead", "m", "A tech lead portrait of {p} in a casual overshirt and a plain tee in a modern office with monitors softly blurred, natural light, relaxed smile."),
        ("lawyer_office", "Lawyer portrait", "m", "A professional portrait of {p} in a dark suit and tie in a wood-paneled office with law books blurred behind, warm light, serious friendly look."),
        ("chef_kitchen", "Chef portrait", "m", "A chef portrait of {p} in a white chef jacket arms crossed in a busy professional kitchen softly blurred, warm light, proud smile."),
        ("creator_desk", "Creator desk", "m", "A content creator portrait of {p} in a hoodie at a desk with a mic, camera and warm LED backdrop softly blurred, friendly smile."),
        ("studio_white", "White backdrop", "m", "A bright commercial headshot of {p} in a light blue shirt against a pure white backdrop, even soft light, natural smile, chest-up."),
    ]),
    ("fantasy", "fs", "Fantasy & Sci-fi", [
        ("elf_queen", "Elf queen", "w", "{p} as an elf queen with a delicate silver crown and pointed ears in a glowing moonlit forest, flowing silver-green gown, cinematic fantasy portrait."),
        ("space_captain", "Space captain", "w", "{p} as a starship captain in a sleek navy uniform on a bridge with large windows showing a nebula, cinematic sci-fi portrait."),
        ("witch_academy", "Wizard school", "w", "{p} in dark school robes and a striped scarf holding a glowing wand in a candlelit castle corridor, magical atmosphere, portrait."),
        ("cyber_street", "Cyberpunk street", "w", "{p} with glowing neon hair streaks and a reflective jacket in a rainy cyberpunk alley with holographic signs, cinematic."),
        ("pirate_captain", "Pirate captain", "w", "{p} as a pirate captain in a long red coat and tricorn hat on a ship deck at sunset with sails behind, cinematic adventure portrait."),
        ("mermaid_cove", "Mermaid cove", "w", "{p} as a mermaid with a shimmering teal tail on rocks at a hidden sea cove with glowing water, soft fantasy light, portrait."),
        ("knight_hero", "Knight", "m", "{p} as a medieval knight in polished armor and a cloak on a misty castle bridge at dawn, cinematic fantasy portrait."),
        ("wizard_tower", "Wizard", "m", "{p} as a wise wizard in deep blue robes holding a glowing staff in a stone tower library full of floating books, magical light."),
        ("mech_pilot", "Mech pilot", "m", "{p} as a mech pilot in a futuristic flight suit and helmet under arm in front of a giant robot in a hangar, cinematic sci-fi."),
        ("vampire_noble", "Vampire noble", "m", "{p} as an elegant vampire noble in a black velvet coat in a candlelit gothic hall, pale skin, moody cinematic portrait."),
        ("steampunk", "Steampunk inventor", "m", "{p} as a steampunk inventor in goggles and a leather vest in a workshop full of brass gears and glowing tubes, warm light."),
        ("space_marine", "Planet explorer", "m", "{p} in a white and orange space exploration suit on a red desert planet with two moons in the sky, helmet off, cinematic."),
    ]),
    ("sports", "sp", "Sports & Fitness", [
        ("sunrise_run", "Sunrise run", "w", "{p} in running gear mid stride on a quiet city bridge at sunrise, golden light, breath visible, dynamic motion portrait."),
        ("yoga_beach", "Beach yoga", "w", "{p} in a calm yoga pose on a mat on a beach at sunrise, soft pink sky and gentle waves, serene portrait."),
        ("boxing_ring", "Boxing gym", "w", "{p} in boxing gloves and a tank top in a gritty boxing gym with a heavy bag, dramatic side light, confident look."),
        ("tennis_court", "Tennis", "w", "{p} in a white tennis dress holding a racket on a sunlit clay court, motion in the pose, bright summer light."),
        ("climb_wall", "Climbing", "w", "{p} climbing an indoor bouldering wall with colorful holds, chalk on the hands, focused look, bright gym light."),
        ("swim_pool", "Pool lane", "w", "{p} in a swim cap and goggles pushed up at the edge of a blue pool lane, water drops, bright morning light, portrait."),
        ("basketball_court", "Basketball", "m", "{p} in a basketball jersey holding a ball on an outdoor court at golden hour with a city skyline behind, cinematic sports portrait."),
        ("soccer_stadium", "Soccer stadium", "m", "{p} in a plain team jersey on a stadium pitch at night under floodlights holding a soccer ball, dramatic light, blurred crowd."),
        ("boxer_gym", "Boxer", "m", "{p} in boxing gloves with tape on the hands in a dim boxing gym, sweat, hard side light, intense portrait."),
        ("trail_runner", "Trail runner", "m", "{p} running a mountain trail at sunrise in a technical vest with pine forest and misty peaks behind, dynamic portrait."),
        ("gym_mirror", "Weight room", "m", "{p} in a fitted tank top in a clean modern gym with rows of dumbbells softly blurred behind, strong light, confident look."),
        ("cycle_city", "City cycling", "m", "{p} in a cycling jacket and helmet on a road bike on a sunny city street, motion blur background, dynamic portrait."),
    ]),
]


class DailyLimit(Exception):
    pass


def generate(prompt: str, out: Path) -> None:
    account, token = os.environ.get("CF_ACCOUNT_ID"), os.environ.get("CF_API_TOKEN")
    if not account or not token:
        sys.exit("Set CF_ACCOUNT_ID and CF_API_TOKEN first.")
    url = f"https://api.cloudflare.com/client/v4/accounts/{account}/ai/run/{MODEL}"
    for attempt in range(1, 6):
        try:
            resp = requests.post(
                url, headers={"Authorization": f"Bearer {token}"},
                files={"prompt": (None, prompt), "width": (None, str(W)), "height": (None, str(H))}, timeout=300,
            )
        except requests.RequestException as e:
            print(f"  ! attempt {attempt} network error: {str(e)[:100]}")
            time.sleep(5 * attempt)
            continue
        if resp.status_code == 429 or ("neurons" in resp.text.lower() and resp.status_code >= 400):
            raise DailyLimit(resp.text[:160])
        if resp.ok:
            break
        if "flagged" in resp.text.lower():
            raise RuntimeError("flagged by the content filter (not retried)")
        print(f"  ! attempt {attempt} failed ({resp.status_code}): {resp.text[:140]}")
        time.sleep(3 * attempt)
    else:
        raise RuntimeError("generation failed")
    data = base64.b64decode(resp.json()["result"]["image"])
    out.parent.mkdir(parents=True, exist_ok=True)
    Image.open(io.BytesIO(data)).convert("RGB").save(out, "JPEG", quality=90)


def jobs():
    for cid, prefix, _title, items in CATS:
        counters = {"w": 0, "m": 0}
        for slug, name, g, scene in items:
            looks = PERSON[g]
            person = looks[counters[g] % len(looks)]
            counters[g] += 1
            yield cid, f"{prefix}_{slug}_{g}", name, g, f"{scene.format(p=person)} {TAIL}"


def register() -> int:
    catalog = json.loads(CATALOG.read_text())
    have = {c["id"]: c for c in catalog["categories"]}
    added = 0
    for cid, prefix, title, items in CATS:
        cat = have.get(cid) or {"id": cid, "title": title, "templates": []}
        if cid not in have:
            # New categories go before the pose-based one, which stays last.
            index = next((i for i, c in enumerate(catalog["categories"]) if c["id"] == "poses"), len(catalog["categories"]))
            catalog["categories"].insert(index, cat)
        known = {t["id"] for t in cat["templates"]}
        for tid_cid, tid, name, g, _ in jobs():
            if tid_cid != cid or tid in known:
                continue
            if (THUMBS / cid / f"{tid}.jpg").exists():
                cat["templates"].append({"id": tid, "name": name, "gender": g, "scene": f"{cid}/{tid}.jpg"})
                added += 1
    CATALOG.write_text(json.dumps(catalog, indent=2, ensure_ascii=False) + "\n")
    return added


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--register", action="store_true")
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--category", nargs="*", default=[])
    args = ap.parse_args()
    if not args.register:
        made = 0
        for cid, tid, name, g, prompt in jobs():
            if args.category and cid not in args.category:
                continue
            out = THUMBS / cid / f"{tid}.jpg"
            if out.exists():
                continue
            if args.limit and made >= args.limit:
                break
            print(f"[{made + 1}] {tid}")
            try:
                generate(prompt, out)
            except DailyLimit as e:
                print(f"daily limit reached: {e}")
                break
            except RuntimeError as e:
                print(f"  skipped {tid}: {e}")
                continue
            made += 1
        print(f"generated {made}")
    print(f"registered {register()} templates")


if __name__ == "__main__":
    main()
