#!/usr/bin/env python3
"""
Builds compact offline USDA Foundation + SR Legacy assets for Niva:
  - data/usda_foods.json
  - data/usda_version.json
Can be run locally or automatically by GitHub Actions (.github/workflows/update-usda.yml).
"""
import io
import json
import os
import re
import urllib.request
import zipfile

UA = "Mozilla/5.0 (compatible; Google-Agent; +https://developers.google.com/crawling/docs/crawlers-fetchers/google-agent)"
BASE_PAGE = "https://fdc.nal.usda.gov/download-datasets"

USDA_NUM_TO_IFCT = {
    "208": "enerc_kcal",
    "203": "protcnt",
    "205": "choavldf",
    "204": "fatce",
    "291": "fibtg",
    "295": "fibsol",
    "297": "fibins",
    "255": "water",
    "320": "vita",
    "319": "retol",
    "321": "cartb",
    "404": "thia",
    "405": "ribf",
    "406": "nia",
    "410": "pantac",
    "415": "vitb6c",
    "416": "biot",
    "417": "folsum",
    "418": "vitb12",
    "421": "choln",
    "401": "vitc",
    "328": "vitd",
    "323": "vite",
    "430": "vitk",
    "301": "ca",
    "303": "fe",
    "304": "mg",
    "305": "p",
    "306": "k",
    "307": "na",
    "309": "zn",
    "312": "cu",
    "315": "mn",
    "316": "mo",
    "317": "se",
    "606": "fasat",
    "645": "fams",
    "646": "fapu",
    "601": "cholc",
    "269": "fsugar",
    "675": "f18d2cn6",
    "851": "f18d3n3",
    "629": "f20d5n3",
    "621": "f22d6n3",
    "631": "f22d5n3",
    "512": "his",
    "503": "ile",
    "504": "leu",
    "505": "lys",
    "506": "met",
    "507": "cys",
    "508": "phe",
    "509": "tyr",
    "502": "thr",
    "501": "trp",
    "510": "val",
    "511": "arg",
    "513": "ala",
    "514": "asp",
    "515": "glu",
    "516": "gly",
    "517": "pro",
    "518": "ser",
}

# Fallback USDA nutrient numbers used only if primary specific codes are absent
USDA_FALLBACK_NUMS = {
    "957": "enerc_kcal",   # Energy (Atwater General Factors) in newer Foundation Foods
    "958": "enerc_kcal",   # Energy (Atwater Specific Factors) in newer Foundation Foods
    "526": "cys",          # Cysteine (Foundation Foods) when 507 Cystine (SR Legacy) absent
    "293": "fibtg",        # Total dietary fiber (AOAC 2011.25) when 291 absent
    "269.3": "fsugar",     # Sugars, Total (Foundation Foods) when 269 absent
    "959": "vite",         # Vitamin E (Foundation Foods) when 323 absent
    "618": "f18d2cn6",     # Total 18:2 undifferentiated if 675 (18:2 n-6 c,c) absent
    "619": "f18d3n3",      # Total 18:3 undifferentiated if 851 (18:3 n-3 c,c,c) absent
}

def fetch_bytes(url: str) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=60) as resp:
        return resp.read()

def infer_tags(name: str, cat: str) -> str:
    s = f"{name} {cat}".lower()
    if any(k in s for k in ("chicken", "turkey", "beef", "pork", "lamb", "mutton", "veal", "bacon", "ham", "sausage", "duck", "goose", "venison", "meat")):
        return "nonveg"
    if any(k in s for k in ("fish", "salmon", "tuna", "shrimp", "prawn", "crab", "lobster", "sardine", "mackerel", "trout", "cod", "tilapia", "oyster", "clam")):
        return "fishetarian"
    name_l = name.lower()
    if any(k in name_l for k in ("egg", "omelet", "mayonnaise")) and "eggplant" not in name_l:
        return "eggetarian"
    return "vegetarian veg"

def parse_usda_zip(zip_bytes: bytes, source_tag: str):
    out = []
    with zipfile.ZipFile(io.BytesIO(zip_bytes)) as zf:
        json_names = [n for n in zf.namelist() if n.endswith(".json")]
        if not json_names:
            return out
        raw = json.loads(zf.read(json_names[0]).decode("utf-8"))
        foods = raw.get("FoundationFoods") or raw.get("SRLegacyFoods") or []
        for f in foods:
            fdc_id = f.get("fdcId")
            desc = (f.get("description") or "").strip()
            if not fdc_id or not desc:
                continue
            cat = (f.get("foodCategory") or {}).get("description", "USDA")
            vals = {}
            fallbacks = {}
            for fn in f.get("foodNutrients") or []:
                nut = fn.get("nutrient") or {}
                num = str(nut.get("number") or "")
                amt = fn.get("amount")
                if amt is None or amt <= 0:
                    continue
                unit = str(nut.get("unitName") or "g").strip().lower()
                code = USDA_NUM_TO_IFCT.get(num)
                if code:
                    if code == "enerc_kcal":
                        vals["enerc"] = round(float(amt) * 4.184, 3)
                    else:
                        g = float(amt)
                        if unit == "mg":
                            g /= 1000.0
                        elif unit in ("ug", "mcg", "\u00b5g", "\u03bcg"):
                            g /= 1_000_000.0
                        vals[code] = float(f"{g:.6g}")
                elif num in USDA_FALLBACK_NUMS:
                    fb_code = USDA_FALLBACK_NUMS[num]
                    if fb_code == "enerc_kcal":
                        fallbacks.setdefault("enerc", round(float(amt) * 4.184, 3))
                    else:
                        g = float(amt)
                        if unit == "mg":
                            g /= 1000.0
                        elif unit in ("ug", "mcg", "\u00b5g", "\u03bcg"):
                            g /= 1_000_000.0
                        fallbacks.setdefault(fb_code, float(f"{g:.6g}"))
            for k, v in fallbacks.items():
                if k not in vals:
                    vals[k] = v
            # Sum total Omega-3 (ALA + unit-normalized marine EPA 629 + DHA 621 + DPA 631) into facn3
            marine_o3 = vals.get("f20d5n3", 0.0) + vals.get("f22d6n3", 0.0) + vals.get("f22d5n3", 0.0)
            ala = vals.get("f18d3n3", 0.0)
            total_o3 = ala + marine_o3
            if total_o3 > 0.0:
                vals["facn3"] = float(f"{total_o3:.6g}")
            if not vals:
                continue
            out.append({
                "c": f"USDA_{fdc_id}",
                "n": desc,
                "g": f"{source_tag} · {cat}" if cat else source_tag,
                "t": infer_tags(desc, cat),
                "v": vals,
            })
    return out

def main():
    html = fetch_bytes(BASE_PAGE).decode("utf-8", errors="ignore")
    foundation_links = sorted(set(re.findall(r'href="([^"]*foundation_food_json[^"]*\.zip)"', html, re.I)))
    sr_links = sorted(set(re.findall(r'href="([^"]*sr_legacy_food_json[^"]*\.zip)"', html, re.I)))

    if not foundation_links or not sr_links:
        raise SystemExit("Could not find USDA dataset download links.")

    f_url = "https://fdc.nal.usda.gov" + foundation_links[-1]
    sr_url = "https://fdc.nal.usda.gov" + sr_links[-1]
    ver_match = re.search(r'(\d{4}-\d{2}-\d{2})', foundation_links[-1])
    if not ver_match:
        raise SystemExit(f"Could not parse release date from USDA URL: {foundation_links[-1]}")
    f_ver = ver_match.group(1)

    print(f"Downloading Foundation Foods ({f_ver}): {f_url}")
    f_foods = parse_usda_zip(fetch_bytes(f_url), "USDA")
    print(f"  Parsed {len(f_foods)} Foundation foods")

    print(f"Downloading SR Legacy: {sr_url}")
    sr_foods = parse_usda_zip(fetch_bytes(sr_url), "USDA")
    print(f"  Parsed {len(sr_foods)} SR Legacy foods")

    # Foundation Foods take precedence; append SR Legacy
    merged = f_foods + sr_foods
    data_dir = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "data")
    os.makedirs(data_dir, exist_ok=True)

    out_path = os.path.join(data_dir, "usda_foods.json")
    payload = json.dumps(merged, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    with open(out_path, "wb") as gf:
        gf.write(payload)

    ver_path = os.path.join(data_dir, "usda_version.json")
    ver_obj = {
        "version": f_ver,
        "count": len(merged),
        "foundationCount": len(f_foods),
        "srLegacyCount": len(sr_foods),
    }
    with open(ver_path, "w", encoding="utf-8") as vf:
        json.dump(ver_obj, vf, indent=2)

    print(f"Wrote {out_path} ({os.path.getsize(out_path):,} bytes, {len(merged)} foods)")
    print(f"Wrote {ver_path}: {ver_obj}")

if __name__ == "__main__":
    main()
