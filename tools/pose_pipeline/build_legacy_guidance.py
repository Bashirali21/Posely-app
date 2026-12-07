#!/usr/bin/env python3
"""
Builds data/templates/src/main/assets/template_guidance.json: a written look for every template that has no
`guidance` in Remote Config (the older catalog), so the app can send ONLY the user's photo and describe the
look in words. Sending the template picture as a second reference makes the model hand it back (see
docs/ai-templates-plan.md). This file ships inside the app, so no Remote Config change is needed.

Sources:
  * the 5 original categories (tt_, co_, lf_, ci_, lx_): written here from the template pictures
  * the 8 later categories (hl_, ca_, fe_, ae_, tr_, ph_, fs_, sp_): the prompts in gen_templates.py
  * the "From the poses" templates (po_): the pose descriptions in catalog.json

Run:  .venv/bin/python build_legacy_guidance.py
"""
import json
import re
from pathlib import Path

import gen_templates as gt

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[1] / "data" / "templates" / "src" / "main" / "assets" / "template_guidance.json"
CATALOG = HERE.parents[1] / "remote_config" / "templates.json"

# Same rules as remote_config/for_you.json, so old and new templates are prompted alike.
RULES = {
    "swap": "Make a new photograph of the person in the reference photo. The result must be this same person: keep their exact face shape, eyes, nose, mouth, skin tone, age, gender, hair colour and length, and facial hair. Add no accessories that are not in the reference. Do not beautify or slim. Do not reuse the reference background, clothes or pose. One person, one full-frame image, no collage, no borders (unless the scene description itself asks for frames or a grid), no text. If the scene is a photograph, shoot it on an 85mm lens at f/1.8 with soft flattering light: sharp natural face, healthy skin texture, bright detailed eyes, authentic film color grade. Scene: ",
    "effect": "Edit the reference photo: keep the same person, face, expression, pose, clothes, framing and background exactly as they are, and only apply the effect described below. Add no accessories that are not already visible in the photo (nothing new on the face, head, ears or neck). Do not beautify, slim or change age. One single full-frame image, no collage, no split panels (unless the effect description itself asks for frames or a grid), no watermark."
}

# id -> (mode, look). "the person" stands for whoever's photo was uploaded.
ORIGINAL = {
    "tt_80s_studio_m": ("swap", "A 1980s studio portrait: the person with feathered mullet-style hair in a pastel blazer over a bright tee, soft glam lighting, a laser-grid studio backdrop, glossy period photo look."),
    "tt_70s_disco_m": ("swap", "A 1970s disco photo: the person with full curly hair in an open-collar satin burgundy shirt and a gold chain, a mirror ball and warm club lights behind, grainy flash photo."),
    "tt_90s_yearbook_m": ("swap", "A 1990s school yearbook portrait: the person smiling stiffly in a button-up shirt against a blue laser-pattern backdrop, flat studio flash, slightly soft old print look."),
    "tt_1912_liner_m": ("swap", "A black-and-white photograph from 1912 on the deck of an ocean liner: the person in a flat cap and heavy wool overcoat, sea and railings behind, faded sepia grain."),
    "tt_50s_diner_m": ("swap", "A 1950s American diner photo: the person in a leather jacket beside a glowing arcade machine and a chrome counter, neon signs, warm retro color."),
    "tt_80s_mall_w": ("swap", "A 1980s mall glam portrait: the person with big permed voluminous hair, bright blush and eyeshadow, a turquoise windbreaker, shopping-mall lights, glossy period photo."),
    "tt_60s_mod_w": ("swap", "A 1960s mod portrait: the person with a sleek bob and winged eyeliner in a bold geometric mini dress, a colorful pop-art backdrop, saturated vintage color."),
    "tt_90s_flash_w": ("swap", "A 1990s nightlife flash photo: the person in a silver satin slip dress, direct on-camera flash, a dark club with blurred lights behind, slightly grainy."),
    "tt_20s_flapper_w": ("swap", "A 1920s flapper portrait: the person with finger-waved hair, a beaded headband and long pearls, sepia studio photograph with soft vignette and grain."),
    "tt_y2k_digicam_w": ("swap", "A Y2K digital-camera snapshot: the person in a white baby tee, harsh direct flash, dark background, low-resolution compact camera look with a faint orange date stamp."),
    "co_toy_box_m": ("swap", "A boxed collector action figure of the person: the figure in a leather jacket with a few small accessories, sealed in clear plastic over a blue cardboard backing, clean studio product photo."),
    "co_3d_animated_m": ("effect", "Turn this photo into a 3D animated movie character: smooth stylized cartoon skin, big expressive eyes, a warm cinematic glow; keep the same hairstyle, hair color, clothes and pose."),
    "co_trading_card_m": ("swap", "A holographic fantasy trading card of the person: a heroic armored warrior in an ornate jeweled frame with a shimmering border, dramatic light."),
    "co_comic_cover_m": ("effect", "Redraw this photo as a retro comic book cover illustration: bold ink outlines, halftone shading and flat saturated colors; keep the same person, pose and clothes. No title, no lettering, no speech bubbles."),
    "co_caricature_m": ("effect", "Redraw this photo as a friendly digital caricature: a slightly enlarged head, exaggerated smile and features, clean colorful shading; keep the same hairstyle, hair color and clothes."),
    "co_fashion_doll_w": ("swap", "A fashion doll of the person: a glossy plastic doll in a pink gown with styled hair, displayed in a clear pink toy box, studio product photo."),
    "co_anime_w": ("effect", "Redraw this photo as an anime portrait: soft cel shading, large expressive eyes, cherry blossom petals floating around; keep the same hairstyle, hair color, clothes and pose."),
    "co_sticker_sheet_w": ("effect", "Turn this photo into a sheet of cute cartoon sticker faces: a three-by-three grid of the same person with different expressions, white sticker borders, soft pastel colors."),
    "co_pop_art_w": ("effect", "Turn this photo into a pop-art four-panel portrait: the same face repeated in four high-contrast color treatments with bold outlines and halftone dots."),
    "co_vinyl_figure_w": ("swap", "A designer vinyl collectible figure of the person: a small glossy figure with an oversized head and sunglasses standing on a wooden bookshelf, shallow depth of field."),
    "lf_35mm_park_m": ("swap", "A 35mm film candid of the person laughing in a sunny park, a denim jacket, warm golden light through trees, soft film grain."),
    "lf_mirror_flash_m": ("swap", "A mirror selfie with direct flash: the person in a grey hoodie holding a phone in front of a mirror, a plain room behind, raw flash look."),
    "lf_ultrawide_m": ("swap", "An ultrawide-lens selfie: the person's face close to the camera with slightly stretched perspective, a big smile, a busy city street behind in bright daylight."),
    "lf_blurry_m": ("swap", "A soft, blurry candid film photo of the person standing on a beach at sunset, gentle motion blur and glow, warm tones, dreamy."),
    "lf_polaroid_m": ("swap", "An instant Polaroid photo of the person on a rooftop at sunset, the white-framed print taped to a scratched metal wall, faded warm color."),
    "lf_window_light_w": ("swap", "A soft window-light portrait of the person with natural side light from a window, a calm thoughtful look, muted tones and shallow depth of field."),
    "lf_party_flash_w": ("swap", "A party flash photo of the person laughing in a sparkly top, direct flash, a dark crowded party blurred behind, grainy."),
    "lf_scrapbook_w": ("swap", "A scrapbook collage: a small photo of the person at the center of colorful paper scraps, hand-drawn doodles, stickers and tape on a textured pastel background."),
    "lf_disposable_beach_w": ("swap", "A disposable-camera beach photo of the person in sunglasses, sun-kissed skin, bright flash in daylight, ocean behind, warm film grain."),
    "lf_notes_candid_w": ("swap", "A candid street photo of the person laughing and holding an iced coffee, green trees and soft bokeh behind, natural daylight."),
    "ci_noir_m": ("swap", "A black-and-white film noir still: the person in a trench coat and fedora under a streetlamp, cigarette-free, rain and fog, hard shadows, high contrast."),
    "ci_western_m": ("swap", "A western movie still: the person in a cowboy hat and dusty jacket on an old frontier street at sunset, warm dust in the air, cinematic."),
    "ci_spy_tuxedo_m": ("swap", "A spy movie still: the person in a black tuxedo and bow tie in a grand casino hall with chandeliers, polished cinematic light."),
    "ci_space_m": ("swap", "A space movie still: the person in a white spacesuit holding a helmet beside a spaceship window showing Earth, cool cinematic light."),
    "ci_neon_rain_m": ("swap", "A neon-noir city night: the person in a bomber jacket on a rain-wet street, teal and magenta neon reflections, cinematic cyberpunk mood."),
    "ci_romance_rain_w": ("swap", "A romantic rainy-evening movie still: the person in a trench coat holding an umbrella on a Paris street at dusk, glowing street lamps, wet cobblestones."),
    "ci_scifi_hero_w": ("swap", "A sci-fi heroine movie still: the person in a sleek black bodysuit on a futuristic rooftop with a neon skyline at night, cool cinematic light."),
    "ci_period_w": ("swap", "A period drama movie still: the person in a green velvet gown in a candlelit room with a tall window, warm flickering light, painterly."),
    "ci_thriller_car_w": ("swap", "A thriller movie still: the person sitting tense in a car at night, teal city lights and rain on the windows, cinematic shallow focus."),
    "ci_road_desert_w": ("swap", "A road-movie still: the person in sunglasses leaning on a vintage car on an empty desert road at golden hour, warm cinematic light."),
    "lx_old_money_villa_m": ("swap", "An old-money portrait: the person in a cream cable-knit sweater between stone columns of an Italian villa, warm afternoon light, quiet luxury."),
    "lx_yacht_m": ("swap", "A luxury yacht photo: the person in a navy blazer on the deck of a yacht at sunset, calm sea behind, golden light."),
    "lx_private_jet_m": ("swap", "A private-jet photo: the person in a tailored navy suit standing beside a white jet on the runway, golden hour light."),
    "lx_opera_m": ("swap", "An opera-house portrait: the person in a black tuxedo in front of red velvet seats and gilded balconies, warm theater light."),
    "lx_ski_chalet_m": ("swap", "A luxury ski chalet photo: the person in a grey turtleneck by a stone fireplace, snowy mountains through a big window, warm firelight."),
    "lx_magazine_w": ("swap", "A magazine editorial portrait: the person in a grey tailored blazer against a clean white studio, soft professional light, confident smile, no text."),
    "lx_neo_deco_w": ("swap", "A neo art-deco portrait: the person in a black-and-gold gown in a gilded hall with geometric deco patterns, glamorous warm light."),
    "lx_vamp_w": ("swap", "A dark glamorous portrait: the person in burgundy velvet with deep red lips, candlelit shadows and a moody dark background."),
    "lx_penthouse_w": ("swap", "A penthouse portrait: the person in an elegant satin dress beside floor-to-ceiling windows with a city skyline at dusk, soft warm light."),
    "lx_paris_balcony_w": ("swap", "A Paris balcony portrait: the person in a beige trench coat on a wrought-iron balcony with cream Haussmann buildings behind, soft morning light."),
}

# Cartoon-category looks that restyle the person's own photo; everything else in the catalog builds a new scene.
EFFECT_LATER = {"ca_anime_90s_w", "ca_watercolor_w", "ca_sticker_chibi_w", "ca_pixel_hero_m", "ca_rubber_hose_m", "ca_comic_pop_m", "ca_anime_hero_m"}

# Later categories whose prompt says "Photo of ..." keep the person in "the person" form.


def from_prompt(scene: str) -> str:
    text = scene.replace("{p}", "the person")
    text = re.sub(r"^the person", "The person", text)
    text = re.sub(r"\s+", " ", text).strip()
    return text


def later_categories() -> dict:
    out = {}
    for _cid, prefix, _title, items in gt.CATS:
        for slug, _name, g, scene in items:
            tid = f"{prefix}_{slug}_{g}"
            mode = "effect" if tid in EFFECT_LATER else "swap"
            out[tid] = (mode, from_prompt(scene))
    return out


def poses() -> dict:
    cat = json.loads((HERE / "catalog.json").read_text())
    by_id = {p["id"]: p for p in cat["poses"]}
    templates = json.loads(CATALOG.read_text())
    out = {}
    for category in templates["categories"]:
        if category["id"] != "poses":
            continue
        for t in category["templates"]:
            m = re.match(r"po_(.+)_([wm])$", t["id"])
            if not m or m.group(1) not in by_id:
                continue
            pose = by_id[m.group(1)]
            p = pose["prompt"]
            variant = "women" if m.group(2) == "w" else "men"

            def pick(v):
                return v.get(variant) or next(iter(v.values())) if isinstance(v, dict) else v

            framing = {"full": "Whole body in the frame, head to shoes.", "half": "Framed from the waist up."}.get(pose.get("framing"), "")
            text = (f"A real, unedited phone photo: the person {pick(p['action'])}. They wear {pick(p['outfit'])}. "
                    f"{pick(p['scene']).rstrip('.')}. {framing} Natural light, natural skin texture, no text or watermark.")
            out[t["id"]] = ("swap", re.sub(r"\s+", " ", text).strip())
    return out


def main() -> None:
    entries = {}
    entries.update(ORIGINAL)
    entries.update(later_categories())
    entries.update(poses())
    templates = json.loads(CATALOG.read_text())
    wanted = {t["id"] for c in templates["categories"] for t in c["templates"]}
    missing = sorted(wanted - set(entries))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps({
        "note": "Bundled looks for templates without Remote Config guidance. Built by tools/pose_pipeline/build_legacy_guidance.py.",
        "rules": RULES,
        "templates": {k: {"mode": v[0], "guidance": v[1]} for k, v in sorted(entries.items())},
    }, indent=1, ensure_ascii=False) + "\n")
    print(f"{len(entries)} looks written; templates in the catalog without one: {len(missing)} {missing[:6]}")


if __name__ == "__main__":
    main()
