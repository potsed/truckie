#!/usr/bin/env python3
"""G-NAF owned-pack JSON → ~50 km grid tiles + tile-manifest.json (ATNA-196).

Reads existing compact state packs (same G-NAF rows) and cuts them on the
fixed grid used by AddressTileGrid. No ABS / electorate labels.

Usage:
  python3 tools/gnaf-etl/gnaf_to_tiles.py --self-test

  python3 tools/gnaf-etl/gnaf_to_tiles.py \\
    --state-dir /tmp/gnaf-states \\
    --out-dir /tmp/gnaf-tiles \\
    --version 1.0.0
"""
from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import math
import sys
from decimal import Decimal
from pathlib import Path
from typing import Any, Iterator

TILE_KM = 50.0
ORIGIN_LAT = -44.0
ORIGIN_LON = 112.0
KM_PER_DEG_LAT = 111.32
MID_LAT_DEG = 27.0
LAT_STEP = TILE_KM / KM_PER_DEG_LAT
LON_STEP = TILE_KM / (KM_PER_DEG_LAT * math.cos(math.radians(MID_LAT_DEG)))
GNAF_DATASET_URL = (
    "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc"
)
LICENCE = "CC-BY 4.0 (G-NAF EULA — no bulk mail sending)"
RELEASE_TAG = "address-tiles-v{version}"
REPO = "https://github.com/potsed/truckie"
# GitHub Releases allow 1000 assets. First shard holds the manifest + 999 tiles.
MAX_TILES_ON_FIRST_RELEASE = 999
MAX_TILES_PER_SHARD = 1000


def tile_id_for(lat: float, lon: float) -> str:
    lat_index = math.floor((lat - ORIGIN_LAT) / LAT_STEP)
    lon_index = math.floor((lon - ORIGIN_LON) / LON_STEP)
    return f"g50_{lat_index}_{lon_index}"


def release_tag_for_index(index: int, version: str) -> str:
    base = RELEASE_TAG.format(version=version)
    if index < MAX_TILES_ON_FIRST_RELEASE:
        return base
    shard = 2 + (index - MAX_TILES_ON_FIRST_RELEASE) // MAX_TILES_PER_SHARD
    return f"{base}-{shard}"


def restamp_manifest_urls(manifest: dict[str, Any], version: str) -> dict[str, Any]:
    for index, tile in enumerate(manifest["tiles"]):
        tag = release_tag_for_index(index, version)
        name = f"{tile['tileId']}-gnaf-{version}.json.gz"
        tile["url"] = f"{REPO}/releases/download/{tag}/{name}"
    return manifest


def bbox_for(tile_id: str) -> dict[str, float]:
    _, lat_s, lon_s = tile_id.split("_")
    lat_index = int(lat_s)
    lon_index = int(lon_s)
    min_lat = ORIGIN_LAT + lat_index * LAT_STEP
    min_lon = ORIGIN_LON + lon_index * LON_STEP
    return {
        "minLat": min_lat,
        "minLon": min_lon,
        "maxLat": min_lat + LAT_STEP,
        "maxLon": min_lon + LON_STEP,
    }


def json_default(value: Any) -> Any:
    if isinstance(value, Decimal):
        return float(value)
    raise TypeError(f"Object of type {type(value).__name__} is not JSON serializable")


def normalize_row(row: dict[str, Any]) -> dict[str, Any]:
    out: dict[str, Any] = {}
    for key, value in row.items():
        if isinstance(value, Decimal):
            out[key] = float(value)
        else:
            out[key] = value
    return out


def iter_pack_addresses(path: Path) -> Iterator[dict[str, Any]]:
    opener = gzip.open if path.suffix == ".gz" or path.name.endswith(".json.gz") else open
    with opener(path, "rt", encoding="utf-8") as fh:
        try:
            import ijson  # type: ignore
        except ImportError:
            pack = json.load(fh)
            for row in pack.get("addresses") or []:
                yield row
            return
        for row in ijson.items(fh, "addresses.item"):
            yield row


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def write_tile_gz(
    tile_id: str,
    rows: list[dict[str, Any]],
    version: str,
    out_dir: Path,
) -> Path:
    bbox = bbox_for(tile_id)
    pack = {
        "manifest": {
            "region": tile_id,
            "tileId": tile_id,
            "version": version,
            "schemaVersion": 1,
            "recordCount": len(rows),
            "bbox": bbox,
            "source": {
                "name": "Geoscape G-NAF",
                "url": GNAF_DATASET_URL,
                "licence": LICENCE,
                "retrievedAt": "2026-12-04",
            },
        },
        "addresses": rows,
    }
    out_path = out_dir / f"{tile_id}-gnaf-{version}.json.gz"
    with gzip.open(out_path, "wt", encoding="utf-8") as fh:
        json.dump(pack, fh, separators=(",", ":"), ensure_ascii=False, default=json_default)
    return out_path


def publish_tiles(
    state_dir: Path,
    out_dir: Path,
    version: str,
) -> dict[str, Any]:
    out_dir.mkdir(parents=True, exist_ok=True)
    jsonl_dir = out_dir / "jsonl"
    jsonl_dir.mkdir(parents=True, exist_ok=True)
    counts: dict[str, int] = {}
    sources = sorted(state_dir.glob("*-gnaf-*.json.gz")) + sorted(
        state_dir.glob("*-gnaf-*.json")
    )
    if not sources:
        raise SystemExit(f"No state packs in {state_dir}")
    handles: dict[str, Any] = {}
    try:
        for src in sources:
            print(f"tiling {src.name}", flush=True)
            for row in iter_pack_addresses(src):
                lat = row.get("lat")
                lon = row.get("lon")
                if lat is None or lon is None:
                    continue
                tile_id = tile_id_for(float(lat), float(lon))
                handle = handles.get(tile_id)
                if handle is None:
                    handle = (jsonl_dir / f"{tile_id}.jsonl").open("a", encoding="utf-8")
                    handles[tile_id] = handle
                handle.write(
                    json.dumps(
                        normalize_row(row),
                        separators=(",", ":"),
                        ensure_ascii=False,
                        default=json_default,
                    )
                )
                handle.write("\n")
                counts[tile_id] = counts.get(tile_id, 0) + 1
    finally:
        for handle in handles.values():
            handle.close()

    tiles: list[dict[str, Any]] = []
    for index, tile_id in enumerate(sorted(counts)):
        jsonl_path = jsonl_dir / f"{tile_id}.jsonl"
        rows = [
            json.loads(line)
            for line in jsonl_path.read_text(encoding="utf-8").splitlines()
            if line.strip()
        ]
        gz_path = write_tile_gz(tile_id, rows, version, out_dir)
        bbox = bbox_for(tile_id)
        tag = release_tag_for_index(index, version)
        tiles.append(
            {
                "tileId": tile_id,
                **bbox,
                "version": version,
                "url": f"{REPO}/releases/download/{tag}/{gz_path.name}",
                "bytes": gz_path.stat().st_size,
                "sha256": sha256_file(gz_path),
                "recordCount": len(rows),
            }
        )
        jsonl_path.unlink()
        print(f"wrote {gz_path.name} rows={len(rows)} bytes={gz_path.stat().st_size}", flush=True)
    try:
        jsonl_dir.rmdir()
    except OSError:
        pass

    manifest = {
        "version": version,
        "tileScheme": "grid-50km",
        "tileKm": TILE_KM,
        "licence": LICENCE,
        "gnafRelease": "G-NAF November 2026",
        "source": {
            "name": "Geoscape G-NAF",
            "url": GNAF_DATASET_URL,
            "licence": LICENCE,
            "retrievedAt": "2026-12-04",
        },
        "tiles": tiles,
    }
    manifest_path = out_dir / "tile-manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print(f"manifest tiles={len(tiles)} path={manifest_path}", flush=True)
    return manifest


def run_self_test() -> None:
    kallangur = tile_id_for(-27.25532783, 152.99620218)
    canberra = tile_id_for(-35.19573227, 149.02416681)
    assert kallangur == tile_id_for(-27.25532783, 152.99620218)
    assert kallangur.startswith("g50_")
    assert canberra.startswith("g50_")
    assert kallangur != canberra
    bbox = bbox_for(kallangur)
    assert bbox["minLat"] <= -27.25532783 <= bbox["maxLat"]
    assert bbox["minLon"] <= 152.99620218 <= bbox["maxLon"]

    import tempfile

    fixture = Path(__file__).resolve().parent / "testdata" / "gnaf_national_mini.json"
    raw = json.loads(fixture.read_text(encoding="utf-8"))
    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        state_dir = tmp_path / "states"
        out_dir = tmp_path / "tiles"
        state_dir.mkdir()
        # Build a tiny owned-pack envelope from the national fixture.
        addresses = []
        for row in raw["addresses"]:
            addresses.append(
                {
                    "id": row["gnafPid"],
                    "lat": row["latitude"],
                    "lon": row["longitude"],
                    "formatted": f"{row.get('houseNumber') or ''} {row['street']} {row['locality']}".strip(),
                    "number": str(row.get("houseNumber") or ""),
                    "street": row["street"],
                    "locality": row["locality"],
                    "state": row["state"],
                    "postcode": str(row.get("postcode") or ""),
                    "precision": "house",
                }
            )
        pack = {
            "manifest": {"region": "AU", "version": "0.0.0-test", "recordCount": len(addresses)},
            "addresses": addresses,
        }
        gz = state_dir / "au-gnaf-0.0.0-test.json.gz"
        with gzip.open(gz, "wt", encoding="utf-8") as fh:
            json.dump(pack, fh)
        manifest = publish_tiles(state_dir, out_dir, "0.0.0-test")
        assert manifest["tileScheme"] == "grid-50km"
        assert manifest["licence"].startswith("CC-BY")
        assert len(manifest["tiles"]) >= 2
        ids = {t["tileId"] for t in manifest["tiles"]}
        assert kallangur in ids
        assert canberra in ids
        for tile in manifest["tiles"]:
            assert tile["sha256"]
            assert tile["bytes"] > 0
            assert "dominantSa3Name" not in tile
            asset = out_dir / f"{tile['tileId']}-gnaf-0.0.0-test.json.gz"
            assert asset.is_file()
        assert release_tag_for_index(0, "1.0.0") == "address-tiles-v1.0.0"
        assert release_tag_for_index(998, "1.0.0") == "address-tiles-v1.0.0"
        assert release_tag_for_index(999, "1.0.0") == "address-tiles-v1.0.0-2"
        assert release_tag_for_index(1998, "1.0.0") == "address-tiles-v1.0.0-2"
        assert release_tag_for_index(1999, "1.0.0") == "address-tiles-v1.0.0-3"
        restamped = restamp_manifest_urls(
            {"tiles": [{"tileId": "g50_0_69"}, {"tileId": "g50_11_61"}]},
            "1.0.0",
        )
        assert restamped["tiles"][0]["url"].endswith(
            "/address-tiles-v1.0.0/g50_0_69-gnaf-1.0.0.json.gz"
        )
    print("self-test ok")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--self-test", action="store_true")
    parser.add_argument("--state-dir", type=Path)
    parser.add_argument("--out-dir", type=Path)
    parser.add_argument("--version", default="1.0.0")
    parser.add_argument(
        "--restamp-urls",
        action="store_true",
        help="Rewrite tile URLs in an existing tile-manifest.json for split GitHub releases",
    )
    args = parser.parse_args(argv)
    if args.self_test:
        run_self_test()
        return 0
    if args.restamp_urls:
        if not args.out_dir:
            parser.error("--out-dir is required with --restamp-urls")
        manifest_path = args.out_dir / "tile-manifest.json"
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        restamp_manifest_urls(manifest, args.version)
        manifest_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        print(f"restamped tiles={len(manifest['tiles'])} path={manifest_path}", flush=True)
        return 0
    if not args.state_dir or not args.out_dir:
        parser.error("--state-dir and --out-dir are required unless --self-test")
    publish_tiles(args.state_dir, args.out_dir, args.version)
    return 0


if __name__ == "__main__":
    sys.exit(main())
