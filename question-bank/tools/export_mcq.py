#!/usr/bin/env python3
"""Build the MCQ-only bank and export two PDFs: with answers, and questions only.

Sources: single-best-answer items from data/B*.json plus compact MCQ batches in
authoring/mcq_*/ (correct option written first; position is shuffled here).
"""
import json, glob, os, re, random, sys, datetime
from collections import Counter
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import mm
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, KeepTogether, PageBreak
from xml.sax.saxutils import escape

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CAT = {"MOC": "Management of Care", "SIPC": "Safety and Infection Prevention and Control",
       "HPM": "Health Promotion and Maintenance", "PSY": "Psychosocial Integrity",
       "BCC": "Basic Care and Comfort", "PPT": "Pharmacological and Parenteral Therapies",
       "RRP": "Reduction of Risk Potential", "PHA": "Physiological Adaptation"}
ORDER = list(CAT.values())
DIFF = {"B": "Beginner", "I": "Intermediate", "A": "Advanced", "E": "Expert"}
L = "ABCD"


def load():
    items, errors = [], []
    for f in sorted(glob.glob(os.path.join(ROOT, "data", "B*.json"))):
        for q in json.load(open(f))["items"]:
            if q["question_type"] != "single_best_answer":
                continue
            opts = [o["text"] for o in q["response"]["options"]]
            ans = L.index(q["correct_answer"][0])
            items.append({"id": q["question_id"], "category": q["category"], "topic": q["subtopic"],
                          "difficulty": q["difficulty"], "question": q["patient_scenario"] + " " + q["question"],
                          "options": opts, "answer": ans, "rationale": q["rationale"]["correct"],
                          "status": q["content_validation"]["status"]})
    for f in sorted(glob.glob(os.path.join(ROOT, "authoring", "mcq_*", "*.json"))):
        for a in json.load(open(f)):
            o = a["o"]
            if len(o) != 4 or len(set(o)) != 4: errors.append((a["n"], "needs 4 unique options"))
            if len(a.get("r", "")) < 20: errors.append((a["n"], "rationale too short"))
            if re.search(r"\b(option|choice) [A-D]\b", a["q"] + a["r"]): errors.append((a["n"], "refers to a letter"))
            rng = random.Random(a["n"] * 104729)
            pos = a["n"] % 4
            wrong = o[1:]; rng.shuffle(wrong)
            opts = wrong[:pos] + [o[0]] + wrong[pos:]
            items.append({"id": f"NCLEX-{a['n']:06d}", "category": CAT[a["c"]], "topic": a["t"],
                          "difficulty": DIFF[a["d"]], "question": a["q"], "options": opts, "answer": pos,
                          "rationale": a["r"], "status": "pending_expert_review"})
    ids = Counter(i["id"] for i in items)
    errors += [(k, "duplicate id") for k, v in ids.items() if v > 1]
    stems = Counter(re.sub(r"\W+", " ", i["question"].lower()).strip() for i in items)
    errors += [(k[:60], "duplicate question") for k, v in stems.items() if v > 1]
    items.sort(key=lambda i: (ORDER.index(i["category"]), i["id"]))
    return items, errors


def build_pdf(items, path, with_answers):
    ss = getSampleStyleSheet()
    h1 = ParagraphStyle("h1", parent=ss["Title"], fontSize=18, spaceAfter=6)
    h2 = ParagraphStyle("h2", parent=ss["Heading2"], fontSize=13, spaceBefore=8, spaceAfter=6, textColor="#1f3a5f")
    small = ParagraphStyle("s", parent=ss["Normal"], fontSize=8.5, textColor="#555555", leading=11)
    qs = ParagraphStyle("q", parent=ss["Normal"], fontSize=10.5, leading=14, spaceBefore=6)
    op = ParagraphStyle("o", parent=ss["Normal"], fontSize=10.5, leading=13.5, leftIndent=14)
    an = ParagraphStyle("a", parent=ss["Normal"], fontSize=9.8, leading=13, leftIndent=14, textColor="#14532d", spaceBefore=3)
    today = datetime.date.today().isoformat()
    title = "NCLEX-RN Practice MCQs: " + ("Questions with Answers and Rationales" if with_answers else "Questions Only")
    story = [Paragraph(escape(title), h1),
             Paragraph(escape(f"{len(items)} questions. Generated {today}. Independent educational material, not affiliated with NCSBN and not official NCLEX items. "
                              "All questions are pending review by a licensed RN educator."), small), Spacer(1, 6)]
    n = 0
    for cat in ORDER:
        group = [i for i in items if i["category"] == cat]
        if not group:
            continue
        story.append(Paragraph(escape(f"{cat} ({len(group)})"), h2))
        for i in group:
            n += 1
            block = [Paragraph(f"<b>{n}.</b> {escape(i['question'])}", qs)]
            block += [Paragraph(f"{L[k]}. {escape(t)}", op) for k, t in enumerate(i["options"])]
            if with_answers:
                block.append(Paragraph(f"<b>Answer: {L[i['answer']]}.</b> {escape(i['options'][i['answer']])}", an))
                block.append(Paragraph(f"<i>Rationale:</i> {escape(i['rationale'])}", an))
            block.append(Paragraph(escape(f"{i['id']} | {i['topic']} | {i['difficulty']}"), small))
            story.append(KeepTogether(block))
    doc = SimpleDocTemplate(path, pagesize=A4, leftMargin=18 * mm, rightMargin=18 * mm, topMargin=16 * mm, bottomMargin=16 * mm,
                            title=title, author="NCLEX-RN Practice Bank")
    doc.build(story, onFirstPage=_footer, onLaterPages=_footer)


def _footer(canvas, doc):
    canvas.saveState(); canvas.setFont("Helvetica", 8); canvas.setFillColor("#777777")
    canvas.drawRightString(A4[0] - 18 * mm, 9 * mm, f"Page {doc.page}")
    canvas.drawString(18 * mm, 9 * mm, "Practice material - pending expert review")
    canvas.restoreState()


if __name__ == "__main__":
    items, errors = load()
    if errors:
        print("ERRORS:", errors); sys.exit(1)
    os.makedirs(os.path.join(ROOT, "exports"), exist_ok=True)
    json.dump({"generated": datetime.date.today().isoformat(), "count": len(items), "items": items},
              open(os.path.join(ROOT, "exports", "mcq_bank.json"), "w"), indent=1, ensure_ascii=False)
    build_pdf(items, os.path.join(ROOT, "exports", "NCLEX-RN_MCQs_with_answers.pdf"), True)
    build_pdf(items, os.path.join(ROOT, "exports", "NCLEX-RN_MCQs_questions_only.pdf"), False)
    print(len(items), "MCQs;", dict(Counter(L[i["answer"]] for i in items)), dict(Counter(i["category"] for i in items)))
