#!/usr/bin/env python3
"""Build an app-ready batch from compact authoring files, then validate it.

Usage:  python3 tools/build_batch.py B001 authoring/batch_001
Writes: data/<batch>.json, index/master_index.json, reports/<batch>_quality_report.md
Exit code 1 if any item fails Stage 1 (automated) validation.
"""
import json, sys, re, glob, os, datetime
from collections import Counter
from jsonschema import Draft202012Validator

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TODAY = datetime.date.today().isoformat()

CAT = {"MOC": ("Management of Care", "Safe and Effective Care Environment"),
       "SIPC": ("Safety and Infection Prevention and Control", "Safe and Effective Care Environment"),
       "HPM": ("Health Promotion and Maintenance", "Health Promotion and Maintenance"),
       "PSY": ("Psychosocial Integrity", "Psychosocial Integrity"),
       "BCC": ("Basic Care and Comfort", "Physiological Integrity"),
       "PPT": ("Pharmacological and Parenteral Therapies", "Physiological Integrity"),
       "RRP": ("Reduction of Risk Potential", "Physiological Integrity"),
       "PHA": ("Physiological Adaptation", "Physiological Integrity")}
DIFF = {"B": ("Beginner", -1.5), "I": ("Intermediate", -0.5), "A": ("Advanced", 0.5), "E": ("Expert", 1.5)}
CJF = {"RC": "Recognize Cues", "AC": "Analyze Cues", "PH": "Prioritize Hypotheses",
       "GS": "Generate Solutions", "TA": "Take Action", "EO": "Evaluate Outcomes"}
CJF_ORDER = ["RC", "AC", "PH", "GS", "TA", "EO"]
TYPE = {"sba": "single_best_answer", "mr": "multiple_response", "matrix": "matrix",
        "ordered": "ordered_response", "dnd": "drag_and_drop", "highlight": "highlight_text",
        "cloze": "cloze_dropdown", "bowtie": "bowtie", "trend": "trend", "calc": "medication_calculation"}


def relabel(a):
    """Shuffle option letters so the key position is balanced and ordered-response
    keys are not simply A-B-C-D. Deterministic per item number."""
    import random as _r
    t, r = a["type"], a["resp"]
    if t not in ("sba", "mr", "ordered") and not (t == "trend" and r.get("format") == "mr"):
        return a
    old = list(r["options"])
    rng = _r.Random(a["n"] * 7919)
    letters = [chr(65 + i) for i in range(len(old))]
    if t == "sba":  # rotate the key through A-D across items
        target = letters[a["n"] % len(letters)]
        others = [l for l in letters if l != target]
        rng.shuffle(others)
        mapping = {a["key"]: target}
        mapping.update(dict(zip([o for o in old if o != a["key"]], others)))
    else:
        shuffled = letters[:]
        rng.shuffle(shuffled)
        if t == "ordered" and shuffled == letters:
            shuffled = letters[1:] + letters[:1]
        mapping = dict(zip(old, shuffled))
    a = dict(a)
    a["resp"] = dict(r, options={mapping[k]: r["options"][k] for k in sorted(old, key=lambda k: mapping[k])})
    a["key"] = mapping[a["key"]] if t == "sba" else [mapping[k] for k in a["key"]]
    if t != "ordered":
        a["key"] = a["key"] if t == "sba" else sorted(a["key"])
    a["ri"] = {mapping.get(k, k): v for k, v in a["ri"].items()}
    return a


def opts(d):
    return [{"id": k, "text": v} for k, v in d.items()]


def expand_response(t, r, key):
    """Return (response, correct_answer, scoring) in app schema form."""
    if t in ("sba", "mr", "ordered"):
        resp = {"options": opts(r["options"])}
        ca = [key] if t == "sba" else list(key)
        if t == "sba":
            sc = {"method": "dichotomous", "max_points": 1, "rule": "1 point for the correct option."}
        elif t == "mr":
            sc = {"method": "plus_minus", "max_points": len(ca), "rule": "+1 per correct selection, -1 per incorrect selection, minimum 0."}
        else:
            sc = {"method": "all_or_nothing", "max_points": 1, "rule": "1 point only if the full sequence is correct."}
        return resp, ca, sc
    if t == "matrix":
        multi = r.get("mode") == "multi"
        resp = {"rows": opts(r["rows"]), "columns": opts(r["cols"]),
                "selection": "multiple_per_row" if multi else "single_per_row"}
        ca = {k: (v if isinstance(v, list) else [v]) for k, v in key.items()}
        if multi:
            sc = {"method": "plus_minus", "max_points": sum(len(v) for v in ca.values()),
                  "rule": "+1 per correct cell, -1 per incorrect cell, minimum 0 per row."}
        else:
            sc = {"method": "zero_one_per_target", "max_points": len(ca), "rule": "1 point per correctly answered row."}
        return resp, ca, sc
    if t == "dnd":
        resp = {"tokens": opts(r["tokens"]), "targets": opts(r["targets"])}
        return resp, dict(key), {"method": "zero_one_per_target", "max_points": len(key), "rule": "1 point per correctly filled target."}
    if t == "highlight":
        resp = {"segments": opts(r["segments"])}
        return resp, list(key), {"method": "plus_minus", "max_points": len(key), "rule": "+1 per correct highlight, -1 per incorrect highlight, minimum 0."}
    if t == "cloze":
        resp = {"template": r["template"], "blanks": [{"id": b, "options": opts(o)} for b, o in r["blanks"].items()]}
        return resp, dict(key), {"method": "zero_one_per_target", "max_points": len(key), "rule": "1 point per correctly completed blank."}
    if t == "bowtie":
        resp = {k: opts(r[k]) for k in ("conditions", "actions", "parameters")}
        return resp, dict(key), {"method": "zero_one_per_target", "max_points": 5, "rule": "1 point each: condition (1), actions (2), parameters (2)."}
    if t == "trend":
        inner = r["format"]
        if inner == "mr":
            resp, ca, sc = expand_response("mr", r, key)
            resp["format"] = "multiple_response"
        else:
            resp, ca, sc = expand_response("matrix", r, key)
            resp["format"] = "matrix"
        return resp, ca, sc
    if t == "calc":
        resp = {"unit": r["unit"], "rounding": r["rounding"]}
        return resp, {"value": key["value"], "tolerance": key["tolerance"], "unit": r["unit"]}, {"method": "dichotomous", "max_points": 1, "rule": "1 point if within tolerance after the stated rounding."}
    raise ValueError(t)


def wrong_ids(t, r, key):
    """IDs that must carry an 'incorrect' rationale."""
    if t in ("sba", "mr", "highlight") or (t == "trend" and r.get("format") == "mr"):
        pool = r.get("options") or r.get("segments")
        keyset = {key} if t == "sba" else set(key)
        return [k for k in pool if k not in keyset]
    if t == "ordered":
        return list(r["options"])  # every step needs an explanation of its position
    if t == "matrix" or (t == "trend" and r.get("format") == "matrix"):
        return list(r["rows"])
    if t == "dnd":
        return list(r["tokens"])
    if t == "cloze":
        return [f"{b}.{o}" for b, os_ in r["blanks"].items() for o in os_ if o != key[b]]
    if t == "bowtie":
        chosen = {key["condition"], *key["actions"], *key["parameters"]}
        return [k for g in ("conditions", "actions", "parameters") for k in r[g] if k not in chosen]
    return []


def semantic_checks(q, a, bib):
    """Stage 1 automated checks beyond the JSON schema. Returns list of error strings."""
    e = []
    t, r, key = a["type"], a["resp"], a["key"]
    if t == "sba":
        if len(r["options"]) != 4: e.append("SBA must have 4 options")
        if key not in r["options"]: e.append("key not in options")
    if t in ("mr",) or (t == "trend" and r.get("format") == "mr"):
        if len(r["options"]) < 5: e.append("SATA needs at least 5 options")
        if not set(key) <= set(r["options"]): e.append("key not subset of options")
        if len(key) >= len(r["options"]): e.append("SATA cannot key every option")
    if t == "ordered":
        if sorted(key) != sorted(r["options"]): e.append("ordered key is not a permutation of options")
    if t == "matrix" or (t == "trend" and r.get("format") == "matrix"):
        if set(key) != set(r["rows"]): e.append("every matrix row must be keyed")
        for row, v in key.items():
            for c in (v if isinstance(v, list) else [v]):
                if c not in r["cols"]: e.append(f"matrix key {row}->{c} not a column")
    if t == "dnd":
        if set(key) != set(r["targets"]): e.append("every target must be keyed")
        if not set(key.values()) <= set(r["tokens"]): e.append("dnd key token missing")
    if t == "highlight":
        if not set(key) <= set(r["segments"]): e.append("highlight key not in segments")
    if t == "cloze":
        ph = set(re.findall(r"\{\{(\w+)\}\}", r["template"]))
        if ph != set(r["blanks"]): e.append("cloze placeholders do not match blanks")
        for b, o in key.items():
            if o not in r["blanks"].get(b, {}): e.append(f"cloze key {b}={o} invalid")
    if t == "bowtie":
        if key["condition"] not in r["conditions"]: e.append("bowtie condition invalid")
        if len(set(key["actions"])) != 2 or not set(key["actions"]) <= set(r["actions"]): e.append("bowtie needs 2 valid actions")
        if len(set(key["parameters"])) != 2 or not set(key["parameters"]) <= set(r["parameters"]): e.append("bowtie needs 2 valid parameters")
    if t == "trend" and not a.get("exh"): e.append("trend item needs an exhibit")
    if t == "calc":
        if "formula" not in a: e.append("calc item needs a formula for verification")
        else:
            got = eval(a["formula"], {"__builtins__": {}}, {"round": round})
            if abs(got - key["value"]) > key["tolerance"] + 1e-9:
                e.append(f"calc formula gives {got}, key says {key['value']}")
        if len(a["ri"]) < 2: e.append("calc item needs at least 2 common-error explanations")
    else:
        missing = [w for w in wrong_ids(t, r, key) if w not in a["ri"]]
        if missing: e.append(f"missing incorrect-option rationale for {missing}")
    for ref in a["refs"]:
        if ref not in bib: e.append(f"unknown reference {ref}")
    for f in ("scen", "stem", "rc", "int", "pri", "safe", "know", "take"):
        if len(a.get(f, "").strip()) < 5: e.append(f"field {f} empty")
    return e


def shingles(text, k=4):
    w = re.findall(r"[a-z0-9]+", text.lower())
    return {" ".join(w[i:i + k]) for i in range(max(1, len(w) - k + 1))}


def item_text(a):
    r = a["resp"]
    parts = [a["scen"], a["stem"]]
    for g in ("options", "rows", "segments", "tokens", "conditions", "actions", "parameters"):
        if g in r: parts += list(r[g].values())
    return " ".join(parts)


def main(batch_id, src_dir):
    bib = {s["id"]: s for s in json.load(open(os.path.join(ROOT, "references/bibliography.json")))["sources"]}
    schema = json.load(open(os.path.join(ROOT, "schema/question.schema.json")))
    validator = Draft202012Validator(schema)
    authored = []
    for f in sorted(glob.glob(os.path.join(src_dir, "*.json"))):
        authored += json.load(open(f))
    authored.sort(key=lambda a: a["n"])
    authored = [relabel(a) for a in authored]

    # Load existing items from other batches for cross-batch duplicate detection
    existing = []
    for f in glob.glob(os.path.join(ROOT, "data", "B*.json")):
        if os.path.basename(f) != f"{batch_id}.json":
            existing += json.load(open(f))["items"]

    items, failures = [], {}
    for a in authored:
        cat, group = CAT[a["cat"]]
        diff, b = DIFF[a["diff"]]
        t = a["type"]
        resp, ca, sc = expand_response(t, a["resp"], a["key"])
        cls = "case_study" if a.get("case") else ("ngn_standalone" if t in ("bowtie", "trend") else "knowledge")
        refs = [{"id": r, "title": bib[r]["title"], "url": bib[r]["url"], "publication_date": bib[r]["publication_date"]} for r in a["refs"] if r in bib]
        q = {
            "question_id": f"NCLEX-{a['n']:06d}", "batch_id": batch_id,
            "category": cat, "client_needs_group": group,
            "clinical_subject": a["subj"], "subtopic": a["sub"],
            "difficulty": diff, "difficulty_b": b,
            "question_type": TYPE[t], "item_class": cls,
            "clinical_judgment_function": CJF[a["cjf"]],
            "case_study": ({"case_id": a["case"]["id"], "item_number": a["case"]["item"], "items_in_case": 6} if a.get("case") else None),
            "patient_scenario": a["scen"], "exhibit": a.get("exh"),
            "question": a["stem"], "response": resp, "correct_answer": ca, "scoring": sc,
            "rationale": {"correct": a["rc"], "incorrect": a["ri"]},
            "nursing_intervention": a["int"], "priority_nursing_action": a["pri"],
            "patient_safety_considerations": a["safe"], "relevant_clinical_knowledge": a["know"],
            "exam_takeaway": a["take"],
            "references": refs,
            "source_publication_dates": sorted({x["publication_date"] for x in refs}),
            "last_clinical_review": {"date": TODAY, "reviewer_type": "ai_stage1"},
            "content_validation": {"status": "pending_expert_review", "stage1_ai": "passed",
                                   "stage2_evidence": "pending", "stage3_expert": "pending",
                                   "flags": a.get("flags", [])},
            "tags": [a["cat"], a["cjf"], t],
        }
        errs = semantic_checks(q, a, bib)
        errs += [f"schema: {err.message} at {list(err.path)}" for err in validator.iter_errors(q)]
        if errs:
            q["content_validation"].update(status="needs_revision", stage1_ai="failed")
            failures[q["question_id"]] = errs
        items.append(q)

    # Duplicate detection (within batch and against earlier batches)
    pool = [(q["question_id"], shingles(item_text(a))) for q, a in zip(items, authored)]
    pool += [(x["question_id"], shingles(x["patient_scenario"] + " " + x["question"])) for x in existing]
    dups = []
    for i in range(len(items)):
        for j in range(len(pool)):
            if pool[j][0] <= pool[i][0]: continue
            A, B = pool[i][1], pool[j][1]
            jac = len(A & B) / max(1, len(A | B))
            if jac >= 0.5: dups.append((pool[i][0], pool[j][0], round(jac, 2)))
    for a_id, b_id, _ in dups:
        for q in items:
            if q["question_id"] == b_id:
                q["content_validation"]["flags"].append(f"possible_duplicate_of:{a_id}")

    # Duplicate id check and case study completeness
    ids = [q["question_id"] for q in items] + [x["question_id"] for x in existing]
    dup_ids = [k for k, v in Counter(ids).items() if v > 1]
    cases = {}
    for q, a in zip(items, authored):
        if a.get("case"): cases.setdefault(a["case"]["id"], []).append((a["case"]["item"], a["cjf"]))
    case_errs = {}
    for cid, lst in cases.items():
        lst.sort()
        if [x[1] for x in lst] != CJF_ORDER or [x[0] for x in lst] != list(range(1, 7)):
            case_errs[cid] = f"case items must be 1-6 mapping to {CJF_ORDER}, got {lst}"

    os.makedirs(os.path.join(ROOT, "data"), exist_ok=True)
    out = {"batch_id": batch_id, "generated": TODAY, "schema": "schema/question.schema.json",
           "disclaimer": "Independent educational content. Not affiliated with or endorsed by NCSBN. Not official NCLEX items. Items are pending RN-educator review and must not be presented as approved until Stage 3 passes.",
           "item_count": len(items), "items": items}
    json.dump(out, open(os.path.join(ROOT, "data", f"{batch_id}.json"), "w"), indent=2, ensure_ascii=False)

    # Master index across all batches
    all_items = existing + items
    index = {"generated": TODAY, "total_items": len(all_items),
             "approved_items": sum(1 for x in all_items if x["content_validation"]["status"] == "approved"),
             "items": [{"question_id": x["question_id"], "batch_id": x["batch_id"], "category": x["category"],
                        "question_type": x["question_type"], "difficulty": x["difficulty"],
                        "clinical_judgment_function": x["clinical_judgment_function"],
                        "case_id": (x["case_study"] or {}).get("case_id"),
                        "subtopic": x["subtopic"], "status": x["content_validation"]["status"]}
                       for x in sorted(all_items, key=lambda x: x["question_id"])]}
    json.dump(index, open(os.path.join(ROOT, "index", "master_index.json"), "w"), indent=2)

    # Quality report
    def table(counter, total, title):
        lines = [f"| {title} | Count | % |", "|---|---:|---:|"]
        for k, v in sorted(counter.items(), key=lambda kv: -kv[1]):
            lines.append(f"| {k} | {v} | {100 * v / total:.0f}% |")
        return "\n".join(lines)
    n = len(items)
    rep = [f"# Batch {batch_id} quality report", "", f"Generated {TODAY}. Items in batch: **{n}**. Items in bank: **{len(all_items)}**. Approved (Stage 3 passed): **{index['approved_items']}**.", "",
           "## Stage 1 automated validation", "",
           f"- JSON schema + semantic checks passed: **{n - len(failures)} / {n}**",
           f"- Duplicate IDs: **{len(dup_ids)}**",
           f"- Near-duplicate pairs (4-gram Jaccard ≥ 0.50): **{len(dups)}**" + (" — " + ", ".join(f"{x}~{y} ({j})" for x, y, j in dups) if dups else ""),
           f"- Case studies complete (6 items, CJMM order): **{len(cases) - len(case_errs)} / {len(cases)}**",
           f"- Calculation items re-computed from formula: **{sum(1 for a in authored if a['type']=='calc')}** checked",
           f"- Single-best-answer key positions: **{dict(sorted(Counter(a['key'] for a in authored if a['type']=='sba').items()))}**", ""]
    if failures:
        rep += ["### Failures", ""] + [f"- {k}: {'; '.join(v)}" for k, v in failures.items()] + [""]
    if case_errs:
        rep += ["### Case study errors", ""] + [f"- {k}: {v}" for k, v in case_errs.items()] + [""]
    flagged = [(q["question_id"], q["content_validation"]["flags"]) for q in items if q["content_validation"]["flags"]]
    rep += ["## Items flagged for reviewer attention", ""] + ([f"- {i}: {', '.join(f)}" for i, f in flagged] or ["- none"]) + [""]
    rep += ["## Distribution", "", table(Counter(q["category"] for q in items), n, "Client Needs category"), "",
            table(Counter(q["difficulty"] for q in items), n, "Difficulty"), "",
            table(Counter(q["question_type"] for q in items), n, "Question type"), "",
            table(Counter(q["clinical_judgment_function"] for q in items), n, "CJMM function"), "",
            table(Counter(q["item_class"] for q in items), n, "Item class"), "",
            "## Stages 2 and 3", "",
            "All items are `pending_expert_review`. Stage 2 (independent evidence check against the cited sources) and Stage 3 (licensed RN educator sign-off) have **not** been performed. Use `tools/review_template.csv` to record those reviews; only items passing both may be set to `approved`.", ""]
    open(os.path.join(ROOT, "reports", f"{batch_id}_quality_report.md"), "w").write("\n".join(rep))

    print(f"{batch_id}: {n} items, {len(failures)} failed, {len(dups)} near-dups, {len(case_errs)} case errors, {len(dup_ids)} dup ids")
    for k, v in failures.items(): print(" ", k, v)
    for k, v in case_errs.items(): print(" ", k, v)
    for d in dups: print("  dup?", d)
    return 1 if failures or case_errs or dup_ids else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2]))
