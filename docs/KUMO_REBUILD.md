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
