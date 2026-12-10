#!/usr/bin/env python3
"""Rename SRG member names (m_12345_ / f_12345_) in decompiled sources to Mojang official names.

Why: the decompiled ACT0 sources come from a production (SRG-named) jar, while the
ModDevGradle dev environment compiles against official names. Class names are already
official in 1.20.1 production jars; only fields and methods need renaming.

Input:
  argv[1]  ForgeGradle/MDG "official" mapping zip that contains fields.csv and methods.csv
           (columns: searge,name,side,desc), e.g.
           ~/.gradle/caches/forge_gradle/mcp_repo/net/minecraft/mapping/1.20.1/mapping-1.20.1-mapping.zip
  argv[2]  source root to rewrite in place (e.g. src/main/java)

Output: rewritten .java files, and a report of SRG tokens that had no mapping
        (non-zero exit when any remain, so the step cannot silently half-succeed).

Boundary: SRG ids are globally unique in 1.20.1, so a token-level replacement is exact;
          identifiers that merely look like SRG names but belong to ACT0 itself would be
          renamed too, which is why unresolved tokens are listed rather than ignored.
"""

import csv
import io
import pathlib
import re
import sys
import zipfile

SRG_TOKEN = re.compile(r"\b([mf]_\d+_)\b")


def load_mapping(zip_path: pathlib.Path) -> dict:
    mapping = {}
    with zipfile.ZipFile(zip_path) as archive:
        for entry in ("fields.csv", "methods.csv"):
            with archive.open(entry) as raw:
                reader = csv.DictReader(io.TextIOWrapper(raw, encoding="utf-8"))
                for row in reader:
                    mapping[row["searge"]] = row["name"]
    return mapping


def main() -> int:
    if len(sys.argv) != 3:
        print(__doc__)
        return 2

    mapping = load_mapping(pathlib.Path(sys.argv[1]))
    source_root = pathlib.Path(sys.argv[2])
    unresolved = {}
    changed_files = 0
    replaced_tokens = 0

    for path in sorted(source_root.rglob("*.java")):
        text = path.read_text(encoding="utf-8")

        def substitute(match):
            nonlocal replaced_tokens
            token = match.group(1)
            name = mapping.get(token)
            if name is None:
                unresolved.setdefault(token, set()).add(str(path))
                return token
            replaced_tokens += 1
            return name

        rewritten = SRG_TOKEN.sub(substitute, text)
        if rewritten != text:
            path.write_text(rewritten, encoding="utf-8")
            changed_files += 1

    print(f"files changed: {changed_files}, tokens replaced: {replaced_tokens}")
    for token, files in sorted(unresolved.items()):
        print(f"UNRESOLVED {token}: {', '.join(sorted(files))}")
    return 1 if unresolved else 0


if __name__ == "__main__":
    sys.exit(main())
