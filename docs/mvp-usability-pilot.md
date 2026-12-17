# EngTeach MVP usability pilot

## Facilitator script

Run this script with 3–5 learners who match the target audience. Do not coach the participant unless a task is blocked. Ask them to think aloud, record time-on-task, and capture the exact wording that caused confusion.

1. **Onboarding (5 minutes):** Create or update a learner profile with career role, seniority, English level, and preferred practice mode. Ask: “What do you think will happen after you save this?”
2. **Typed practice (5 minutes):** Choose a daily question, start a typed session, and submit an answer. Ask: “What information would you expect to be saved, and who could see it?”
3. **Feedback comprehension (5 minutes):** Read the feedback panel. Ask the participant to explain their strongest area, one improvement, and what they would change in their answer. Record whether the feedback feels useful and appropriately specific.
4. **Retry (3 minutes):** Complete the session, start a retry, and submit a meaningfully different answer. Ask: “What changed, and can you still find your earlier answer?”
5. **History (3 minutes):** Open retry history. Ask the participant to identify the original answer, the retry, and the timestamps. Confirm that another learner cannot access the history.

## Feedback capture

Capture one row per observation. “Severity” describes user impact; “usefulness” and “wording” are required even when there is no bug.

| Participant | Task | Observation / exact wording | Type (bug, wording, usefulness) | Severity (P0–P3) | Frequency | Proposed change |
| --- | --- | --- | --- | --- | --- | --- |
|  |  |  |  |  |  |  |

At the end, ask:

- What was easiest and hardest?
- Which label or instruction would you rename?
- Would you use this feedback in your interview preparation? Why or why not?
- What would prevent you from using this weekly?

## Triage and Linear conversion

Create one Linear issue per distinct finding. Include the task, participant quote, frequency, severity, expected behavior, and a proposed acceptance test. Use P0 for a blocker or privacy/security issue, P1 for a broken core journey, P2 for confusing wording or materially weak usefulness, and P3 for polish. Link each finding to PER-58 and the affected milestone.

No pilot findings are claimed in this repository until participant sessions have been completed. The empty table is intentional and prevents invented user evidence.

## MVP exit review

The MVP is ready to exit the pilot when:

- onboarding, typed submission, feedback comprehension, retry, and history each complete without a P0/P1 finding;
- every P2 finding has an owner and a Linear issue or an explicit accepted deferral;
- participants can explain what is stored, what AI processing means, and how to locate an earlier attempt;
- feedback is judged useful by the pilot participants, not only technically correct;
- the final Linear review records unresolved risks and the decision to ship or continue the pilot.

Current repository status: script and capture rubric ready; participant sessions and findings pending external execution.
