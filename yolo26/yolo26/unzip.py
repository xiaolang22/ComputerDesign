"""Dataset archive extractor.

Supports: .zip, .tar, .tar.gz, .tgz, .tar.bz2, .gz

Examples:
    python unpack_dataset.py --input "D:/data/myset.zip" --output "D:/data/myset"
    python unpack_dataset.py --input "D:/data/archives" --output "D:/data/extracted" --recursive
"""

from __future__ import annotations

import argparse
import gzip
import shutil
import tarfile
import zipfile
from pathlib import Path


SUPPORTED_SUFFIXES = (
    ".zip",
    ".tar",
    ".tar.gz",
    ".tgz",
    ".tar.bz2",
    ".gz",
)

DEFAULT_INPUT = "/root/autodl-tmp/IDO-Video.zip"
DEFAULT_OUTPUT = "/root/autodl-tmp/IDO-Video"


def is_archive(path: Path) -> bool:
    name = path.name.lower()
    return any(name.endswith(s) for s in SUPPORTED_SUFFIXES)


def base_name_without_archive_suffix(path: Path) -> str:
    name = path.name
    lowered = name.lower()
    for suffix in (".tar.gz", ".tar.bz2", ".tgz", ".zip", ".tar", ".gz"):
        if lowered.endswith(suffix):
            return name[: -len(suffix)]
    return path.stem


def extract_one(archive_path: Path, output_root: Path, overwrite: bool) -> None:
    archive_path = archive_path.resolve()
    out_dir = output_root / base_name_without_archive_suffix(archive_path)

    if out_dir.exists():
        if overwrite:
            shutil.rmtree(out_dir)
        else:
            print(f"[SKIP] already exists: {out_dir}")
            return

    out_dir.mkdir(parents=True, exist_ok=True)
    lower = archive_path.name.lower()

    print(f"[EXTRACT] {archive_path} -> {out_dir}")

    if lower.endswith(".zip"):
        with zipfile.ZipFile(archive_path, "r") as zf:
            zf.extractall(out_dir)
        return

    if lower.endswith(".tar") or lower.endswith(".tar.gz") or lower.endswith(".tgz") or lower.endswith(".tar.bz2"):
        with tarfile.open(archive_path, "r:*") as tf:
            tf.extractall(out_dir)
        return

    if lower.endswith(".gz"):
        # Plain .gz (non-tar): output a single decompressed file in out_dir
        target_file = out_dir / archive_path.with_suffix("").name
        with gzip.open(archive_path, "rb") as src, target_file.open("wb") as dst:
            shutil.copyfileobj(src, dst)
        return

    raise ValueError(f"Unsupported archive format: {archive_path}")


def collect_archives(input_path: Path, recursive: bool) -> list[Path]:
    if input_path.is_file():
        return [input_path] if is_archive(input_path) else []
    if input_path.is_dir():
        pattern = "**/*" if recursive else "*"
        return sorted([p for p in input_path.glob(pattern) if p.is_file() and is_archive(p)])
    return []


def main() -> None:
    parser = argparse.ArgumentParser(description="Extract dataset archives.")
    parser.add_argument(
        "--input",
        default=DEFAULT_INPUT,
        help=f"Archive file path or directory containing archives. Default: {DEFAULT_INPUT}",
    )
    parser.add_argument(
        "--output",
        default=DEFAULT_OUTPUT,
        help=f"Output directory root. Default: {DEFAULT_OUTPUT}",
    )
    parser.add_argument("--recursive", action="store_true", help="Recursively scan input directory.")
    parser.add_argument("--overwrite", action="store_true", help="Overwrite existing extracted folders.")
    args = parser.parse_args()

    input_path = Path(args.input).expanduser()
    output_root = Path(args.output).expanduser()
    output_root.mkdir(parents=True, exist_ok=True)

    archives = collect_archives(input_path, recursive=args.recursive)
    if not archives:
        print(f"[ERROR] No supported archives found in: {input_path}")
        return

    print(f"[INFO] Found {len(archives)} archive(s).")
    for ap in archives:
        try:
            extract_one(ap, output_root, overwrite=args.overwrite)
        except Exception as e:  # noqa: BLE001
            print(f"[FAILED] {ap}: {e}")

    print("[DONE] Extraction complete.")


if __name__ == "__main__":
    main()
