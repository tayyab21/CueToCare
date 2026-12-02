# NCLEX-RN Practice Bank

Original NCLEX-RN-style practice items in app-ready JSON. Independent educational project, not affiliated with NCSBN.

**Current status:** Batch B001 = 100 items (target 5,500). 0 approved; all pending RN-educator review.

| Path | What it is |
|---|---|
| `data/B001.json` | Batch 001 items in the app schema (load this in the app) |
| `index/master_index.json` | One-line index of every item in the bank |
| `schema/question.schema.json` | JSON Schema for all 10 item formats |
| `references/bibliography.json` | Source registry with URLs and publication dates |
| `reports/B001_quality_report.md` | Validation results and distribution for the batch |
| `docs/FOUNDATION.md` | Research strategy, blueprint mapping, distribution plan, templates, validation framework, roadmap, conflicts log |
| `authoring/batch_001/` | Compact source files the batch is built from |
| `tools/build_batch.py` | Builds and validates a batch, updates index and report |
| `tools/review_template.csv` | Sign-off sheet for Stage 2/3 reviewers |
| `engine/cat_practice.py` | Practice CAT engine (educational, not the NCLEX algorithm) |

Rebuild: `pip install jsonschema && python3 tools/build_batch.py B001 authoring/batch_001`
