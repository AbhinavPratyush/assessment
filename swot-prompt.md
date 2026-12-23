Add a SWOT section to the student report. Treat this as one new phase: plan it, implement it, then verify it.

READ FIRST (do not change them):
- sample-report.html in the project folder. Section "3. Your SWOT snapshot" (English) and "3. आपका SWOT सार" (Hindi) is the exact layout, wording style and bullet length to copy. Sections after it are renumbered 4 and 5.
- The existing report code, report-content.en.json and report-content.hi.json. Follow their structure, naming and i18n pattern. Do NOT change the existing UI, colours, fonts, header or footer. Reuse the existing report components and styles.

WHAT TO BUILD
1. A SWOT section in the PDF report and in the on-screen report summary, placed after "What this may mean for you" and before the stream guidance.
2. Four boxes in a 2x2 grid (stacked on mobile): Strengths, Weaknesses, Opportunities, Threats. EVERY item is a bullet point, one short sentence each, no paragraphs, no tables.
3. Student-friendly names: show "Weaknesses" with the subtitle "Areas to grow", and "Threats" with the subtitle "Things to watch out for". In Hindi use ताक़तें / कमज़ोरियाँ / अवसर / ख़तरे with the English term in brackets, as in the sample.
4. Languages: follows the student's report language setting (EN, HI, or BOTH). In BOTH, the English SWOT sits on the English page and the Hindi SWOT on the Hindi page.

HOW THE CONTENT IS CHOSEN (rule-based and deterministic, NO AI or machine translation at runtime)
- Add a "swot" block to report-content.en.json and report-content.hi.json with the same keys in both files:
  - Per pole (E, I, S, N, T, F, J, P): 3 strength bullets and 3 growth-area bullets.
  - Per class group: opportunities. STREAM_CHOICE (classes 8-10): stream-choice ideas. STREAM_CHOSEN (classes 11-12): degree, career and exam-habit ideas for the student's chosen stream.
  - Threat bullets: general ones (peer pressure on stream choice, last-minute study, over-committing, phone distraction) plus one or two per pole.
  - A "balanced scale" bullet for each of the four scales.
- Selection:
  - Strengths: from the poles the student scored highest in, strongest bands first. A balanced scale adds its "comfortable with both" bullet. If the Trail Making Test was completed, add the single bullet "Completed both Trail Making parts with steady effort". Total 4-5 bullets.
  - Weaknesses: growth-area bullets for the same top poles. Total 3 bullets.
  - Opportunities: from the class group and the student's top poles. Total 3-4 bullets.
  - Threats: from the top poles plus the general ones. Total 3-4 bullets.
- Same input must always give the same SWOT. Order bullets by a fixed rule, never randomly.

WORDING RULES (important, these are teenagers)
- Preferences, not fixed traits. Use "may", "can", "tends to". Never "is lazy / weak / poor / bad".
- No diagnostic or clinical words anywhere (for example ADHD, disorder, disability, deficit, slow, low intelligence, fail).
- Do not judge the Trail Making Test in the SWOT. Without age norms, Part B taking longer than Part A is normal. Only the factual "completed both parts" strength is allowed. Never add a TMT weakness or threat.
- Every bullet is under 15 words, positive in tone, and ends with a full stop.
- Hindi is written natively in the same tone as sample-report.html, not word-for-word translation. Mark all SWOT text DRAFT for psychologist review.

NO MISTAKES: ACCEPTANCE CHECKS (write tests for all of these)
1. Unit tests: known score sets give the expected bullets (use ENFP-style sample: E 18, N 21, F 18, J 15/P 15), including a fully balanced student and a student who skipped the TMT.
2. Each box has at least 3 bullets and at most 5, never empty, no duplicates.
3. The en and hi JSON files have identical SWOT keys and the same number of bullets per key.
4. A test scans both files for banned words (list above) and fails the build if any appear.
5. Class groups: a Class 9 student sees stream-choice opportunities; a Class 12 Science student sees pathway and exam-habit opportunities; no class group leaks into the other.
6. PDF check: generate PDFs for EN, HI and BOTH. Confirm Devanagari renders (no empty squares), boxes do not split across pages, and nothing overflows. Render to an image and look at it.
7. The existing sections, charts and layout are visually unchanged apart from the new section and the renumbering (4 and 5).
8. Run the full existing test suite and the build. Report results before finishing.

DONE WHEN: all checks pass and I can generate a report for a sample student in all three language modes and see the SWOT matching the sample-report-Swot.html layout.
