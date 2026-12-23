"""Run with: python -m unittest discover -s tools"""

import hashlib
import tempfile
import unittest
from dataclasses import replace
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from threading import Thread

from download_model import (
    FingerprintMismatchError,
    IncompleteDownloadError,
    ModelFile,
    download,
)

CONTENT = b"pretend model"


class DroppingHandler(BaseHTTPRequestHandler):
    """Sends a few of the requested bytes, then closes the connection."""

    bytes_per_connection = 5

    def do_GET(self) -> None:
        start = int(self.headers["Range"].removeprefix("bytes=").removesuffix("-"))
        self.send_response(206)
        self.send_header("Content-Length", str(len(CONTENT) - start))
        self.end_headers()
        self.wfile.write(CONTENT[start : start + self.bytes_per_connection])

    def log_message(self, *args: object) -> None:
        """Keep the test output quiet."""


class DeadHandler(DroppingHandler):
    bytes_per_connection = 0


class DownloadTests(unittest.TestCase):
    def setUp(self) -> None:
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        root = Path(temporary.name)
        self.source = root / "source.onnx"
        self.source.write_bytes(CONTENT)
        self.folder = root / "models"
        self.file = ModelFile(
            name="model.onnx",
            url=self.source.as_uri(),
            size_bytes=len(CONTENT),
            sha256=hashlib.sha256(CONTENT).hexdigest(),
        )

    def test_saves_a_file_with_the_expected_fingerprint(self) -> None:
        download(self.file, self.folder)

        self.assertEqual((self.folder / "model.onnx").read_bytes(), CONTENT)

    def test_refuses_a_damaged_file_and_leaves_nothing_behind(self) -> None:
        self.source.write_bytes(b"damaged model")

        with self.assertRaises(FingerprintMismatchError):
            download(self.file, self.folder)

        self.assertEqual(list(self.folder.iterdir()), [])

    def test_continues_after_dropped_connections(self) -> None:
        download(self.file_served_by(DroppingHandler), self.folder)

        self.assertEqual((self.folder / "model.onnx").read_bytes(), CONTENT)

    def test_gives_up_when_nothing_arrives(self) -> None:
        with self.assertRaisesRegex(IncompleteDownloadError, "0 of 13 bytes"):
            download(self.file_served_by(DeadHandler), self.folder)

        self.assertFalse((self.folder / "model.onnx").exists())

    def test_replaces_a_damaged_file_from_an_earlier_run(self) -> None:
        self.folder.mkdir()
        (self.folder / "model.onnx").write_bytes(b"damaged earlier")

        download(self.file, self.folder)

        self.assertEqual((self.folder / "model.onnx").read_bytes(), CONTENT)

    def test_does_not_download_a_correct_file_again(self) -> None:
        download(self.file, self.folder)
        self.source.unlink()

        download(self.file, self.folder)

        self.assertEqual((self.folder / "model.onnx").read_bytes(), CONTENT)

    def file_served_by(self, handler: type[BaseHTTPRequestHandler]) -> ModelFile:
        server = HTTPServer(("127.0.0.1", 0), handler)
        thread = Thread(target=server.serve_forever)
        thread.start()
        self.addCleanup(server.server_close)
        self.addCleanup(thread.join)
        self.addCleanup(server.shutdown)
        url = f"http://127.0.0.1:{server.server_port}/model.onnx"
        return replace(self.file, url=url)


if __name__ == "__main__":
    unittest.main()
