---
name: implement-and-fix
description: >-
  End-to-end Foodomer workflow to implement features or fix bugs from user requirements
  by orchestrating all workspace subagents (business-analyst, android-compose-developer,
  code-reviewer), running build and unit tests, and saving a structured report in ./.agents/report/.
---

# Feature Implementation & Bug Fix Workflow (`implement-and-fix`)

Use this skill whenever the user asks to implement a feature, enhance existing behavior, or fix a bug in **Foodomer**. It coordinates all three workspace subagents (`business-analyst`, `android-compose-developer`, `code-reviewer`), verifies builds and unit tests, and records a complete report under `./.agents/report/`.

---

## Orchestration Flow

```mermaid
flowchart TD
    Req["User Requirement / Bug Report"] --> BA["Phase 1: Analysis & Subtasks\n(business-analyst)"]
    BA --> Spec["BDD Acceptance Criteria / RCA\n& Ordered Subtasks"]
    Spec --> Dev["Phase 2: Implement & Unit Test\n(android-compose-developer)"]
    Dev --> BuildUT["Build + Unit Tests\n(./gradlew assembleDebug testDebugUnitTest)"]
    BuildUT --> Rev["Phase 3: Code Review\n(code-reviewer)"]
    Rev --> Gate{"Verdict == APPROVED?"}
    Gate -- "CHANGES REQUESTED / BLOCKED" --> Dev
    Gate -- "APPROVED" --> Report["Phase 4: Write Report\n(./.agents/report/<YYYY-MM-DD>-<type>-<slug>.md)"]
```

---

## Phase Runbook

### Phase 1: Requirements / RCA & Subtask Breakdown (`business-analyst`)
* **Invoke**: `invoke_subagent` with `TypeName: "business-analyst"`, `Role: "Business Analyst"`.
* **Input**: Pass the user's requirement (or bug symptoms, logs, stack trace, and repro steps) plus relevant workspace context.
* **Expected Output**:
  * **For Features**: Core objective, In-Scope / Out-of-Scope, User Stories, testable BDD (`Given / When / Then`) acceptance criteria, Navigation/UI state matrix (`Destinations.kt`, `MainNavigation.kt`), Room/ViewModel data impact, Android edge cases, and an ordered subtask breakdown.
  * **For Bugs**: Root Cause Analysis (RCA) with culprit component/lines, trigger condition, expected vs. actual behavior, edge cases, regression risks, and ordered remediation subtasks.
* If `business-analyst` surfaces blocking product ambiguities, clarify with the user before proceeding to Phase 2.

### Phase 2: Implementation & Unit Tests (`android-compose-developer`)
* **Invoke**: `invoke_subagent` with `TypeName: "android-compose-developer"`, `Role: "Android Compose Developer"`.
* **Input**: Pass the approved specification, acceptance criteria / RCA, and ordered subtask breakdown from Phase 1.
* **Required Actions**:
  1. Implement all subtasks following Foodomer's architecture (UDF, state hoisting, `ui/theme/`, `ui/components/core/`, Room/repository separation, `viewModelScope` + `Dispatchers.IO`).
  2. Add or update unit tests covering the new logic, ViewModel states, validation rules, or bug regression case.
  3. Run build and unit test verification:
     ```bash
     ./gradlew assembleDebug testDebugUnitTest --no-daemon
     ```
  4. Return the exact list of added/modified/deleted files, summary of changes, and exact build/UT command results.

### Phase 3: Code Review Loop (`code-reviewer`)
* **Invoke**: `invoke_subagent` with `TypeName: "code-reviewer"`, `Role: "Code Reviewer"`.
* **Input**: Pass the original requirement/spec, list of changed files, and instructions to inspect the diff (`git diff` / `git status`) and verify tests.
* **Gate**:
  * If `code-reviewer` returns **`CHANGES REQUESTED`** or **`BLOCKED`**: send the findings to the existing `android-compose-developer` subagent (`send_message`) to fix all `CRITICAL`/`HIGH` (and relevant `MEDIUM`) issues, re-run `./gradlew assembleDebug testDebugUnitTest --no-daemon`, and re-submit to `code-reviewer` via `send_message` until the verdict is **`APPROVED`**.
  * Proceed to Phase 4 only after `code-reviewer` returns **`APPROVED`** and unit tests + debug build pass after the final edit.

### Phase 4: Report Generation (`./.agents/report/`)
* Create directory `./.agents/report/` if it does not exist.
* Write the report to `./.agents/report/<YYYY-MM-DD>-<feature|bug>-<slug>.md` (e.g., `./.agents/report/2026-11-30-feature-qr-share.md`).
* The report **must** cover all five required sections: **Task Description**, **Tasks Completed**, **Files Changed**, **Code Review Result**, and **UT & Build Result**.

---

## Report Template

```markdown
# [Feature | Bug Fix] Report: [Title]

- **Date**: [YYYY-MM-DD]
- **Type**: [Feature | Bug Fix]
- **Status**: Completed & Approved
- **Subagents Involved**: `business-analyst`, `android-compose-developer`, `code-reviewer`

## 1. Task Description
[Concise description of the user requirement or bug report, scope, and acceptance criteria / root cause summary.]

### Acceptance Criteria / Verification Goals
- [x] Criterion 1
- [x] Criterion 2

## 2. Tasks Completed
- [x] **TASK-1** (`business-analyst`): [Requirements analysis / RCA & subtask breakdown]
- [x] **TASK-2** (`android-compose-developer`): [Implementation subtask]
- [x] **TASK-3** (`android-compose-developer`): [Unit tests added/updated]
- [x] **TASK-4** (`code-reviewer`): [Code quality, Compose, Room & security review]

## 3. Files Changed
| File Path | Action | Description |
| :--- | :--- | :--- |
| `app/src/main/java/...` | Added / Modified / Deleted | Summary of changes |
| `app/src/test/java/...` | Added / Modified | Unit tests covering ... |

## 4. Code Review Result
- **Verdict**: `APPROVED`
- **Overall Quality Score**: `[X/10]`
- **Summary & Resolved Findings**:
  - [List any findings raised during review and confirm how they were resolved, or state "No blocking issues found."]

## 5. UT & Build Result
- **Build Command**: `./gradlew assembleDebug --no-daemon` -> `BUILD SUCCESSFUL`
- **Unit Test Command**: `./gradlew testDebugUnitTest --no-daemon` -> `BUILD SUCCESSFUL` ([N] passed, 0 failed, 0 skipped)
- **Notes**: [Any additional manual/device verification notes or edge-case coverage details.]
```
