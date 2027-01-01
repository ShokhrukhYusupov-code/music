"""Reject signing material in the Git index, including force-added ignored files."""
from pathlib import PurePosixPath
from subprocess import check_output


def forbidden(path):
    name = PurePosixPath(path.lower()).name
    return name.endswith((".jks", ".p12", ".pfx", ".keystore", ".key")) or name in {
        "keystore.properties", "signing.properties"
    }


if __name__ == "__main__":
    paths = check_output(["git", "ls-files", "-z"]).decode(errors="replace").split("\0")
    if any(forbidden(path) for path in paths):
        raise SystemExit("Signing material found in Git. Remove it from the index before building.")
