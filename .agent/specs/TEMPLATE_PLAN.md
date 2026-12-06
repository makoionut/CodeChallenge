# Implementation Plan: [Feature Name]

## 1. Inputs
- **Approved Spec**: `.agent/outputs/spec/[feature_name].md`
- **Spec Approval**: [Date + written approval reference from the user]
- **Module**: `:features:[module_name]`

## 2. Task Breakdown
| Task | Description | Layer / Scope | Implements | Depends on | Completion criterion |
|------|-------------|----------------|------------|------------|----------------------|
| T-01 | [Short description] | `domain` | REQ-01 | — | [Verifiable outcome] |
| T-02 | [Short description] | `data` | REQ-02 | T-01 | [Verifiable outcome] |
| T-03 | [Short description] | `presentation` | REQ-03 | T-01 | [Verifiable outcome] |
| T-04 | [Unit tests] | `tests` | REQ-01, REQ-02 | T-01, T-02 | [Tests passing] |
| T-05 | [Koin wiring / NavHost registration] | `di` / `:app` | REQ-03 | T-02, T-03 | [App builds and navigates] |

## 3. Verification Plan
- [ ] `./gradlew spotlessApply detekt testDebugUnitTest` — must pass
- [ ] Accessibility audit (only if UI): audit against `.agent/skills/accessibility-audit/SKILL.md`
- [ ] Update `.agent/memory/STATE.md` after completion

## 4. Risks & Open Questions
- [Any risk, open question, or spec gap detected while planning]
