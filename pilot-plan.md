# Pilot Plan: Personality Questionnaire and Trail Making Test (Classes 8-12)

Two pilots run in the same schools, so students are only approached once. Everything below is a plan to confirm with your psychologist.

---

## 1. Goals

| Pilot | Question it answers | Output |
|---|---|---|
| A. Questionnaire | Are the 120 items understood in Hindi and English? Are the four scales reliable? | Cleaned item set, reliability figures, tie/borderline rules |
| B. TMT norms | How fast do students aged 13-17 complete Part A and Part B on our own app and devices? | Age-wise mean/SD table to import into `tmt_norms` |

---

## 2. Sample

- **Schools:** at least 2 (ideally 3), mixing Hindi-medium and English-medium, and urban and semi-urban.
- **Pilot A (questionnaire):** 150-200 students across classes 8-12 (about 30-40 per class), because 120 items need a larger sample for item analysis.
- **Pilot B (TMT norms):** at least **30 students per age year** for ages 13, 14, 15, 16, 17 (about 150 in total). Aim for a balanced gender split in each age year.
- Most students can do both pilots. Run them on **separate days** or with a break so students are not tired.
- Students are placed by their **age in completed years on the test day**, not by class.

---

## 3. Before you start

1. School principal's written permission.
2. **Parental consent** for every participant (all are minors). Use the consent text the lawyer approved. Keep the signed or digital record.
3. Student assent: the child can say no or stop at any time.
4. Pilot reports are labelled **"Pilot version"**. Results are never used for marks, placement or streaming decisions.
5. Data is stored with a student code. Names are kept separately and deleted after the pilot if the school agrees.

---

## 4. Pilot A: Questionnaire

### Procedure
- Run in the school computer lab or on tablets, about 30-40 minutes, in groups of 20-30 with a facilitator. Give the 120 questions in 4 blocks of 30 with a 2-minute break between blocks, or split across two sittings.
- Each student chooses **English or Hindi first** (record the choice). A random 30-40 bilingual students answer the other language one week later, to check that both versions give the same result.
- App records: answers, time per question, language used, and a small **"this was confusing" flag** on every question.
- After the test, ask 4 short feedback questions: Was it too long? Were any words difficult? Were any pairs hard to choose between? Did the Hindi (or English) sound natural?

### Analysis
| Check | Target for the pilot | Action if not met |
|---|---|---|
| Choice split per item | Neither option chosen by more than 85-90% | Reword or replace item |
| "Confusing" flags | Under 10% of students flag the item | Rewrite with the psychologist and a Hindi teacher |
| Reliability per scale (KR-20 or Cronbach alpha, 30 items) | 0.80 or higher expected with 30 items | Review the weakest items in that scale |
| Item-to-scale correlation | 0.20 or higher | Drop or rewrite weak items |
| Test-retest (30 students, 2-3 weeks apart) | Same letter on at least 75% of repeats per dimension | Widen the borderline band |
| English vs Hindi (bilingual subset) | Same letter on at least 75% | Fix the Hindi/English wording of mismatched items |
| Exact ties (15-15 splits) | Under 5% per scale | Keep the balanced-scale rule in the report |
| Completion time and fatigue | Median under 45 minutes. Check whether answers become more random or faster in block 4 | Shorten the test by cutting the weakest items per scale |

### Decisions after Pilot A
- Final item list (v1.0) signed off by the psychologist. With 120 items, the pilot also shows which items to drop if students tire: rank items by item-to-scale correlation and keep the best 20-25 per scale if a shorter form is needed.
- Check for position effects: confirm that choosing the first statement shown does not depend on whether it was A or B (the app randomises this).
- Final tie and borderline wording for the report.
- Final Hindi wording, reviewed by a Hindi-medium teacher.

---

## 5. Pilot B: TMT norms

### Setup (standardise strictly)
- **Device:** a laptop or tablet with a screen of at least 768px width. Record device type, screen size, browser and pointer type (mouse, touch, trackpad) for every trial. If mouse and touch differ clearly, make separate norms.
- **Room:** quiet, good light, one student per device, facilitator present. No helping once the timed trial starts.
- **Script:** the same instructions every time (use the in-app EN/HI instructions). Practice A and B first, with feedback, up to 2 repeats.
- **Order:** Part A then Part B, one attempt each. No retake in the pilot trial. Run a retest (below) on a subset only.

### Exclusions (recorded, not discarded silently)
- Trial not completed within the 300-second cap.
- Technical failure (lag, app crash, wrong device).
- Student visibly distracted or interrupted. The facilitator marks this.
- Taps that are physically impossible (the server already rejects intervals under 100 ms).

Keep the excluded trials in the raw data. Just do not use them for the norms.

### Analysis
1. Check the data first: histograms for time_A, time_B, B-A and B/A. TMT times are right-skewed, so compute norms on **log-transformed times** and also report medians.
2. Per age year compute: n, mean, SD (log scale and back-transformed), median, 10th/25th/75th/90th percentiles, mean errors.
3. Confirm the expected trend (older students are faster). If ages 15-17 are not clearly different, consider merging bands, with the psychologist's advice.
4. Look at gender and device differences. Only split norms if the difference is meaningful.
5. **Retest subset:** 30 students repeat after 2-4 weeks. Compute the correlation and note practice effects (this supports the 30-day retake gap).
6. Do not import a band into `tmt_norms` unless n is at least 30 for that age year.

### Norms import format (CSV for the admin page)
```
age_years,metric,mean,sd,n,source,version
13,time_A,<from pilot>,<from pilot>,<n>,"Pilot Dec 2026 - School names",v1
13,time_B,<from pilot>,<from pilot>,<n>,"Pilot Dec 2026 - School names",v1
...
```
Metrics: `time_A, time_B, B_minus_A, B_over_A, errors_A, errors_B`. If you used log-transformed values, add a column `scale` (`raw` or `log`) so the app computes z-scores the same way you computed the norms.

---

## 6. Timeline (about 8 weeks)

| Week | Task |
|---|---|
| 1 | Psychologist review of items. Hindi review by a teacher. Lawyer-approved consent text. |
| 2 | School permissions. Consent forms sent home. App build ready for the pilot. |
| 3 | Dry run with 10 students. Fix app and wording problems. |
| 4-5 | Pilot A and Pilot B data collection in all schools. |
| 6 | Retest subsets (questionnaire and TMT). |
| 7 | Analysis and item decisions. Norm tables built. |
| 8 | Psychologist sign-off. Import norms. Freeze v1.0. Generate the real report templates. |

---

## 7. Who does what

| Role | Responsibility |
|---|---|
| Psychologist | Reviews items, analysis plan and report wording. Signs off. |
| Facilitators (2-3) | Run sessions with the script. Mark incidents. |
| School coordinator | Consent forms, timetable, rooms and devices. |
| Developer | App stability, data export, norms import. |
| Statistician (or psychologist) | Reliability and norms analysis. |

---

## 8. Checklist before day 1

- [ ] Psychologist reviewed the 120 items
- [ ] Hindi reviewed by a teacher
- [ ] Consent and privacy text approved by a lawyer
- [ ] Parental consent collected for every student
- [ ] Devices tested (screen at least 768px, stable internet or offline fallback)
- [ ] Facilitator script and incident log printed
- [ ] Pilot reports labelled "Pilot version"
- [ ] Data storage and deletion plan agreed with the school
