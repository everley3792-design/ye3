# Kumo rebuild — first delivery checkpoint

Source baseline: remote v150 (22.0.0), commit bbe6142. This is a separate rebuild, not the unretrieved 23–25 local-only revisions.

## Changes
- One notebook in class and self-study, with separate hint usage / attempt records and tomorrow recall.
- Adaptive spaced retrieval: missed lesson review returns tomorrow, correct answer stretches interval, same-day duplicates cannot advance the schedule.
- New applied questions tied to existing lesson IDs; no lesson renumbering.
- ChatGPT class, work review, conversational speaking, exam-analysis and report prompts work without an API key. Manual clipboard interaction only. Optional existing API feature retained.
- Meal suggestions separated from actual food, optional budget/fullness recorded; time-restricted eating is opt-in and never a task requirement or reward.
- Receipts and deliveries independently tracked in the commission ledger. No inferred income from delivery.
- Seven-day flower garden based on real records, no penalty for empty days. Individual rabbit care, no duplicate group cards, and no cat/dog task for the rabbit-only mode.
- Reduced idle rune rendering, accessible direct draw. Simulated divination is a reflection tool, not a verified predictor.
- Optional personal asset is ignored by Git; no new sensitive user information is committed.

## Design evidence
- [IES practice guide](https://ies.ed.gov/ncee/wwc/PracticeGuide/1): spaced practice, retrieval, worked examples followed by independent exercises, feedback and self-assessment.
- [Android Compose animation guide](https://developer.android.com/develop/ui/compose/animation/quick-guide): keep animation out of layout where possible; respect reduced motion, avoid continuous redraw when idle.
- [Rabbit Welfare Association & Fund](https://rabbitwelfare.co.uk/welfare-need/new-to-rabbits/): hay as staple food, fresh water, individual health observation and rabbit-knowledgeable veterinarian.
- [NHS intermittent fasting overview](https://www.myhealthlondon.nhs.uk/be-healthier/lose-weight/which-diet-is-right-for-me/intermittent-fasting/): eating patterns should be suitable for the individual and need professional advice in relevant conditions.

## Release safety
Source changes do not alter the Room table schema or application ID. Back up before replacing a locally built app. This follows the repository debug signing setup; it is not a production signing key. Avoid publishing APK containing the optional personal asset. Test UI on actual Android before calling this a stable release.

## Remaining roadmap
Full content and wording audit across every existing system, accessibility/reduced-motion checks on-device, broader academy content and assessment progression, deadline/commission reconciliation, full divination animation and physics tuning, and test each cross-system flow. The present checkpoint does not claim every subsystem has been comprehensively redesigned.

Local build: install a JDK and the Android SDK platform 37.0, then run `tools/build-local.sh`. This downloads the original OFL-licensed fonts if missing. It never pushes changes or uses GitHub Actions.

## 26.1 second delivery checkpoint
- A selectable 5/15/30/45-minute study session combines due retrieval, an actual next scheduled lesson and a small practice/reflection block. Course records, not decorative points, determine completion.
- Eight new lessons, 16 original questions, small deliverables and feedback criteria in independent learning, business, speaking and observational science. Existing lesson IDs are preserved by appending units.
- The equivalency exam page separates the in-app exercise from real credentials and links the [MOE 115-year notice](https://www.edu.tw/News_Content.aspx?n=9E7AC85F1954DDA8&s=5C74F59F45B695EE&sms=169B8E91BB75571F) and [current official regulation](https://law.moj.gov.tw/LawClass/LawAll.aspx?PCode=H0060064). Future dates are not confirmed; the same-sitting average rule and individual subject credit are distinct.
- Seven-day life overview shows actual recorded days, meals, mean recorded sleep duration, work, pets, outings, and expense ledger; no missing day is treated as a personal failure. Historical energy observations are not numerical predictions.
- Commission overview distinguishes actual jobs, upcoming deadlines and outstanding expected payment from cash; sample and creative jobs cannot write commission receipts.
- Shared UI: calmer fixed paper texture instead of perpetual redraw, subtle card edge, bigger common touch targets, improved reading line heights, less spring overshoot. The [Android accessibility guide](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) supports 48dp interaction areas.
- Study methods are based on the [IES practice guide](https://ies.ed.gov/ncee/wwc/PracticeGuide/1), applied as optional retrieval, example/problem pairs and learner-directed feedback; the short session lengths are convenience choices rather than research-prescribed limits.
- Scope: this is a second working checkpoint, not a claim that hundreds of screens or all written content have been polished. Device performance and screen-reader behavior must still be measured on Android.

## 26.2 third checkpoint
- Direct home dock for rabbit care, actual meals and due review; main hub navigation brought closer to the top. Low-energy home shows just essential shortcuts.
- Per-rabbit appetite and stool observations, separate from game reward/checkbox scores; prompt timely rabbit-aware veterinary advice when observations are abnormal. Outside weather is not a measurement of inside temperature. Sources: [hot weather care](https://rabbitwelfare.co.uk/welfare-need/hot-weather-care/) and [emergencies](https://rabbitwelfare.co.uk/welfare-need/recognising-emergencies/).
- Repeatedly unchecking/rechecking a real pet-care action no longer grants repeated rewards for the same pet, action and date.
- Guided study flow for 5/15/50/60/90 minutes and a rest choice, with phase timing, goal, distraction notes, self-reported error category and next-session hook. Records do not mark a course passed automatically.
- Four advanced English and four mathematical/physics bridge lessons, 24 original reviewed quiz items. Gemini-assisted drafting reviewed and adapted; official [ETS format effective Jan 21 2026](https://www.in.ets.org/toefl/institutions/ibt/about/content-structure.html?version=after-jan-2026) and [IELTS](https://www.ielts.org/take-a-test/test-types/ielts-academic-test) guidance. Old English lesson IDs remain intact. Private profile can suggest B2 only when no independent diagnostic or explicit user choice overrides it.
- The long-term curriculum reference calls for substantially more real lessons, multi-format problems and language feedback; this is the first batch, not a claim that the 2,000/11,350 target is already delivered.

## 26.3 fourth checkpoint
- First independent concept-card review path across all subjects: learner-authored cards use existing FSRS difficulty/stability memory, 90% scheduling target, self-assessment, at most 25 scheduled reviews daily, missed cards resume tomorrow, archive/restore without destroying progress. No fake automatic mastery score.
- New native open-ended practice bank has 27 curated prompts and 75 deterministic math/physics variants with computed answers (102 open tasks total), explicit L2–L6 labels, sample solutions and rubric, self-rated saved attempts and optional conversion into a concept card. Generator is committed for reproducibility.
- Helium High normal-chat collaboration: nine reviewed geography, living technology, and chemistry bridge lessons; 18 additional multiple-choice questions and 9 open prompts. Real calculations independently checked. Taiwan river context checked against [National Park Service](https://www.marine.gov.tw/zh_tw/news/ActivityInfo/%E8%AA%8D%E8%AD%98%E5%8F%B0%E7%81%A3%E7%9A%84%E6%B2%B3%E5%B7%9D-49429858); chemistry constants/reference [OpenStax Chemistry 2e](https://openstax.org/books/chemistry-2e/pages/d-fundamental-physical-constants). Chemistry and electricity are paper exercises rather than instructions to handle dangerous reagents or mains electricity.
- Campus schedule now balances ten core periods per normal week (two for each course), with optional third periods and lighter days, no automatic escalation to four daily classes. No forced catch-up; existing lessons/record IDs unchanged.

## 26.4 — official practice and interaction reliability
- Actual Taiwan MOE 115 paper section scoring and official source pages, separate from the app's existing short quizzes. Score records stay in the user's local database; no result is fabricated from missing sections. Exam score examples and all linked lesson IDs validated on compiled classes (124 checks). Next year's prospectus must be rechecked.
- Dice motion sensor is now opt-in; touch and button rolls remain available. Bound the tarot automated wait instead of allowing a failed animation to wait forever.
- Tea/chat indicates locally simulated character responses. Manifestation journal, imagery and simulated attention activity have clearer language; no assertion that an animation is paranormal evidence. Simpler, neutral labels.
- The previous signed 26.3 artifact is preserved separately.

## 26.5 — English hub, original practice, pendulum and spending guard
- One English landing route links formal English 11/12, advanced IELTS/TOEFL/real-world study, high-school equivalency and existing independent vocab/reading/listening/speaking/writing/OC modules. Existing route and lesson records stay intact.
- Added seven original math/physics lessons with 21 validated MC questions and a topic crosswalk.
- Replaced independently damped pendulum axes with a constrained spherical pendulum, tangent-plane velocity and bounded 240 Hz substeps. Original vector dial and crystal, touch and optional motion input, buttons/reset and reduced motion support. Observations are not supernatural proof or predictions.
- Strict configurable weekly reward cap, including first purchase above cap, explicit "above cap" vs cooling next week; check available ledger balance. Future-dated income excluded from 30-day estimate.
- 132 new direct compiled assertions for pendulum constraint, frame steps, damping, budget boundaries, income window, lessons. Expanded previous exam test to 131 linked-section assertions. Total regression pass count 472. No emulator/device connected.

## 26.6 — immersive campus/studio and reliable rituals
- New original vector campus entrance, actual next class or rest status; existing classroom/studio rooms remain, classroom light/colour refreshes with the local hour. Keep normal navigation and low-motion options.
- Prevent repeated class-finish reward writes; separate attendance/completion from measured performance. Ungraded lessons and unchecked assignments don't manufacture marks, older scores retained, grade labels provisional and personal GPA/credit only with sufficient evidence. Real self-check rubric fraction.
- Studio start/stop idempotent, bounded duration and explicit previous-day session recovery, no guessed hours.
- Stable ritual logging and one optional linked action; tea cup cannot launch overlapping pour sequences, accessible stir and finite trace.
- Physical dice simulation uses bounded settle/retry time and frame-batched fast mode, no result when unsettled, accessible retry. 24/24 seeded single rolls settled with valid faces in direct compiled physics test; not a statistical fairness certification.
- 71 new direct compiled checks; all 543 regression assertions passed. No linked physical Android device.

## 26.7 — unified sections and evidence-based daily planning
- Related app routes grouped in academy, goals/manifestation, imagination/attention, home and task suites, while every existing route and stored entity remains available. Clearer labels.
- Advanced English 11 gains six original lessons; Advanced English 12 now available with six more original C1+ lessons. 36 MC, 12 open response rubrics; updated TOEFL structure and IELTS/real-world output. Existing course data retained.
- Meal selection can use explicitly available foods, strict option and custom price ceiling. Exclude expired or invalid-date stock, never assume the input is a completed meal, show a direct-recording option when no suggestion fits.
- Insight engine avoids interpreting empty spending days as actual zero, limits financial comparisons to recorded days, controls workload rather than increasing it in high energy; review cap 25. Cross-domain suggestions show reason and direct links; optional and respect disabled domains.
- 70 new compiled assertions and updated bank-retention check; all 614 cumulative program and parser checks passed. No connected Android device.

### 26.8.0 — calmer conversations, reliable rewards, humanities
- Natural bilingual local conversation overrides: 18 topics, 61 lines. ASCII matching respects word boundaries; confirmation actions are transactional.
- Quest rewards earned once per cycle, even when a completed task is reopened; no loss of earned progress. Repeat linked task creation is deduplicated; virtual draws recheck remaining coupon budget and ledger availability, with unused points refunded.
- Eight original Chinese/social studies lessons, 24 multiple-choice and 16 open-response tasks with exam crosswalk links. New interface translations loaded separately.
- Compiled Kotlin/Java and 731 direct checks passed; includes content parsing and reward/budget edge cases. Transaction paths and UI still need actual device testing.

### 26.9.0 — optional dawn timetable and resumable classes
- Select original, early balanced, or early complete study/work schedule. Early schedule uses Monday, Tuesday, Thursday, Friday and Saturday, Wednesday optional outing and Sunday rest. The full schedule has up to four 50-minute blocks and seven scheduled work hours, short rest and meal breaks. Records keep stable date/slot keys; the mode does not punish rest or force a fasting window.
- Calendar, exam start time, class attendance, studio time/leave, and schedule editor use the selected clock and rest plan. Separate saved editing keys preserve earlier custom routine edits.
- Resume class question selections with a matching question signature; transactional answer recording and optional real commission next step.
- 228 new direct scheduler/resume assertions and 731 cumulative earlier checks passed (959 total). Device-level UI, Room integration and user upgrade test still pending. Static QA ledger generated for eight launch folders.

### 26.10.0 — full-year activity integration and repeatable QA
- Corrected an August–December suppression bug in the daily Almanac. All 121 annual activities, seasonal pass windows, island event ranges and academy project steps are available through shared date calculations. Event routes point to the relevant collection screen; optional activities have a separate Today section rather than filling the mandatory task list.
- Project weeks map to the selected working weekdays; suggested voluntary practice dates prioritize non-rest days. School, calendar and Almanac views use the same mode and actual calendar events.
- A generic optional profile importer can set a requested schedule once, while preserving explicit user selections; personal JSON remains excluded from the public repository. Sleep blocks now include both date portions of the 8.5-hour planned sleep interval.
- Preserved synthetic direct test harnesses under scripts/smoke and a reproducible scripts/test-compiled.sh runner. 1254 direct checks passed, including 281 full-year activity and calendar checks, plus 77 registry route checks. Real device/instrumented end-to-end coverage remains pending.

### 26.11.0 — tactile rune casting
- Fixed-step 240 Hz stone simulation, soft wall impacts, roll and flip damping, deterministic collisions, bounded settle state and explicit retry if unsettled. Display only the simulated faces rather than inventing results.
- Optional device shake, accessible button and swipe inputs, reduced-motion immediate simulation, and the bag draw reveals the stone face; in-plane reversal no longer means a blank face.
- Compiled successfully. New direct physics checks: 100 seeds, 100 settled, 428/900 face up, 4102 checks including frame-rate independence and finite terminal behavior. These are simulation tests, not physical/device UI verification.

### 26.12.0 — creator workflows and zoology, recovery candidate
- Existing social planning verifies publication per platform; sharing does not mark a post sent. Draft revisions invalidate review status. Explicit connected Threads publication remains optional, with confirmation.
- Device-local 24-hour and seven-day observations distinguish unknown from zero. Imported posts match explicit identifier/link, not approximate dates. Earnings include only recorded paid or delivered projects; platform measurement differs.
- Eight beginner zoology supplements retain existing 16 lesson IDs, add 24 original questions and 16 open rubric tasks. Educational concept references: OpenStax Biology 2e [classification](https://openstax.org/books/biology-2e/pages/20-1-organizing-life-on-earth), [evolutionary relationships](https://openstax.org/books/biology-2e/pages/20-2-determining-evolutionary-relationships), [animal features](https://openstax.org/books/biology-2e/pages/27-2-features-used-to-classify-animals); VCA [GI stasis in rabbits](https://vcahospitals.com/know-your-pet/gastrointestinal-stasis-in-rabbits). Immediate rabbit-savvy veterinary contact for unusual refusal to eat or reduced droppings; no arbitrary waiting period or home treatment instructions.
- Recovered these changes after a cloud workspace reset. This reconstructed tree needs a fresh build and test run; it is not the previously compiled 26.12 tree.

### 26.13.0 — launcher and preview privacy recovery candidate
- Hidden suite leads no longer reopen themselves through folder cards; visible siblings represent a group, and a completely hidden folder offers its arrangement screen. Explicit search still reaches hidden apps. Added screen-reader reorder actions.
- Filtered private/custom-locked record summaries, search results and launcher badges through a single policy. Mood and personal health entry previews are not shown before the configured privacy gate is unlocked; permitted route content is restored when unlocked. This covers the changed surfaces, not a comprehensive security audit.
- 227 direct pure Kotlin/JVM navigation/privacy assertions passed, including all 64 subsets of a synthetic launcher fixture. Re-ran prior 4102 rune simulation assertions after toolchain recovery. Full Android compile/device tests still pending.
- Cross-system scenario checklist in docs/UX_QA_SCENARIOS.md, based on independent product and educational review. Treat cases as pending until independently executed.

26.13 recovery recompiled successfully; all 5,640 cumulative direct JVM checks and static registration of 77 entries passed. Release APK assembled, v2 signature verified with previous preview key, archive integrity and private profile verified. Device-level upgrade and real workflows remain pending.

### 26.14–26.20 — integrated recovery and daily tools candidate
- Concept review: pause misunderstood cards and revise/resume, conservative grading after hints/guessing, local clipboard privacy preview for tutor prompts, no assumed English level.
- Rabbit care: explicit desired state and day for shared chores, individual observations and widget buttons, rewards cannot be earned twice by unchecking. Old widget interactions refresh rather than recording stale care.
- Old route aliases now canonicalize hidden/locked settings and recent entries. Store and pocket: distinguish actual payment from reward budget; explicit confirmed actual amount, one transaction per linked coupon, no removal of real expense on uncheck.
- Calendar: new default daily agenda, readable week summary, simple count-based month, preserved detailed drag/time views, coordinated date selection and clear optional activities/rest/routine. School-year overview uses actual Campus term/events, selected course timetable and existing Almanac; official exam dates remain subject to announcement; optional activities stay optional. Links open the appropriate calendar date or course.
- Reader: bound layout and saved position, actual text-size scaling, immutable chapter/offset writes with monotonic receipts, stale jump guard, safe paragraph search offsets. Notebook: atomic chunk and metadata persistence, Unicode-safe checksum-verified chunks, visible save outcome, flush before navigation/export, preserve original if load fails, bounded bitmap export and explicit errors.
- New policy tests were independently compiled/run in isolation; full integration candidate currently pending build/device test. No database schema change.
