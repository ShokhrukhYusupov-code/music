"""Read-only publication gate. Never uploads packages or changes repository settings."""
import json
import subprocess
import sys
from pathlib import Path

REPO = "ShokhrukhYusupov-code/music"
CHECK = "Android validation"


def require_ready(head, branch, runs):
    if branch["commit"]["sha"] != head:
        raise ValueError("Local commit is not the remote main tip")
    required = branch.get("protection", {}).get("required_status_checks") or {}
    if not branch.get("protected") or CHECK not in required.get("contexts", []):
        raise ValueError(f"main must require {CHECK}")
    latest = max((run for run in runs if run["head_sha"] == head
                  and run["event"] == "push" and run["head_branch"] == "main"),
                 key=lambda run: run["run_number"], default=None)
    if not latest or latest["conclusion"] != "success" or latest["status"] != "completed":
        raise ValueError("No successful latest Android workflow for this main commit")


def output(*command):
    return subprocess.check_output(command, text=True).strip()


def api(path):
    return json.loads(output("gh", "api", f"repos/{REPO}/{path}"))


def main():
    if output("git", "status", "--porcelain"):
        raise ValueError("Publication requires a clean worktree")
    head = output("git", "rev-parse", "HEAD")
    branch = api("branches/main")
    runs = api(f"actions/workflows/android.yml/runs?branch=main&event=push&head_sha={head}")
    require_ready(head, branch, runs["workflow_runs"])
    subprocess.run(["bash", "scripts/release.sh"], check=True)
    print(f"Release candidate checked for {head}. No files uploaded.")


if __name__ == "__main__":
    import os
    os.chdir(Path(__file__).resolve().parents[1])
    try:
        main()
    except (ValueError, KeyError, OSError, subprocess.CalledProcessError) as error:
        sys.exit(f"Publication blocked: {error}")
