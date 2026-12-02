#!/usr/bin/env python3
"""Rebuild the app's question file from the question bank.

  python3 tools/build_content.py            # writes content/questions.json + the app asset
  python3 tools/build_content.py --check    # CI: fail if the committed files are out of date

Bump CONTENT_VERSION whenever questions are added or changed, so installed apps
that download content know there is something new.
"""
import json, os, subprocess, sys

CONTENT_VERSION = 3
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BANK = os.path.join(ROOT, "question-bank")
OUT = [os.path.join(ROOT, "content", "questions.json"),
       os.path.join(ROOT, "app", "src", "main", "assets", "questions.json")]

subprocess.run([sys.executable, os.path.join(BANK, "tools", "export_mcq.py")], check=True, cwd=BANK)
src = json.load(open(os.path.join(BANK, "exports", "mcq_bank.json")))
keys = ("id", "category", "topic", "difficulty", "question", "options", "answer", "rationale", "status")
bank = {"version": CONTENT_VERSION, "generated": src["generated"], "count": src["count"],
        "items": [{k: q[k] for k in keys} for q in src["items"]]}
text = json.dumps(bank, ensure_ascii=False, separators=(",", ":"))


def comparable(t):
    d = json.loads(t)
    d.pop("generated", None)
    return d


if "--check" in sys.argv:
    stale = [p for p in OUT if not os.path.exists(p) or comparable(open(p).read()) != comparable(text)]
    if stale:
        print("Out of date. Run: python3 tools/build_content.py", stale)
        sys.exit(1)
    print(f"Content OK: {bank['count']} questions, version {CONTENT_VERSION}")
else:
    for p in OUT:
        os.makedirs(os.path.dirname(p), exist_ok=True)
        open(p, "w").write(text)
    print(f"Wrote {bank['count']} questions, content version {CONTENT_VERSION}")
