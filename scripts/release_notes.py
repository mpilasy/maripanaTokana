#!/usr/bin/env python3
# SPDX-FileCopyrightText: Orinasa Njarasoa
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Print the CHANGELOG.md notes for a version. Fail if the version has no notes.

A beta (YYYY.MM.DD.NN-betaMM) has no CHANGELOG.md entry: CHANGELOG.md lists only stable
versions, and each entry has the changes since the stable version before it. For a beta,
this prints a fixed note.

Usage: release_notes.py VERSION   (for example 2026.12.04.03 or v2026.12.04.03)
"""
import re
import sys

CHANGELOG_PATH = "CHANGELOG.md"
BETA = re.compile(r"^(.+)-beta\d{2}$")


def beta_notes(version):
    """The fixed note for a beta, or None when the version is not a beta."""
    m = BETA.match(version)
    if not m:
        return None
    return (f"Beta of {m.group(1)}, for testing. It is not a stable version.\n\n"
            f"CHANGELOG.md lists the changes when {m.group(1)} is released.")


def notes_for(version, changelog):
    """The text of the '## [VERSION]' section, without its heading, or None."""
    m = re.search(
        rf"^## \[{re.escape(version)}\][^\n]*\n(.*?)(?=^## |\Z)",
        changelog,
        re.MULTILINE | re.DOTALL,
    )
    if not m:
        return None
    text = m.group(1).strip()
    return text or None


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__.strip())
    version = sys.argv[1].removeprefix("v")
    notes = beta_notes(version)
    if notes is None:
        with open(CHANGELOG_PATH) as f:
            notes = notes_for(version, f.read())
    if notes is None:
        sys.exit(f"{CHANGELOG_PATH} has no notes for {version}: add a '## [{version}]' section")
    print(notes)


if __name__ == "__main__":
    main()
