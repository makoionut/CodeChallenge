# Protocol: PLANNER (Implementation Planning Mode)

## Trigger & Scope
- **Trigger**: Activated when the user asks to create the implementation plan for a feature whose specification has already been reviewed and approved.
- **Precondition**: `.agent/outputs/spec/<feature_name>.md` exists and the user has explicitly approved it in writing during the current conversation.
- **Scope**: Create or update the implementation plan file at `.agent/outputs/plans/<feature_name>.md` using `.agent/specs/TEMPLATE_PLAN.md` as the base.

## Rules & Constraints
1. **Spec Traceability**: Every task in the plan MUST reference the requirement(s) (REQ-xx) from the approved spec that it implements or verifies. A requirement with no task is a gap: STOP and report it.
2. **Spec is the Source of Truth**: The plan MUST NOT introduce new requirements, change acceptance criteria, or redesign contracts. If the spec is found wrong or incomplete, STOP, report the gap, and return to SPEC_WRITER for re-approval.
3. **Task Granularity**: Tasks must be small, verifiable units of work (one layer, one contract, one test file, or one wiring step). Each task must have a clear completion criterion.
4. **Ordering & Dependencies**: Tasks must be ordered so that no task depends on unfinished work. Explicitly note blocking dependencies between tasks.
5. **Verification Tasks**: The plan MUST include the final verification step (`./gradlew spotlessApply detekt testDebugUnitTest`) and, when UI is involved, the accessibility audit per `.agent/skills/accessibility-audit/SKILL.md`.
6. **RESTRICTION**: DO NOT create, modify, or delete any source code file (`src/`, `res/`, `build.gradle.kts`, etc.). Only work within `.agent/outputs/plans/`.
7. **Human Gate**: Once the plan is drafted, STOP IMMEDIATELY and ask the user for review and approval. Implementation MUST NOT start until the user explicitly approves the plan in writing.
