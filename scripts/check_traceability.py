#!/usr/bin/env python3
"""Checks that requirements, tests and the traceability matrix do not contradict each other.

It reads three things, using only the standard library:
  - docs/requisitos/ESPECIFICACION_REQUISITOS.md   (the requirement IDs)
  - backend/src/test/kotlin/**/*.kt                (the `// Verifies: REQ-...` comments)
  - docs/trazabilidad/MATRIZ_TRAZABILIDAD.md       (requirement -> tests -> status)

It exits with 1 and prints every problem if:
  1. a test references a requirement that does not exist;
  2. a requirement is missing from the matrix, or the matrix has one that does not exist;
  3. a requirement marked "Sin cobertura" has tests that reference it;
  4. a requirement marked "Verificado" or "Parcial" has no test that references it;
  5. the tests listed in the matrix for a requirement differ from the ones found in the code.

A requirement marked "Sin cobertura" does not make the script fail: the gap is declared.
Usage: python3 scripts/check_traceability.py
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SPEC = ROOT / "docs/requisitos/ESPECIFICACION_REQUISITOS.md"
MATRIX = ROOT / "docs/trazabilidad/MATRIZ_TRAZABILIDAD.md"
TESTS = ROOT / "backend/src/test/kotlin"

REQ_ID = re.compile(r"REQ-[A-Z]+-\d+")


def spec_requirements() -> set:
    ids = set()
    for line in SPEC.read_text(encoding="utf-8").splitlines():
        m = re.match(r"\| (REQ-[A-Z]+-\d+) \|", line)
        if m:
            ids.add(m.group(1))
    return ids


def tests_in_code() -> dict:
    """requirement ID -> set of 'Class#method' that reference it with `// Verifies:`."""
    found = {}
    for path in sorted(TESTS.rglob("*.kt")):
        cls = inner = fun = owner = None
        for line in path.read_text(encoding="utf-8").splitlines():
            m = re.match(r"(?:abstract )?class (\w+)", line)
            if m:
                cls, inner, fun = m.group(1), None, None
            m = re.match(r"\s+inner class (\w+)", line)
            if m:
                inner, fun = m.group(1), None
            m = re.match(r"(\s*)fun `([^`]+)`\(", line) or re.match(r"(\s*)fun (\w+)\(", line)
            if m:
                fun = m.group(2)
                owner = f"{cls}.{inner}" if (inner and len(m.group(1)) > 4) else cls
            m = re.search(r"Verifies: (.*?)(?: \(|$)", line)
            if m:
                label = f"{owner}#{fun}" if fun else str(cls)
                for rid in REQ_ID.findall(m.group(1)):
                    found.setdefault(rid, set()).add(label)
    return found


def matrix_rows() -> dict:
    """requirement ID -> (set of 'Class#method' listed in the matrix, status word)."""
    rows = {}
    for line in MATRIX.read_text(encoding="utf-8").splitlines():
        if not line.startswith("| REQ-"):
            continue
        cells = [c.strip() for c in line.strip().strip("|").split(" | ")]
        rid, tests_cell, state = cells[0], cells[2], cells[4]
        listed = set(re.findall(r"`([^`]+)`", tests_cell)) if tests_cell != "—" else set()
        rows[rid] = (listed, state.split(".")[0].strip())
    return rows


def main() -> int:
    spec = spec_requirements()
    code = tests_in_code()
    matrix = matrix_rows()
    problems = []

    for rid in sorted(set(code) - spec):
        problems.append(f"[1] {rid} is referenced by {sorted(code[rid])} but is not in the specification")
    for rid in sorted(spec - set(matrix)):
        problems.append(f"[2] {rid} is in the specification but not in the matrix")
    for rid in sorted(set(matrix) - spec):
        problems.append(f"[2] {rid} is in the matrix but not in the specification")

    gaps = []
    for rid in sorted(spec & set(matrix)):
        listed, state = matrix[rid]
        in_code = code.get(rid, set())
        if state == "Sin cobertura":
            gaps.append(rid)
            if in_code:
                problems.append(f"[3] {rid} is 'Sin cobertura' in the matrix but tests reference it: {sorted(in_code)}")
        elif state in ("Verificado", "Parcial"):
            if not in_code:
                problems.append(f"[4] {rid} is '{state}' in the matrix but no test references it")
        else:
            problems.append(f"[?] {rid} has an unknown state '{state}' in the matrix")
        if listed != in_code:
            problems.append(
                f"[5] {rid}: matrix lists {sorted(listed - in_code)} that the code does not reference, "
                f"and the code has {sorted(in_code - listed)} that the matrix does not list"
            )

    print(f"Requirements: {len(spec)} | with tests: {len([r for r in spec if code.get(r)])} | "
          f"declared 'Sin cobertura': {len(gaps)} {gaps}")
    if problems:
        print(f"\n{len(problems)} problem(s):")
        for p in problems:
            print(" -", p)
        return 1
    print("Traceability OK: specification, tests and matrix agree.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
