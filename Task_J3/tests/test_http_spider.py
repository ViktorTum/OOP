"""Integration test: python3 tests/test_http_spider.py (JDK 21 required)."""

import collections
import http.server
import json
import pathlib
import shutil
import subprocess
import tempfile
import threading
import unittest


class HttpSpiderTest(unittest.TestCase):
    def test_request_paths_and_duplicates(self):
        requests = collections.Counter()
        foreign_requests = collections.Counter()
        replies = {}

        def handler_for(responses, counts):
            class Handler(http.server.BaseHTTPRequestHandler):
                def do_GET(self):
                    # BaseHTTPRequestHandler normalizes a leading // in self.path.
                    path = self.requestline.split()[1]
                    counts[path] += 1
                    if path not in responses:
                        self.send_error(404)
                        return
                    body = json.dumps(responses[path]).encode()
                    self.send_response(200)
                    self.send_header("Content-Type", "application/json")
                    self.send_header("Content-Length", str(len(body)))
                    self.end_headers()
                    self.wfile.write(body)

                def log_message(self, *_):
                    pass
            return Handler

        foreign = http.server.ThreadingHTTPServer(
            ("127.0.0.1", 0), handler_for({}, foreign_requests))
        double_slash = f"//127.0.0.1:{foreign.server_port}/x"
        replies.update({
            "/": {"message": "root", "successors": [
                "a", "/a", "a//b", "/a//b", double_slash, "/branch",
                "/a#fragment", "encoded%2Fpart?x=1", "/encoded%2Fpart?x=1"]},
            "/a": {"message": "a", "successors": ["/", "/a"]},
            "/a//b": {"message": "double", "successors": ["a"]},
            double_slash: {"message": "same server", "successors": []},
            "/encoded%2Fpart?x=1": {"message": "encoded", "successors": []},
            "/branch": {"message": "branch", "successors": [
                "/a", "a//b", double_slash]},
        })
        origin = http.server.ThreadingHTTPServer(
            ("127.0.0.1", 0), handler_for(replies, requests))
        servers = [origin, foreign]
        threads = [threading.Thread(target=s.serve_forever, daemon=True)
                   for s in servers]
        for thread in threads:
            thread.start()
        try:
            with tempfile.TemporaryDirectory() as classes:
                source = pathlib.Path(__file__).resolve().parents[1] / "src/main/java"
                compiler = ["javac"] if shutil.which("javac") else [
                    "java", "-m", "jdk.compiler/com.sun.tools.javac.Main"]
                subprocess.run([*compiler, "-d", classes, *map(str, source.rglob("*.java"))],
                               check=True)
                result = subprocess.run(
                    ["java", "-cp", classes, "ru.nsu.hoi.spider.HttpSpider",
                     f"http://127.0.0.1:{origin.server_port}"],
                    capture_output=True, text=True, timeout=30, check=True)
            self.assertEqual(requests, collections.Counter({p: 1 for p in replies}))
            self.assertFalse(foreign_requests)
            self.assertEqual(result.stderr, "")
            self.assertEqual(result.stdout.splitlines(),
                             sorted(r["message"] for r in replies.values()))
        finally:
            for server in servers:
                server.shutdown()
                server.server_close()
            for thread in threads:
                thread.join()


if __name__ == "__main__":
    unittest.main()
