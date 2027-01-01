#!/usr/bin/env python3
"""Adds up JaCoCo's reports and prints the line coverage of each module as a Markdown table.

    python3 .github/scripts/coverage-summary.py folder-with-reports

A line counts as covered if any report has it covered: the same shared code is in the reports of the Android and
the desktop build, each with the tests that ran on it. Only code in the repository counts, not what Room, Compose
and others generate.
"""
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

MODULES = ("core", "shared", "ui", "app", "desktopApp", "server")
# Files with more untested lines than this are listed.
LISTED_FROM = 15

root = Path(__file__).resolve().parents[2]
module_of = {}
for module in MODULES:
    for file in (root / module / "src").rglob("*.kt"):
        source_set = file.relative_to(root / module / "src").parts[0]
        if "test" not in source_set.lower():
            module_of[file.as_posix().split("/kotlin/")[-1].split("/java/")[-1]] = module

reports = sorted(Path(sys.argv[1]).rglob("*.xml"))
if not reports:
    sys.exit(f"No coverage reports in {sys.argv[1]}")
lines = defaultdict(dict)
for report in reports:
    for package in ET.parse(report).getroot().iter("package"):
        for source in package.findall("sourcefile"):
            name = f"{package.get('name')}/{source.get('name')}"
            if name in module_of:
                for line in source.findall("line"):
                    covered = int(line.get("ci")) > 0
                    lines[name][line.get("nr")] = lines[name].get(line.get("nr"), False) or covered

totals = {module: [0, 0] for module in MODULES}
for name, covered in lines.items():
    totals[module_of[name]][0] += sum(covered.values())
    totals[module_of[name]][1] += len(covered)
empty = [module for module, (_, total) in totals.items() if total == 0]
if empty:
    # A wrong path in the build would otherwise only make the number look better.
    sys.exit(f"No coverage of {', '.join(empty)}")

print("### Unit test coverage\n\n| Module | Lines | Covered |\n|---|---|---|")
for module, (covered, total) in totals.items():
    print(f"| `{module}` | {covered} of {total} | {100 * covered / total:.0f}% |")
covered, total = (sum(column) for column in zip(*totals.values()))
print(f"| **All** | {covered} of {total} | **{100 * covered / total:.0f}%** |")

untested = sorted(((len(c) - sum(c.values()), name) for name, c in lines.items()), reverse=True)
print("\nMost untested lines:\n")
for count, name in untested:
    if count > LISTED_FROM:
        print(f"- {name.rsplit('/', 1)[-1]} (`{module_of[name]}`): {count}")
print("\nDevice tests aren't counted: some of these files are tested there.")
