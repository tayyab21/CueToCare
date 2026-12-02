#!/usr/bin/env python3
"""Educational CAT-style practice engine (reference implementation).

This is NOT the NCLEX algorithm. The official NCLEX uses NCSBN-calibrated item
parameters, a proprietary item pool and NCSBN's own stopping rules. This engine
only imitates the general idea (adapt difficulty to performance) for practice.

Model: Rasch (1-parameter logistic). Item difficulty b comes from `difficulty_b`
(provisional: Beginner -1.5, Intermediate -0.5, Advanced 0.5, Expert 1.5) until
real response data allow calibration. Polytomous items are scored as the
fraction of max points earned.
"""
import json, math, random, sys

PASS_LINE = 0.0          # practice "standard" on the same scale as difficulty_b
MIN_ITEMS, MAX_ITEMS = 60, 130
SE_STOP = 0.30           # stop early when the 95% CI clears the pass line and SE is small


def p_correct(theta, b):
    return 1.0 / (1.0 + math.exp(-(theta - b)))


def estimate_theta(responses, prior_mean=0.0, prior_sd=1.0):
    """MAP estimate with a normal prior (keeps early estimates stable)."""
    theta = prior_mean
    for _ in range(30):
        grad = -(theta - prior_mean) / prior_sd ** 2
        info = 1 / prior_sd ** 2
        for b, score in responses:
            p = p_correct(theta, b)
            grad += score - p
            info += p * (1 - p)
        step = grad / info
        theta += step
        if abs(step) < 1e-4:
            break
    return theta, 1 / math.sqrt(info)


def next_item(pool, theta, used, blueprint_counts, blueprint_targets):
    """Pick the unused item with difficulty closest to theta (max Rasch information),
    restricted to the Client Needs category furthest below its blueprint target."""
    total = sum(blueprint_counts.values()) or 1
    deficits = {c: blueprint_targets[c] - blueprint_counts.get(c, 0) / total for c in blueprint_targets}
    for cat in sorted(deficits, key=deficits.get, reverse=True):
        cands = [q for q in pool if q["question_id"] not in used and q["category"] == cat and q["item_class"] != "case_study"]
        if cands:
            return min(cands, key=lambda q: abs(q["difficulty_b"] - theta) + random.random() * 0.05)
    return None


# Midpoints of the 2026 NCLEX-RN Test Plan ranges, normalised to 1.0
BLUEPRINT = {"Management of Care": .18, "Safety and Infection Prevention and Control": .13,
             "Health Promotion and Maintenance": .09, "Psychosocial Integrity": .09,
             "Basic Care and Comfort": .09, "Pharmacological and Parenteral Therapies": .16,
             "Reduction of Risk Potential": .12, "Physiological Adaptation": .14}


def run(pool, answer_fn):
    used, responses, counts = set(), [], {}
    theta, se = 0.0, 1.0
    while len(responses) < MAX_ITEMS:
        q = next_item(pool, theta, used, counts, BLUEPRINT)
        if q is None:
            break
        used.add(q["question_id"])
        score = answer_fn(q)                     # fraction of max points, 0..1
        responses.append((q["difficulty_b"], score))
        counts[q["category"]] = counts.get(q["category"], 0) + 1
        theta, se = estimate_theta(responses)
        if len(responses) >= MIN_ITEMS and se <= SE_STOP and abs(theta - PASS_LINE) > 1.96 * se:
            break
    verdict = "above practice standard" if theta > PASS_LINE else "below practice standard"
    return {"items": len(responses), "theta": round(theta, 2), "se": round(se, 2), "result": verdict,
            "by_category": counts, "note": "Practice estimate only. Not a prediction of the NCLEX result."}


if __name__ == "__main__":
    pool = json.load(open(sys.argv[1]))["items"]
    true_theta = float(sys.argv[2]) if len(sys.argv) > 2 else 0.5
    sim = lambda q: 1.0 if random.random() < p_correct(true_theta, q["difficulty_b"]) else 0.0
    print(json.dumps(run(pool, sim), indent=2))
