#!/usr/bin/env python3
"""G-NAF → Truckie owned address pack ETL (ATNA-111 / ATNA-115 / ATNA-146).

G-NAF data first only — no multi-dataset merges.
Supports:
  1. OpenAddresses-style G-NAF JSON extracts (id = gnafPid / ADDRESS_DETAIL_PID)
  2. Geoscape G-NAF Core PSV directory (ADDRESS_DETAIL + GEOCODE + STREET_LOCALITY + LOCALITY)

National: filter with --state NSW (etc.), omit --state / use --all-states for AU
coverage. QLD was dogfood-first only. Full state dumps are large — stream/filter;
do not APK-bundle national dumps (bootstrap = tiny multi-state sample only).

Full packs (ATNA-146): emit compact JSON + optional gzip for GitHub Release assets
named `{state}-gnaf-<semver>.json.gz` (matches OwnedAddressPack.statePackSpecs).

Usage:
  python3 tools/gnaf-etl/gnaf_to_owned_pack.py \\
    --input tools/gnaf-etl/testdata/gnaf_openaddresses_mini.json \\
    --state QLD --out /tmp/qld-gnaf.json

  python3 tools/gnaf-etl/gnaf_to_owned_pack.py \\
    --gnaf-dir /path/to/G-NAF/ \\
    --all-states --version 1.0.0 --compact --gzip \\
    --out-dir tools/gnaf-etl/out/full-states

  python3 tools/gnaf-etl/gnaf_to_owned_pack.py --self-test

Docs: docs/owned-address-pack.md
"""
from __future__ import annotations

import argparse
import csv
import gzip
import json
import re
import sys
from pathlib import Path
from typing import Any, Iterable, Iterator

GNAF_DATASET_URL = (
    "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc"
)
GNAF_SOURCE_NAME = "Geoscape G-NAF"
GNAF_ATTRIBUTION = (
    "Incorporates or developed using G-NAF © Geoscape Australia licensed by the "
    "Commonwealth of Australia under the Open Geo-coded National Address File "
    "(G-NAF) End User Licence Agreement."
)
DEFAULT_RETRIEVED = "2026-12-04"
SCHEMA_VERSION = 1
AU_STATES = ["ACT", "NSW", "NT", "QLD", "SA", "TAS", "VIC", "WA"]
UNIT_RE = re.compile(r"(?i)(?:unit\s*|u\.?\s*)?(\d+[A-Za-z]?)")


def unit_digits(raw: str | None) -> str | None:
    if not raw:
        return None
    m = UNIT_RE.search(str(raw).strip())
    return m.group(1) if m else None


def format_address(
    unit: str | None,
    number: str,
    street: str,
    locality: str,
    state: str,
    postcode: str,
) -> str:
    parts = []
    if unit:
        parts.append(f"U{unit}")
    if number:
        parts.append(number)
    parts.extend([p for p in (street, locality, state, postcode) if p])
    return " ".join(parts)


def row_from_openaddresses(raw: dict[str, Any], retrieved_at: str) -> dict[str, Any] | None:
    pid = (raw.get("gnafPid") or raw.get("id") or "").strip()
    if not pid:
        return None
    lat = raw.get("latitude", raw.get("lat"))
    lon = raw.get("longitude", raw.get("lon"))
    if lat is None or lon is None:
        return None
    number = str(raw.get("houseNumber") or raw.get("number") or "").strip()
    street = str(raw.get("street") or "").strip()
    locality = str(raw.get("locality") or "").strip()
    state = str(raw.get("state") or "").strip().upper()
    postcode = str(raw.get("postcode") or "").strip()
    if not street or not locality or not state or not postcode:
        return None
    unit = unit_digits(raw.get("unit"))
    precision = "unit" if unit else "house"
    source = {
        "name": GNAF_SOURCE_NAME,
        "url": GNAF_DATASET_URL,
        "retrievedAt": retrieved_at,
    }
    row: dict[str, Any] = {
        "id": pid,
        "lat": float(lat),
        "lon": float(lon),
        "formatted": format_address(unit, number, street, locality, state, postcode),
        "number": number,
        "street": street,
        "locality": locality,
        "state": state,
        "postcode": postcode,
        "precision": precision,
        "gnafPid": pid,
        "source": source,
    }
    if unit:
        row["unit"] = unit
    return row


def iter_openaddresses_json(path: Path) -> Iterator[dict[str, Any]]:
    data = json.loads(path.read_text(encoding="utf-8"))
    if isinstance(data, list):
        yield from data
        return
    if isinstance(data, dict) and "addresses" in data:
        yield from data["addresses"]
        return
    raise SystemExit(f"Unrecognised JSON shape in {path}")


def find_psv(gnaf_dir: Path, prefix: str) -> Path:
    matches = sorted(gnaf_dir.rglob(f"{prefix}_*.psv")) + sorted(
        gnaf_dir.rglob(f"{prefix}.psv")
    )
    if not matches:
        raise SystemExit(f"Missing {prefix}*.psv under {gnaf_dir}")
    return matches[0]


def find_state_psv(gnaf_dir: Path, state: str, table: str) -> Path:
    """Geoscape Standard layout: `{STATE}_{TABLE}_psv.psv` (Nov 2026+)."""
    state_u = state.upper()
    matches = sorted(gnaf_dir.rglob(f"{state_u}_{table}_psv.psv"))
    if not matches:
        # Older / Core layout without state prefix
        matches = sorted(gnaf_dir.rglob(f"{table}_*.psv")) + sorted(
            gnaf_dir.rglob(f"{table}.psv")
        )
    if not matches:
        raise SystemExit(f"Missing {state_u}_{table}_psv.psv under {gnaf_dir}")
    return matches[0]


def load_psv_map(path: Path, key: str) -> dict[str, dict[str, str]]:
    out: dict[str, dict[str, str]] = {}
    with path.open(newline="", encoding="utf-8", errors="replace") as fh:
        reader = csv.DictReader(fh, delimiter="|")
        for row in reader:
            kid = (row.get(key) or "").strip()
            if kid:
                out[kid] = row
    return out


def load_geocode_latlon(path: Path) -> dict[str, tuple[float, float]]:
    """Compact geocode index — lat/lon only (full-pack memory safety)."""
    out: dict[str, tuple[float, float]] = {}
    with path.open(newline="", encoding="utf-8", errors="replace") as fh:
        reader = csv.DictReader(fh, delimiter="|")
        for row in reader:
            pid = (row.get("ADDRESS_DETAIL_PID") or "").strip()
            if not pid:
                continue
            try:
                out[pid] = (float(row.get("LATITUDE") or ""), float(row.get("LONGITUDE") or ""))
            except ValueError:
                continue
    return out


def load_street_names(path: Path) -> dict[str, str]:
    out: dict[str, str] = {}
    with path.open(newline="", encoding="utf-8", errors="replace") as fh:
        reader = csv.DictReader(fh, delimiter="|")
        for row in reader:
            pid = (row.get("STREET_LOCALITY_PID") or "").strip()
            if not pid:
                continue
            name = (row.get("STREET_NAME") or "").strip()
            stype = (row.get("STREET_TYPE_CODE") or "").strip()
            if name and stype:
                out[pid] = f"{name.title()} {stype.title()}"
            elif name:
                out[pid] = name.title()
    return out


def load_locality_names(path: Path) -> dict[str, tuple[str, str]]:
    """locality_pid → (locality_name_title, primary_postcode)."""
    out: dict[str, tuple[str, str]] = {}
    with path.open(newline="", encoding="utf-8", errors="replace") as fh:
        reader = csv.DictReader(fh, delimiter="|")
        for row in reader:
            pid = (row.get("LOCALITY_PID") or "").strip()
            if not pid:
                continue
            name = (row.get("LOCALITY_NAME") or "").strip().title()
            postcode = (
                row.get("PRIMARY_POSTCODE") or row.get("POSTCODE") or ""
            ).strip()
            out[pid] = (name, postcode)
    return out


def iter_gnaf_state_psv(gnaf_dir: Path, state: str) -> Iterator[dict[str, Any]]:
    """Stream one AU state's Geoscape Standard PSV joins (full pack path)."""
    state_u = state.upper()
    detail_path = find_state_psv(gnaf_dir, state_u, "ADDRESS_DETAIL")
    geocode_path = find_state_psv(gnaf_dir, state_u, "ADDRESS_DEFAULT_GEOCODE")
    street_path = find_state_psv(gnaf_dir, state_u, "STREET_LOCALITY")
    locality_path = find_state_psv(gnaf_dir, state_u, "LOCALITY")

    geocodes = load_geocode_latlon(geocode_path)
    streets = load_street_names(street_path)
    localities = load_locality_names(locality_path)

    with detail_path.open(newline="", encoding="utf-8", errors="replace") as fh:
        reader = csv.DictReader(fh, delimiter="|")
        for detail in reader:
            pid = (detail.get("ADDRESS_DETAIL_PID") or "").strip()
            if not pid:
                continue
            geo = geocodes.get(pid)
            if not geo:
                continue
            lat, lon = geo
            street_pid = (detail.get("STREET_LOCALITY_PID") or "").strip()
            locality_pid = (detail.get("LOCALITY_PID") or "").strip()
            street = streets.get(street_pid, "")
            locality_name, locality_postcode = localities.get(locality_pid, ("", ""))
            number_first = (detail.get("NUMBER_FIRST") or "").strip()
            number_last = (detail.get("NUMBER_LAST") or "").strip()
            number = (
                f"{number_first}-{number_last}"
                if number_first and number_last and number_last != number_first
                else number_first
            )
            flat = (detail.get("FLAT_NUMBER") or "").strip()
            flat_type = (detail.get("FLAT_TYPE_CODE") or "").strip()
            unit = f"{flat_type} {flat}".strip() if flat else None
            yield {
                "gnafPid": pid,
                "houseNumber": number,
                "street": street,
                "unit": unit,
                "latitude": lat,
                "longitude": lon,
                "locality": locality_name,
                "postcode": (detail.get("POSTCODE") or locality_postcode or "").strip(),
                "state": state_u,
            }


def iter_gnaf_core_psv(gnaf_dir: Path) -> Iterator[dict[str, Any]]:
    """Stream Geoscape G-NAF PSV joins (per-state Standard or single-file Core)."""
    # Prefer Nov-2026 Standard per-state files when present.
    sample = list(gnaf_dir.rglob("QLD_ADDRESS_DETAIL_psv.psv")) + list(
        gnaf_dir.rglob("ACT_ADDRESS_DETAIL_psv.psv")
    )
    if sample:
        for state in AU_STATES:
            yield from iter_gnaf_state_psv(gnaf_dir, state)
        return

    detail_path = find_psv(gnaf_dir, "ADDRESS_DETAIL")
    geocode_path = find_psv(gnaf_dir, "ADDRESS_DEFAULT_GEOCODE")
    street_path = find_psv(gnaf_dir, "STREET_LOCALITY")
    locality_path = find_psv(gnaf_dir, "LOCALITY")

    geocodes = load_psv_map(geocode_path, "ADDRESS_DETAIL_PID")
    streets = load_psv_map(street_path, "STREET_LOCALITY_PID")
    localities = load_psv_map(locality_path, "LOCALITY_PID")

    with detail_path.open(newline="", encoding="utf-8", errors="replace") as fh:
        reader = csv.DictReader(fh, delimiter="|")
        for detail in reader:
            pid = (detail.get("ADDRESS_DETAIL_PID") or "").strip()
            if not pid:
                continue
            geo = geocodes.get(pid)
            if not geo:
                continue
            try:
                lat = float(geo.get("LATITUDE") or "")
                lon = float(geo.get("LONGITUDE") or "")
            except ValueError:
                continue
            street_pid = (detail.get("STREET_LOCALITY_PID") or "").strip()
            locality_pid = (detail.get("LOCALITY_PID") or "").strip()
            street_row = streets.get(street_pid, {})
            locality_row = localities.get(locality_pid, {})
            street_name = (street_row.get("STREET_NAME") or "").strip()
            street_type = (street_row.get("STREET_TYPE_CODE") or "").strip()
            if street_type and street_name:
                street = f"{street_name.title()} {street_type.title()}"
            elif street_name:
                street = street_name.title()
            else:
                street = ""
            number_first = (detail.get("NUMBER_FIRST") or "").strip()
            number_last = (detail.get("NUMBER_LAST") or "").strip()
            number = (
                f"{number_first}-{number_last}"
                if number_first and number_last and number_last != number_first
                else number_first
            )
            flat = (detail.get("FLAT_NUMBER") or "").strip()
            flat_type = (detail.get("FLAT_TYPE_CODE") or "").strip()
            unit = f"{flat_type} {flat}".strip() if flat else None
            yield {
                "gnafPid": pid,
                "houseNumber": number,
                "street": street,
                "unit": unit,
                "latitude": lat,
                "longitude": lon,
                "locality": (locality_row.get("LOCALITY_NAME") or "").strip().title(),
                "postcode": (
                    detail.get("POSTCODE")
                    or locality_row.get("PRIMARY_POSTCODE")
                    or locality_row.get("POSTCODE")
                    or ""
                ).strip(),
                "state": (locality_row.get("STATE_ABBREVIATION") or "").strip().upper(),
            }


def filter_rows(
    rows: Iterable[dict[str, Any]],
    *,
    state: str | None,
    locality: str | None,
    postcode: str | None,
) -> list[dict[str, Any]]:
    state_u = state.upper() if state else None
    locality_l = locality.lower() if locality else None
    out: list[dict[str, Any]] = []
    for raw in rows:
        st = str(raw.get("state") or "").upper()
        if state_u and st != state_u:
            continue
        if locality_l and str(raw.get("locality") or "").lower() != locality_l:
            continue
        if postcode and str(raw.get("postcode") or "") != postcode:
            continue
        out.append(raw)
    return out


def build_pack(
    raw_rows: list[dict[str, Any]],
    *,
    region: str,
    version: str,
    generated_at: str,
    retrieved_at: str,
) -> dict[str, Any]:
    addresses: list[dict[str, Any]] = []
    for raw in raw_rows:
        row = row_from_openaddresses(raw, retrieved_at)
        if row is None:
            continue
        addresses.append(row)
    return {
        "manifest": {
            "region": region,
            "version": version,
            "generatedAt": generated_at,
            "schemaVersion": SCHEMA_VERSION,
            "recordCount": len(addresses),
            "source": {
                "name": GNAF_SOURCE_NAME,
                "url": GNAF_DATASET_URL,
                "licence": "CC-BY 4.0 (G-NAF EULA — no bulk mail sending)",
                "attribution": GNAF_ATTRIBUTION,
                "retrievedAt": retrieved_at,
            },
        },
        "addresses": addresses,
    }


def write_pack(
    pack: dict[str, Any],
    out: Path,
    *,
    compact: bool = False,
    gzip_out: bool = False,
) -> Path:
    out.parent.mkdir(parents=True, exist_ok=True)
    if compact:
        payload = json.dumps(pack, separators=(",", ":"), ensure_ascii=False)
    else:
        payload = json.dumps(pack, indent=2, ensure_ascii=False) + "\n"
    target = out
    if gzip_out:
        if target.suffix == ".json":
            target = target.with_suffix(".json.gz")
        elif not str(target).endswith(".json.gz"):
            target = Path(str(target) + ".gz")
        with gzip.open(target, "wt", encoding="utf-8") as fh:
            fh.write(payload)
    else:
        target.write_text(payload, encoding="utf-8")
    return target


def stream_write_pack(
    raw_rows: Iterable[dict[str, Any]],
    *,
    out: Path,
    region: str,
    version: str,
    generated_at: str,
    retrieved_at: str,
    compact: bool = True,
    gzip_out: bool = True,
) -> tuple[Path, int]:
    """Memory-safe full-pack writer: stream addresses, never hold the full list.

    Writes an uncompressed JSON temp with a fixed-width recordCount placeholder,
    patches the count, then optionally gzip-compresses to the Release asset name.
    """
    out.parent.mkdir(parents=True, exist_ok=True)
    target = out
    if gzip_out:
        if target.suffix == ".json":
            target = target.with_suffix(".json.gz")
        elif not str(target).endswith(".json.gz"):
            target = Path(str(target) + ".gz")
    tmp = target.with_suffix(target.suffix + ".partial")
    # Always stream to an uncompressed partial first so we can patch recordCount.
    json_partial = Path(str(tmp) + ".json")
    source = {
        "name": GNAF_SOURCE_NAME,
        "url": GNAF_DATASET_URL,
        "licence": "CC-BY 4.0 (G-NAF EULA — no bulk mail sending)",
        "attribution": GNAF_ATTRIBUTION,
        "retrievedAt": retrieved_at,
    }
    separators = (",", ":") if compact else (", ", ": ")
    count = 0
    with json_partial.open("w", encoding="utf-8") as fh:
        fh.write("{")
        fh.write('"manifest":{')
        fh.write(f'"region":{json.dumps(region, ensure_ascii=False)}{separators[0]}')
        fh.write(f'"version":{json.dumps(version, ensure_ascii=False)}{separators[0]}')
        fh.write(f'"generatedAt":{json.dumps(generated_at, ensure_ascii=False)}{separators[0]}')
        fh.write(f'"schemaVersion":{SCHEMA_VERSION}{separators[0]}')
        fh.write('"recordCount":')
        count_pos = fh.tell()
        fh.write("0".ljust(12))
        fh.write(separators[0])
        fh.write(f'"source":{json.dumps(source, separators=separators, ensure_ascii=False)}')
        fh.write("}")
        fh.write(separators[0])
        fh.write('"addresses":[')
        first = True
        for raw in raw_rows:
            row = row_from_openaddresses(raw, retrieved_at)
            if row is None:
                continue
            if not first:
                fh.write(separators[0])
            first = False
            fh.write(json.dumps(row, separators=separators, ensure_ascii=False))
            count += 1
            if count % 500_000 == 0:
                print(f"  … streamed {count} rows for {region}", flush=True)
        fh.write("]}")
        fh.seek(count_pos)
        fh.write(str(count).ljust(12))

    if gzip_out:
        with json_partial.open("rb") as src, gzip.open(target, "wb", compresslevel=6) as dst:
            while True:
                chunk = src.read(1024 * 1024)
                if not chunk:
                    break
                dst.write(chunk)
        json_partial.unlink(missing_ok=True)
    else:
        json_partial.replace(target)
    tmp.unlink(missing_ok=True)
    return target, count


def human_bytes(n: int) -> str:
    size = float(n)
    for unit in ("B", "KiB", "MiB", "GiB"):
        if size < 1024.0 or unit == "GiB":
            return f"{size:.1f} {unit}" if unit != "B" else f"{int(size)} B"
        size /= 1024.0
    return f"{n} B"


def run_self_test() -> None:
    fixture = Path(__file__).resolve().parent / "testdata" / "gnaf_openaddresses_mini.json"
    raw = filter_rows(
        list(iter_openaddresses_json(fixture)),
        state="QLD",
        locality=None,
        postcode=None,
    )
    pack = build_pack(
        raw,
        region="QLD",
        version="0.0.0-test",
        generated_at=DEFAULT_RETRIEVED,
        retrieved_at=DEFAULT_RETRIEVED,
    )
    assert pack["manifest"]["region"] == "QLD"
    assert pack["manifest"]["recordCount"] == 2
    assert pack["manifest"]["source"]["attribution"] == (
        "Incorporates or developed using G-NAF © Geoscape Australia licensed by the "
        "Commonwealth of Australia under the Open Geo-coded National Address File "
        "(G-NAF) End User Licence Agreement."
    )
    assert all(a["state"] == "QLD" for a in pack["addresses"])
    assert all(a["id"].startswith("GAQLD") for a in pack["addresses"])
    u21 = next(a for a in pack["addresses"] if a["id"] == "GAQLD163067541")
    assert u21["unit"] == "21"
    assert abs(u21["lat"] - (-27.25532783)) < 1e-8
    assert abs(u21["lon"] - 152.99620218) < 1e-8
    assert u21["precision"] == "unit"
    assert "source" in u21 and u21["source"]["url"] == GNAF_DATASET_URL

    national = Path(__file__).resolve().parent / "testdata" / "gnaf_national_mini.json"
    national_raw = list(iter_openaddresses_json(national))
    emitted: dict[str, dict[str, Any]] = {}
    for state in AU_STATES:
        filtered = filter_rows(
            national_raw,
            state=state,
            locality=None,
            postcode=None,
        )
        state_pack = build_pack(
            filtered,
            region=state,
            version="0.0.0-national-test",
            generated_at=DEFAULT_RETRIEVED,
            retrieved_at=DEFAULT_RETRIEVED,
        )
        assert state_pack["manifest"]["region"] == state
        assert state_pack["manifest"]["recordCount"] >= 1
        assert all(a["state"] == state for a in state_pack["addresses"])
        assert all(a["id"].startswith("GA") for a in state_pack["addresses"])
        emitted[state] = state_pack
    assert set(emitted) == set(AU_STATES)
    assert any(a["id"] == "GAQLD163067541" for a in emitted["QLD"]["addresses"])

    # ATNA-146: compact + gzip naming for full Release assets
    import tempfile

    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        gz_path = write_pack(
            emitted["ACT"],
            tmp_path / "act-gnaf-1.0.0.json",
            compact=True,
            gzip_out=True,
        )
        assert gz_path.name == "act-gnaf-1.0.0.json.gz"
        assert gz_path.is_file() and gz_path.stat().st_size > 0
        with gzip.open(gz_path, "rt", encoding="utf-8") as fh:
            roundtrip = json.load(fh)
        assert roundtrip["manifest"]["region"] == "ACT"
        assert roundtrip["manifest"]["recordCount"] >= 1

        streamed, streamed_count = stream_write_pack(
            [
                {
                    "gnafPid": "GAQLD163067541",
                    "houseNumber": "1-31",
                    "street": "Elsie Street",
                    "unit": "UNIT 21",
                    "latitude": -27.25532783,
                    "longitude": 152.99620218,
                    "locality": "Kallangur",
                    "postcode": "4503",
                    "state": "QLD",
                }
            ],
            out=tmp_path / "qld-gnaf-1.0.0.json",
            region="QLD",
            version="1.0.0",
            generated_at=DEFAULT_RETRIEVED,
            retrieved_at=DEFAULT_RETRIEVED,
            compact=True,
            gzip_out=True,
        )
        assert streamed.name == "qld-gnaf-1.0.0.json.gz"
        assert streamed_count == 1
        with gzip.open(streamed, "rt", encoding="utf-8") as fh:
            s = json.load(fh)
        assert s["manifest"]["recordCount"] == 1
        assert s["addresses"][0]["id"] == "GAQLD163067541"
    print("gnaf_to_owned_pack self-test OK")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", type=Path, help="OpenAddresses-style G-NAF JSON")
    parser.add_argument(
        "--gnaf-dir",
        type=Path,
        help="Geoscape G-NAF Core extract directory (PSV files)",
    )
    parser.add_argument(
        "--state",
        default=None,
        help="State filter (ACT…WA). Omit with --all-states, or omit for AU pack",
    )
    parser.add_argument(
        "--all-states",
        action="store_true",
        help="Emit one G-NAF pack per AU state into --out-dir",
    )
    parser.add_argument("--locality", default=None, help="Optional locality filter")
    parser.add_argument("--postcode", default=None, help="Optional postcode filter")
    parser.add_argument(
        "--version",
        default="1.0.0",
        help="Pack semver (full packs default 1.0.0; samples use *-sample)",
    )
    parser.add_argument("--generated-at", default=DEFAULT_RETRIEVED)
    parser.add_argument("--retrieved-at", default=DEFAULT_RETRIEVED)
    parser.add_argument("--out", type=Path, help="Output owned-pack JSON path")
    parser.add_argument(
        "--out-dir",
        type=Path,
        help="Directory for --all-states outputs ({state}-gnaf-{version}.json)",
    )
    parser.add_argument(
        "--compact",
        action="store_true",
        help="Emit minified JSON (Release / full packs)",
    )
    parser.add_argument(
        "--gzip",
        action="store_true",
        help="Also write .json.gz (OwnedAddressPack catalog URLs)",
    )
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args(argv)

    if args.self_test:
        run_self_test()
        return 0

    if bool(args.input) == bool(args.gnaf_dir):
        parser.error("Provide exactly one of --input or --gnaf-dir")
    if args.all_states and args.state:
        parser.error("Use either --all-states or --state, not both")
    if args.all_states and not args.out_dir:
        parser.error("--all-states requires --out-dir")
    if not args.all_states and not args.out:
        parser.error("--out is required unless --self-test or --all-states")

    if args.all_states:
        args.out_dir.mkdir(parents=True, exist_ok=True)
        size_rows: list[tuple[str, int, int, Path]] = []
        for state in AU_STATES:
            # Process one state at a time (Nov 2026 Standard is per-state PSV).
            # Stream-write so NSW/VIC/QLD do not OOM (ATNA-146).
            if args.input:
                raw_iter: Iterable[dict[str, Any]] = (
                    r
                    for r in iter_openaddresses_json(args.input)
                    if str(r.get("state") or "").upper() == state
                    and (
                        args.locality is None
                        or str(r.get("locality") or "").lower() == args.locality.lower()
                    )
                    and (args.postcode is None or str(r.get("postcode") or "") == args.postcode)
                )
            else:
                raw_iter = (
                    r
                    for r in iter_gnaf_state_psv(args.gnaf_dir, state)
                    if (
                        args.locality is None
                        or str(r.get("locality") or "").lower() == args.locality.lower()
                    )
                    and (args.postcode is None or str(r.get("postcode") or "") == args.postcode)
                )
            out = args.out_dir / f"{state.lower()}-gnaf-{args.version}.json"
            written, count = stream_write_pack(
                raw_iter,
                out=out,
                region=state,
                version=args.version,
                generated_at=args.generated_at,
                retrieved_at=args.retrieved_at,
                compact=args.compact or args.gzip,
                gzip_out=args.gzip,
            )
            size_rows.append((state, count, written.stat().st_size, written))
            print(
                f"Wrote {count} G-NAF rows "
                f"region={state} version={args.version} "
                f"size={human_bytes(written.stat().st_size)} → {written}",
                flush=True,
            )
        total_records = sum(r for _, r, _, _ in size_rows)
        total_bytes = sum(b for _, _, b, _ in size_rows)
        print(
            f"Full G-NAF state packs: {len(size_rows)} files, "
            f"{total_records} rows, {human_bytes(total_bytes)} total"
        )
        return 0

    if args.input:
        raw_list: list[dict[str, Any]] = list(iter_openaddresses_json(args.input))
    elif args.state:
        raw_list = list(iter_gnaf_state_psv(args.gnaf_dir, args.state.upper()))
    else:
        raw_list = list(iter_gnaf_core_psv(args.gnaf_dir))

    filtered = filter_rows(
        raw_list,
        state=args.state,
        locality=args.locality,
        postcode=args.postcode,
    )
    region = args.state.upper() if args.state else "AU"
    pack = build_pack(
        filtered,
        region=region,
        version=args.version,
        generated_at=args.generated_at,
        retrieved_at=args.retrieved_at,
    )
    written = write_pack(
        pack,
        args.out,
        compact=args.compact,
        gzip_out=args.gzip,
    )
    print(
        f"Wrote {pack['manifest']['recordCount']} G-NAF rows "
        f"region={region} version={args.version} "
        f"size={human_bytes(written.stat().st_size)} → {written}"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
