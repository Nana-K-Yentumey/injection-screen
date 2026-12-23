#!/usr/bin/env python3
"""Download the pinned detector files and check their fingerprints.

Usage:
    python tools/download_model.py              # saves to models/protectai-v2
    python tools/download_model.py --to FOLDER

Files that are already present and correct are not downloaded again. A dropped
connection continues where it stopped, also when the script is started again.
Standard library only, so it runs wherever Python does.
"""

import argparse
import hashlib
import os
import sys
import urllib.error
import urllib.request
from dataclasses import dataclass
from pathlib import Path

CHUNK_BYTES = 1024 * 1024
TIMEOUT_SECONDS = 60
MAX_CONNECTIONS = 20
DEFAULT_FOLDER = Path(__file__).resolve().parent.parent / "models" / "protectai-v2"
BASE_URL = (
    "https://huggingface.co/protectai/deberta-v3-base-prompt-injection-v2"
    "/resolve/69d3788a68e9d6c64b43e78284380a31182651d5/onnx"
)


@dataclass(frozen=True)
class ModelFile:
    name: str
    url: str
    size_bytes: int
    sha256: str


MODEL_FILES = (
    ModelFile(
        name="tokenizer.json",
        url=f"{BASE_URL}/tokenizer.json",
        size_bytes=8_648_886,
        sha256="752fe5f0d5678ad563e1bd2ecc1ddf7a3ba7e2024d0ac1dba1a72975e26dff2f",
    ),
    ModelFile(
        name="model.onnx",
        url=f"{BASE_URL}/model.onnx",
        size_bytes=738_563_188,
        sha256="f0ea7f239f765aedbde7c9e163a7cb38a79c5b8853d3f76db5152172047b228c",
    ),
)


class FingerprintMismatchError(Exception):
    """The downloaded bytes are not the pinned file."""


class IncompleteDownloadError(Exception):
    """The connection kept failing before the whole file arrived."""


def sha256_of(path: Path) -> str:
    with path.open("rb") as file:
        return hashlib.file_digest(file, "sha256").hexdigest()


def size_of(path: Path) -> int:
    return path.stat().st_size if path.exists() else 0


def fetch_rest(file: ModelFile, partial: Path) -> None:
    """Ask the server only for the bytes that are still missing, and add them."""
    request = urllib.request.Request(
        file.url, headers={"Range": f"bytes={size_of(partial)}-"}
    )
    with (
        urllib.request.urlopen(request, timeout=TIMEOUT_SECONDS) as response,
        partial.open("ab") as output,
    ):
        server_sends_only_the_rest = response.status == 206
        if not server_sends_only_the_rest:
            output.truncate(0)
        while chunk := response.read(CHUNK_BYTES):
            output.write(chunk)


def fetch(file: ModelFile, partial: Path) -> None:
    """Reconnect until the file is complete or too many connections have failed."""
    connections = 0
    while size_of(partial) < file.size_bytes:
        if connections == MAX_CONNECTIONS:
            raise IncompleteDownloadError(
                f"{file.name} stopped at {size_of(partial)} of {file.size_bytes} "
                "bytes. Run the script again to continue"
            )
        connections += 1
        try:
            fetch_rest(file, partial)
        except urllib.error.HTTPError:
            raise  # The server refused, for example with 404. Trying again won't help.
        except OSError as error:
            print(f"{file.name}: connection problem ({error})", file=sys.stderr)
        percent = 100 * size_of(partial) // file.size_bytes
        print(f"{file.name}: {percent}% received", flush=True)


def download(file: ModelFile, folder: Path) -> None:
    """Save the file in the folder, but only once its fingerprint is confirmed."""
    target = folder / file.name
    if target.exists() and sha256_of(target) == file.sha256:
        print(f"{file.name}: already downloaded")
        return

    folder.mkdir(parents=True, exist_ok=True)
    partial = folder / f"{file.name}.part"
    print(f"{file.name}: downloading", flush=True)
    fetch(file, partial)
    actual = sha256_of(partial)
    if actual != file.sha256:
        partial.unlink()
        raise FingerprintMismatchError(
            f"{file.name} is damaged or was changed: "
            f"expected {file.sha256}, got {actual}"
        )
    os.replace(partial, target)
    print(f"{file.name}: verified")


def main() -> int:
    parser = argparse.ArgumentParser(description="Download the pinned detector files.")
    parser.add_argument("--to", type=Path, default=DEFAULT_FOLDER, metavar="FOLDER")
    folder = parser.parse_args().to
    try:
        for file in MODEL_FILES:
            download(file, folder)
    except (FingerprintMismatchError, IncompleteDownloadError, OSError) as error:
        print(f"error: {error}", file=sys.stderr)
        return 1
    print(f"Model files are ready in {folder}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
