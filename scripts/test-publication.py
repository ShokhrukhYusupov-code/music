import runpy
import unittest
from pathlib import Path

gate = runpy.run_path(str(Path(__file__).with_name("check-publication.py")))


class PublicationTest(unittest.TestCase):
    def test_signing_files(self):
        blocked = runpy.run_path(str(Path(__file__).with_name("check-signing-files.py")))["forbidden"]
        for name in ["a/b.JKS", "a.p12", "release.pfx", "auth.keystore", "signing.properties", "test.key"]:
            self.assertTrue(blocked(name))
        self.assertFalse(blocked("app/build.gradle.kts"))

    def setUp(self):
        self.branch = dict(commit=dict(sha="abc"), protected=True,
                           protection=dict(required_status_checks=dict(contexts=[gate["CHECK"]])))
        self.run = dict(head_sha="abc", head_branch="main", event="push",
                        run_number=1, status="completed", conclusion="success")

    def test_accept_matching_ci(self):
        gate["require_ready"]("abc", self.branch, [self.run])

    def test_block_unprotected_branch(self):
        with self.assertRaises(ValueError):
            gate["require_ready"]("abc", dict(self.branch, protected=False), [self.run])

    def test_block_missing_wrong_or_failed_ci(self):
        for runs in [[], [dict(self.run, head_sha="other")], [dict(self.run, event="pull_request")],
                     [self.run, dict(self.run, run_number=2, conclusion="failure")]]:
            with self.assertRaises(ValueError):
                gate["require_ready"]("abc", self.branch, runs)


if __name__ == "__main__":
    unittest.main()
