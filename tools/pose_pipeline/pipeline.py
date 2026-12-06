#!/usr/bin/env python3
"""
Posely pose pipeline: generate -> cut out -> crop -> trace -> anchors.

Reads the generation jobs in tools/pose_pipeline/catalog.json and, for
every job whose files are missing, writes:
  app/src/main/assets/poses/images/<file>.webp     (thumbnail + example photo)
  app/src/main/assets/poses/outlines/<file>.json   (the camera guide)

Image generation uses Cloudflare Workers AI (FLUX.1 schnell, Apache 2.0) on the
free daily allowance. When the daily limit is hit the script stops cleanly;
run it again tomorrow and it continues where it left off.

Usage:
  export CF_ACCOUNT_ID=...   CF_API_TOKEN=...
  python3 pipeline.py                 # generate + process everything missing
  python3 pipeline.py --only-process  # re-trace images you dropped in raw/ yourself
"""
import argparse
import base64
import json
import os
import sys
import time
from pathlib import Path

import cv2
import numpy as np
import requests
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
# The full pose library lives here (upload it to Firebase Storage under poses/);
# export_remote.py copies the few offline poses into the app's assets.
LIBRARY = Path(__file__).resolve().parent / "library"
CATALOG = Path(__file__).resolve().parent / "catalog.json"
RAW = Path(__file__).resolve().parent / "raw"
MODEL_URL = "https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_full/float16/latest/pose_landmarker_full.task"
MODEL_PATH = Path(__file__).resolve().parent / "pose_landmarker_full.task"
# FLUX.2 klein 4B: follows pose instructions far better than FLUX.1 schnell and
# renders portrait sizes, so full-body shots keep their feet. 768x1024 = 6 output
# tiles, about 104 neurons, so roughly 96 images on the 10,000/day free allowance.
CF_MODEL = "@cf/black-forest-labs/flux-2-klein-4b"
GEN_WIDTH, GEN_HEIGHT = 768, 1024
TARGET_ASPECT = 2 / 3  # width / height of every pose photo
OUT_WIDTH = 768
GHOST_WIDTH = 540  # the ghost is see-through, so it needs less detail than the photo


# ---------------------------------------------------------------- generation
class DailyLimitReached(Exception):
    pass


class GenerationFailed(Exception):
    pass


def generate(prompt: str, out: Path) -> None:
    account = os.environ.get("CF_ACCOUNT_ID")
    token = os.environ.get("CF_API_TOKEN")
    if not account or not token:
        sys.exit("Set CF_ACCOUNT_ID and CF_API_TOKEN first (see README).")
    url = f"https://api.cloudflare.com/client/v4/accounts/{account}/ai/run/{CF_MODEL}"
    # Workers AI sometimes answers a valid request with a one-off 400/5xx, so retry
    # a few times before giving up on this image.
    for attempt in range(1, 6):
        # FLUX.2 models take multipart form fields, not a JSON body.
        try:
            resp = requests.post(
                url,
                headers={"Authorization": f"Bearer {token}"},
                files={
                    "prompt": (None, prompt),
                    "width": (None, str(GEN_WIDTH)),
                    "height": (None, str(GEN_HEIGHT)),
                },
                timeout=300,
            )
        except requests.RequestException as e:
            print(f"  ! attempt {attempt} network error: {str(e)[:100]}", flush=True)
            time.sleep(5 * attempt)
            continue
        if resp.status_code == 429 or "neurons" in resp.text.lower() and resp.status_code >= 400:
            raise DailyLimitReached(resp.text[:200])
        if resp.ok:
            break
        print(f"  ! attempt {attempt} failed ({resp.status_code}): {resp.text[:200]}")
        time.sleep(3 * attempt)
    else:
        raise GenerationFailed(resp.text[:200])
    image_b64 = resp.json()["result"]["image"]
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(base64.b64decode(image_b64))


# ---------------------------------------------------------------- cut-out
_session = None


def person_mask(rgb: np.ndarray) -> np.ndarray:
    """0..255 mask of only the people in the image.

    rembg (isnet general) gives crisp edges but keeps the "main object", so a
    bed, pillows or a car seat come along with the person. MediaPipe's pose
    model knows which pixels are a person but has soft edges. Keeping rembg's
    mask only inside MediaPipe's (slightly grown) person area gives both.
    """
    global _session
    from rembg import new_session, remove

    if _session is None:
        _session = new_session("isnet-general-use")
    salient = np.array(remove(Image.fromarray(rgb), session=_session, only_mask=True))
    people = people_area(rgb)
    if people is None:
        return salient  # no person found by MediaPipe: keep rembg's answer
    return np.minimum(salient, people)


def people_area(rgb: np.ndarray):
    """0/255 area covering every person MediaPipe finds, grown a little so hair
    and loose clothes stay in; None when nobody is found."""
    try:
        import mediapipe as mp
        from mediapipe.tasks import python as mp_python
        from mediapipe.tasks.python import vision
    except ImportError:
        return None
    if not MODEL_PATH.exists():
        MODEL_PATH.write_bytes(requests.get(MODEL_URL, timeout=120).content)
    options = vision.PoseLandmarkerOptions(
        base_options=mp_python.BaseOptions(model_asset_path=str(MODEL_PATH)),
        running_mode=vision.RunningMode.IMAGE,
        num_poses=4,  # couples and groups
        output_segmentation_masks=True,
    )
    with vision.PoseLandmarker.create_from_options(options) as detector:
        result = detector.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=np.ascontiguousarray(rgb)))
    if not result.segmentation_masks:
        return None
    area = np.zeros(rgb.shape[:2], dtype=np.float32)
    for m in result.segmentation_masks:
        area = np.maximum(area, m.numpy_view().reshape(rgb.shape[:2]))
    area = (area > 0.35).astype(np.uint8) * 255
    grow = max(9, int(0.02 * max(rgb.shape[:2])))
    area = cv2.dilate(area, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (grow, grow)))
    # Drop specks: keep only regions big enough to be a person.
    n, labels, stats, _ = cv2.connectedComponentsWithStats(area)
    keep = np.zeros_like(area)
    for i in range(1, n):
        if stats[i, cv2.CC_STAT_AREA] > 0.01 * area.size:
            keep[labels == i] = 255
    return keep if keep.any() else None


def crop_box(mask: np.ndarray) -> tuple:
    """2:3 crop around everyone in the mask with breathing room, clamped to the image."""
    h, w = mask.shape
    ys, xs = np.where(mask > 128)
    if len(xs) == 0:
        return 0, 0, w, h
    x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
    bh = (y1 - y0) * 1.12
    bw = max((x1 - x0) * 1.15, bh * TARGET_ASPECT)
    bh = bw / TARGET_ASPECT
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    # Shrink to fit inside the image while keeping 2:3.
    scale = min(1.0, w / bw, h / bh)
    bw, bh = bw * scale, bh * scale
    left = int(np.clip(cx - bw / 2, 0, w - bw))
    top = int(np.clip(cy - bh / 2, 0, h - bh))
    return left, top, int(bw), int(bh)


# ---------------------------------------------------------------- tracing
def smooth_closed(points: np.ndarray, w: float, h: float) -> str:
    """Closed Catmull-Rom spline as cubic Beziers, normalised 0..1 (same as the app's tracer)."""
    p = points.astype(float)
    n = len(p)
    f = lambda v: f"{v:.4f}"
    d = [f"M{f(p[0][0] / w)} {f(p[0][1] / h)}"]
    for i in range(n):
        p0, p1, p2, p3 = p[i - 1], p[i], p[(i + 1) % n], p[(i + 2) % n]
        c1 = p1 + (p2 - p0) / 6
        c2 = p2 - (p3 - p1) / 6
        d.append(
            f"C{f(c1[0] / w)} {f(c1[1] / h)} {f(c2[0] / w)} {f(c2[1] / h)} {f(p2[0] / w)} {f(p2[1] / h)}"
        )
    return " ".join(d) + " Z"


def trace(mask: np.ndarray) -> list:
    """Every person-sized outline (couples and groups get one line each)."""
    h, w = mask.shape
    binary = (mask > 128).astype(np.uint8) * 255
    binary = cv2.morphologyEx(binary, cv2.MORPH_OPEN, np.ones((5, 5), np.uint8))
    binary = cv2.GaussianBlur(binary, (7, 7), 0)
    _, binary = cv2.threshold(binary, 127, 255, cv2.THRESH_BINARY)
    contours, _ = cv2.findContours(binary, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    min_area = 0.02 * w * h
    paths = []
    for c in sorted(contours, key=cv2.contourArea, reverse=True):
        if cv2.contourArea(c) < min_area:
            continue
        eps = 0.0035 * max(w, h)
        approx = cv2.approxPolyDP(c, eps, True)[:, 0, :]
        if len(approx) >= 8:
            paths.append(smooth_closed(approx, w, h))
    return paths


# ---------------------------------------------------------------- anchors
def landmarks(rgb: np.ndarray):
    """MediaPipe pose landmarks of the first person, or None if unavailable."""
    try:
        import mediapipe as mp
        from mediapipe.tasks import python as mp_python
        from mediapipe.tasks.python import vision
    except ImportError:
        return None
    if not MODEL_PATH.exists():
        MODEL_PATH.write_bytes(requests.get(MODEL_URL, timeout=120).content)
    options = vision.PoseLandmarkerOptions(
        base_options=mp_python.BaseOptions(model_asset_path=str(MODEL_PATH)),
        running_mode=vision.RunningMode.IMAGE,
    )
    with vision.PoseLandmarker.create_from_options(options) as detector:
        result = detector.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=np.ascontiguousarray(rgb)))
    return result.pose_landmarks[0] if result.pose_landmarks else None


def anchors_from(lm, mask: np.ndarray) -> dict:
    """Hint anchors in image space ("rightHand" = the hand on the right of the photo)."""
    if lm is not None:
        pt = lambda i: (lm[i].x, lm[i].y)
        mid = lambda a, b: ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
        w1, w2 = pt(15), pt(16)
        right_wrist, left_wrist = (w1, w2) if w1[0] > w2[0] else (w2, w1)
        a = {
            "head": pt(0),
            "rightHand": right_wrist,
            "leftHand": left_wrist,
            "hands": mid(w1, w2),
            "shoulders": mid(pt(11), pt(12)),
            "hips": mid(pt(23), pt(24)),
            "legs": mid(pt(25), pt(26)),
            "feet": mid(pt(27), pt(28)),
        }
    else:
        # Fallback: body proportions inside the person's bounding box.
        h, w = mask.shape
        ys, xs = np.where(mask > 128)
        x0, x1, y0, y1 = xs.min() / w, xs.max() / w, ys.min() / h, ys.max() / h
        cx = (x0 + x1) / 2
        at = lambda fy: y0 + (y1 - y0) * fy
        a = {
            "head": (cx, at(0.08)), "rightHand": (x1, at(0.40)), "leftHand": (x0, at(0.40)),
            "hands": (cx, at(0.40)), "shoulders": (cx, at(0.20)), "hips": (cx, at(0.50)),
            "legs": (cx, at(0.72)), "feet": (cx, at(0.96)),
        }
    return {k: [round(float(v[0]), 4), round(float(v[1]), 4)] for k, v in a.items()}


# ---------------------------------------------------------------- main
def process(raw_path: Path, file_id: str) -> bool:
    rgb = np.array(Image.open(raw_path).convert("RGB"))
    mask = person_mask(rgb)
    left, top, bw, bh = crop_box(mask)
    rgb = rgb[top:top + bh, left:left + bw]
    mask = mask[top:top + bh, left:left + bw]
    paths = trace(mask)
    if not paths:
        print(f"  ! no person found in {raw_path.name}, regenerate it")
        return False
    outline = {
        "version": 1,
        "aspect": round(bw / bh, 4),
        "paths": paths,
        "inner": [],
        "anchors": anchors_from(landmarks(rgb), mask),
    }
    (LIBRARY / "outlines").mkdir(parents=True, exist_ok=True)
    (LIBRARY / "images").mkdir(parents=True, exist_ok=True)
    (LIBRARY / "outlines" / f"{file_id}.json").write_text(json.dumps(outline))
    img = Image.fromarray(rgb)
    img = img.resize((OUT_WIDTH, int(OUT_WIDTH / img.width * img.height)), Image.LANCZOS)
    img.save(LIBRARY / "images" / f"{file_id}.webp", "WEBP", quality=82)
    write_ghost(rgb, mask, file_id)
    return True


def write_ghost(rgb: np.ndarray, mask: np.ndarray, file_id: str) -> None:
    """The camera's "ghost": the person cut out of the photo as a light grey,
    transparent-background image. Same crop as the photo and outline, so all
    three line up; the app sets how see-through it is."""
    from PIL import ImageOps

    grey = ImageOps.autocontrast(Image.fromarray(rgb).convert("L"), cutoff=2)
    grey = grey.point(lambda v: int(90 + v * 0.65))  # lift shadows: a light, hologram-like body
    ghost = Image.merge("RGBA", (grey, grey, grey, Image.fromarray(mask)))
    ghost = ghost.resize((GHOST_WIDTH, int(GHOST_WIDTH / ghost.width * ghost.height)), Image.LANCZOS)
    (LIBRARY / "ghosts").mkdir(parents=True, exist_ok=True)
    ghost.save(LIBRARY / "ghosts" / f"{file_id}.webp", "WEBP", quality=78)


def ghost_only(raw_path: Path, file_id: str) -> None:
    """Rebuild just the ghost for an already processed photo (no generation, no tracing)."""
    rgb = np.array(Image.open(raw_path).convert("RGB"))
    mask = person_mask(rgb)
    left, top, bw, bh = crop_box(mask)
    write_ghost(rgb[top:top + bh, left:left + bw], mask[top:top + bh, left:left + bw], file_id)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--only-process", action="store_true", help="skip generation, process raw/ images")
    parser.add_argument("--limit", type=int, default=0, help="stop after N new images")
    parser.add_argument("--redo", nargs="*", default=[], help="file ids to regenerate")
    parser.add_argument("--category", nargs="*", default=[], help="only these category ids")
    parser.add_argument("--only-generate", action="store_true", help="generate raw/ images, skip cut-out and tracing")
    parser.add_argument("--ghosts", action="store_true", help="only build missing ghosts for processed photos")
    args = parser.parse_args()

    if args.ghosts:
        catalog = json.loads(CATALOG.read_text())
        built = 0
        for job in catalog["generation"]:
            fid = job["file"]
            raw = RAW / f"{fid}.jpg"
            if raw.exists() and (LIBRARY / "images" / f"{fid}.webp").exists() and not (LIBRARY / "ghosts" / f"{fid}.webp").exists():
                ghost_only(raw, fid)
                built += 1
        print(f"Done: {built} ghosts written")
        return

    catalog = json.loads(CATALOG.read_text())
    jobs = catalog["generation"]
    if args.category:
        wanted = {p["id"] for p in catalog["poses"] if p["category"] in args.category}
        jobs = [j for j in jobs if j["pose_id"] in wanted]
    done = 0
    for job in jobs:
        fid = job["file"]
        have = (LIBRARY / "images" / f"{fid}.webp").exists() and (LIBRARY / "outlines" / f"{fid}.json").exists()
        if have and fid not in args.redo:
            continue
        raw = RAW / f"{fid}.jpg"
        if not args.only_process and (not raw.exists() or fid in args.redo):
            print(f"> generating {fid}")
            try:
                generate(job["prompt"], raw)
            except DailyLimitReached as e:
                print(f"Daily free limit reached ({e}). Run again tomorrow; finished files are kept.")
                break
            except GenerationFailed as e:
                print(f"  ! skipped {fid} after 3 attempts: {e}")
                continue
            time.sleep(1)
        if args.only_generate:
            done += raw.exists()
        elif raw.exists():
            print(f"  processing {fid}")
            if process(raw, fid):
                done += 1
        if args.limit and done >= args.limit:
            break
    print(f"Done: {done} poses written to {LIBRARY}")


if __name__ == "__main__":
    main()
