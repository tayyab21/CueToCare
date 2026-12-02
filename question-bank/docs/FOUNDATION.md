# NCLEX-RN Practice Bank: Foundation Plan

Independent educational project. Not affiliated with or endorsed by NCSBN. No official or proprietary NCLEX items are reproduced. All items are original.

**Status at 2026-11-29:** Batch B001 built (100 items, 1 unfolding case study). 100 of 5,500 target items exist. **0 items are approved**: all are `pending_expert_review` because Stages 2 and 3 of validation require human reviewers.

---

## 1. Research strategy

**Source tiers.** Items cite only sources that were actually located and checked. The registry is `references/bibliography.json`.

| Tier | Use | Examples in registry |
|---|---|---|
| 1. Official exam documents | Blueprint, item formats, CJMM | NCSBN 2026 NCLEX-RN Test Plan |
| 2. Government / regulatory | Infection control, safety, law | CDC/HICPAC, NIOSH, OSHA, CMS (eCFR) |
| 3. Professional guidelines | Clinical standards | SSC 2026, AHA 2025 BLS, ADA Standards 2026, NCSBN/ANA delegation, ISMP high-alert list, The Joint Commission |
| 4. Peer-reviewed references | Pathophysiology, pharmacology | NCBI Bookshelf (StatPearls), PubMed-indexed guidelines |
| 5. Secondary / news | Only to detect changes, never as the sole basis for a fact | Healio (immunization schedule split) |

**Rules followed.** Public pages only; no paywalls bypassed; no copying of commercial question banks; original wording; each reference records the date the source states (or `not_stated`) and the date accessed.

**Currency check per batch.** Before writing a batch, search for guideline updates in that domain from the last 24 months. Any change goes in the conflicts log (section 10) and affected items get a flag.

**Clinical-value policy.** Reference ranges are written as "about" or "commonly" values with a note that laboratories differ. Medication doses appear only as a *prescribed* value inside a scenario (for calculation practice), never as a dosing recommendation.

## 2. Official blueprint (2026 NCLEX-RN Test Plan, effective April 1, 2026)

| Client Needs category | Official range | Bank target (midpoint) | Items of 5,500 |
|---|---|---:|---:|
| Management of Care | 15–21% | 18% | 990 |
| Safety and Infection Prevention and Control | 10–16% | 13% | 715 |
| Health Promotion and Maintenance | 6–12% | 9% | 495 |
| Psychosocial Integrity | 6–12% | 9% | 495 |
| Basic Care and Comfort | 6–12% | 9% | 495 |
| Pharmacological and Parenteral Therapies | 13–19% | 16% | 880 |
| Reduction of Risk Potential | 9–15% | 12% | 660 |
| Physiological Adaptation | 11–17% | 14% | 770 |

Exam structure per the 2026 plan: 85–150 items, 5-hour limit; the minimum-length exam has 52 content items, 18 case-study items (3 cases × 6), and 15 unscored pretest items; about 10% stand-alone clinical judgment items (bow-tie, trend). Integrated processes: Caring, Clinical Judgment, Communication and Documentation, Culture and Spirituality, Nursing Process, Teaching/Learning.

## 3. Curriculum mapping

The requested domains map onto the eight categories. Each domain is a module in the app; each item carries one primary category.

| Domain | Primary categories | Core topics |
|---|---|---|
| Fundamentals | BCC, SIPC, MOC | Hygiene, mobility, elimination, vital signs, asepsis, documentation |
| Adult health / med-surg | PHA, RRP, PPT | Body-system disorders (section 11 of the brief), periop |
| Critical care & emergency | PHA, RRP, MOC | Shock, sepsis, trauma, ventilation, triage, disaster |
| Pediatrics | HPM, PHA, PPT | Growth and development, immunization principles, peds dosing safety, peds emergencies |
| Maternal–newborn | HPM, PHA, RRP | Prenatal, complications, labor, postpartum, newborn assessment |
| Psychiatric | PSY, SIPC, PPT | Therapeutic communication, disorders, crisis, psychotropic safety |
| Community health | HPM, SIPC | Screening, epidemiology, outbreaks, home safety |
| Pharmacology | PPT | Classes, high-alert drugs, antidotes, IV therapy, calculations |
| Pathophysiology, A&P | PHA, RRP | Embedded in every clinical item's `relevant_clinical_knowledge` |
| Clinical judgment | All | CJMM tagging on every item; case studies |
| Patient safety, infection prevention | SIPC | Precautions, falls, restraints, equipment, error prevention |
| Ethics, leadership, management | MOC | Delegation, prioritization, legal, ethics, advocacy, QI |

## 4. Question distribution plan (5,500 items)

**Difficulty:** Beginner 20% (1,100), Intermediate 40% (2,200), Advanced 30% (1,650), Expert 10% (550).

**Item class:** ~124 unfolding case studies × 6 items (~744, 13.5%); ~550 stand-alone bow-tie and trend items (10%); ~4,200 knowledge items.

**Format targets (whole bank):**

| Format | Target | Items |
|---|---:|---:|
| Single best answer | 35% | 1,925 |
| Multiple response (SATA) | 18% | 990 |
| Matrix / grid | 10% | 550 |
| Cloze / drop-down | 8% | 440 |
| Highlight text | 6% | 330 |
| Drag and drop | 5% | 275 |
| Bow-tie | 5% | 275 |
| Trend | 5% | 275 |
| Ordered response | 4% | 220 |
| Medication calculation | 4% | 220 |

Priority/delegation, patient-safety, and lab-interpretation items are *content* types, tracked by `subtopic` and `tags`, and appear across all formats.

**CJMM:** every item carries one function; across the bank each function should be at least 12%. B001 is skewed toward Take Action (38%) and single best answer (54%); B002–B006 will be weighted toward NGN formats and Recognize Cues / Evaluate Outcomes to rebalance.

## 5. Database schema

Full JSON Schema: `schema/question.schema.json` (draft 2020-12). One shared envelope; `response` and `correct_answer` change shape by `question_type`, so no format is forced into an MCQ structure.

Mapping to the 22 required fields: 1 `question_id` · 2 `category` · 3 `clinical_subject` · 4 `subtopic` · 5 `difficulty` · 6 `question_type` · 7 `patient_scenario` (+ `exhibit`) · 8 `question` · 9 `response` · 10 `correct_answer` · 11 `rationale.correct` · 12 `rationale.incorrect` (every wrong option, row, token, segment, blank choice or unchosen bow-tie choice) · 13 `nursing_intervention` · 14 `priority_nursing_action` · 15 `patient_safety_considerations` · 16 `relevant_clinical_knowledge` · 17 `exam_takeaway` · 18 `references` · 19 `source_publication_dates` · 20 `last_clinical_review` · 21 `content_validation` · 22 `clinical_judgment_function`.

Extra fields for the app: `batch_id`, `client_needs_group`, `difficulty_b` (for the CAT engine), `item_class`, `case_study {case_id, item_number}`, `scoring {method, max_points, rule}`, `tags`.

**Response shapes**

| Type | `response` | `correct_answer` | Scoring |
|---|---|---|---|
| single_best_answer | `options[]` | `["B"]` | 0/1 |
| multiple_response | `options[]` | `["A","C"]` | +/− |
| ordered_response | `options[]` | full sequence | all-or-nothing |
| matrix | `rows[]`, `columns[]`, `selection` | `{row: [col…]}` | 0/1 per row (single) or +/− (multi) |
| drag_and_drop | `tokens[]`, `targets[]` | `{target: token}` | 0/1 per target |
| highlight_text | `segments[]` | `["S2","S5"]` | +/− |
| cloze_dropdown | `template` with `{{B1}}`, `blanks[]` | `{B1: "a"}` | 0/1 per blank |
| bowtie | `conditions[]`, `actions[]`, `parameters[]` | `{condition, actions[2], parameters[2]}` | 0/1 per target (max 5) |
| trend | `exhibit` (time series) + inner `format` (multiple_response or matrix) | per inner format | per inner format |
| medication_calculation | `unit`, `rounding` | `{value, tolerance, unit}` | 0/1 |

## 6. Authoring templates

Items are written in a compact form (`authoring/batch_NNN/*.json`) and expanded by `tools/build_batch.py`. Short keys: `n, cat, subj, sub, diff, type, cjf, scen, exh, stem, resp, key, rc, ri, int, pri, safe, know, take, refs, flags, case, formula`.

```json
{"n":1,"cat":"MOC","subj":"Delegation","sub":"…","diff":"B","type":"sba","cjf":"TA",
 "scen":"…","stem":"…","resp":{"options":{"A":"…","B":"…","C":"…","D":"…"}},"key":"A",
 "rc":"why A is right","ri":{"B":"why wrong","C":"…","D":"…"},
 "int":"…","pri":"…","safe":"…","know":"…","take":"…","refs":["NCSBN-ANA-DELEG-2019"]}
```

Format-specific `resp`/`key` patterns:

- **mr** `resp.options` ≥5; `key` list; `ri` for each unkeyed option.
- **matrix** `resp {rows, cols, mode:"single"|"multi"}`; `key {R1:"C2"}` or `{R1:["C1","C2"]}`; `ri` for every row.
- **ordered** `resp.options`; `key` full order; `ri` explains each step's position.
- **dnd** `resp {tokens, targets}`; `key {target: token}`; `ri` for every token.
- **highlight** `resp.segments`; `key` list; `ri` for each unkeyed segment.
- **cloze** `resp {template:"… {{B1}} …", blanks:{B1:{a,b,c}}}`; `key {B1:"a"}`; `ri` keyed `B1.b`, `B1.c`.
- **bowtie** `resp {conditions, actions, parameters}`; `key {condition, actions[2], parameters[2]}`; `ri` for every unchosen choice.
- **trend** `exh {title, columns, rows}` + `resp.format:"mr"|"matrix"`.
- **calc** `resp {unit, rounding}`; `key {value, tolerance}`; `formula` (re-computed by the validator); `ri` lists ≥2 common errors.
- **case study** add `"case":{"id":"CS-0001","item":1..6}`; items 1–6 must map to RC, AC, PH, GS, TA, EO in order.

## 7. Validation framework

| Stage | Who | Checks | Recorded as |
|---|---|---|---|
| 1. Automated + AI | `build_batch.py` and the authoring model | JSON schema; key IDs exist; SBA has 4 options; SATA ≥5 options and not all keyed; ordered key is a permutation; every matrix row / dnd target / cloze blank keyed; bow-tie 1-2-2; rationale for every incorrect choice; references exist in registry; calculation re-computed from formula; case study has 6 items in CJMM order; duplicate IDs; near-duplicates (4-gram Jaccard ≥ 0.50, also across earlier batches) | `stage1_ai: passed/failed` |
| 2. Evidence verification | Reviewer other than the author (nurse, pharmacist or trained research assistant) | Open each cited source; confirm each factual claim; confirm currency; resolve flags | `stage2_evidence` + `tools/review_template.csv` |
| 3. Expert review | Licensed RN educator or clinical SME | Clinical accuracy, one defensible key, distractor plausibility, NCLEX relevance, entry-level appropriateness, bias/clarity | `stage3_expert` |

**Publishing rule:** the app shows an item as approved only when `status = "approved"`, which requires Stages 1–3 all `passed`. Pending items may be shown in a clearly labelled "beta" mode, or hidden, at the operator's choice.

**Re-review triggers:** a cited guideline is updated; a learner reports an error; item statistics look abnormal (e.g., p-value > 0.95 or < 0.15, or negative point-biserial once data exist); 24 months since last review.

## 8. Batch roadmap

B001 = 100 items (pilot of all formats). B002–B028 = 200 items each. Total 5,500. Each clinical batch (B004–B024) includes 3 unfolding case studies and ~10 bow-tie/trend items.

| Batch | Focus | Status |
|---|---|---|
| B001 | Management of Care I, Safety & Infection Prevention I, format pilot, case CS-0001 (sepsis) | **Built, pending review** |
| B002 | Management of Care II: delegation, prioritization, legal/ethical, leadership | Next |
| B003 | Safety & Infection Prevention II: precautions, emergency preparedness, home/community safety | |
| B004 | Pharmacology I: cardiovascular, anticoagulants, antidotes | |
| B005 | Pharmacology II: endocrine, renal, electrolytes, IV therapy, blood products | |
| B006 | Pharmacology III: neuro/psych, pain/opioids, anti-infectives, oncology + calculation set | |
| B007 | Cardiovascular | |
| B008 | Respiratory | |
| B009 | Neurological | |
| B010 | Endocrine | |
| B011 | Renal, fluids, electrolytes, ABGs | |
| B012 | Gastrointestinal, hepatic, nutrition | |
| B013 | Hematology, oncology, immunology | |
| B014 | Musculoskeletal, integumentary, burns | |
| B015 | Shock, trauma, critical care, emergency | |
| B016 | Maternal I: prenatal, antepartum complications | |
| B017 | Maternal II: intrapartum, postpartum, newborn | |
| B018 | Pediatrics I: growth and development, immunization principles, safety | |
| B019 | Pediatrics II: conditions and emergencies | |
| B020 | Psychiatric I: communication, disorders | |
| B021 | Psychiatric II: crisis, substance use, psychotropic safety | |
| B022 | Health promotion, community and public health | |
| B023 | Basic care and comfort, palliative care | |
| B024 | Reduction of risk: labs, diagnostics, procedures, perioperative | |
| B025–B027 | NGN case-study collections (20 cases each) + stand-alone bow-tie/trend | |
| B028 | Gap fill to blueprint; assemble full-length mock exams | |

**Supporting deliverables:** pharmacology database entries built alongside B004–B006; lab-values reference alongside B011 and B024; glossary and flashcards generated from each batch's `exam_takeaway` and `relevant_clinical_knowledge` fields; mock exams assembled after B010, B020 and B028.

## 9. Exam simulation (practice CAT)

`engine/cat_practice.py` is a Rasch-model practice engine: MAP ability estimate, picks the item closest to current ability within the blueprint category furthest below target, stops at 60–130 items when the 95% interval clears the practice standard. Difficulty values are provisional until real learner data allow calibration. **It is not the NCLEX algorithm** and its result is not a prediction of passing. Timed quizzes, topic practice, review of wrong answers, bookmarks and weak-area analytics are filters over `index/master_index.json` plus per-learner response logs (app side).

## 10. Conflicts and currency log

| ID | Topic | Finding | Handling |
|---|---|---|---|
| CF-001 | Test plan naming | 2026 plan renames category 2 "Safety and Infection Prevention and Control"; percentages unchanged from 2023 | Schema uses the 2026 name |
| CF-002 | C. difficile hand hygiene | CDC now states ABHS remains preferred unless hands are visibly soiled, with soap and water advised during outbreaks; many NCLEX texts teach soap and water for all C. difficile care | B001 item 51 set in an outbreak context and flagged; SME to decide teaching stance |
| CF-003 | Sepsis | SSC 2026 (published 2026-03-23) replaces most of SSC 2021; balanced crystalloids suggested over 0.9% saline; post-resuscitation fluid removal suggested | Items cite SSC-2026, keep to core principles, flagged for full-text check |
| CF-004 | U.S. childhood immunizations | From January 2026 the CDC and AAP schedules differ | Immunization items (B018) teach principles shared by both and are flagged |
| CF-005 | Patient identification | For the 2026 hospital program The Joint Commission lists two-identifier requirements under National Performance Goals | Content unchanged; citation notes the renumbering |
| CF-006 | Infant CPR | AHA 2025 drops two-finger infant compressions | Applies to pediatric batches |
| CF-007 | Exam length | The 2026 test plan states 85–150 items; some prep sites still quote other ranges | Follow the official document |

## 11. Next step

Build **B002 (Management of Care II, 200 items)** with at least 50% NGN-format items and two new case studies (CS-0002, CS-0003), then run `python3 tools/build_batch.py B002 authoring/batch_002`.
