<!-- A brief for handing one Clojure task to a coding agent. Fill in each part
     and delete the comments. If "Behaviour" or "When refused" cannot be
     filled in, the design is not finished: settle it before handing over. -->

# Task: <one line>

**Project:** `<path>`. Read its AGENTS.md first, and the
`clojure-guide/agents.md` it points to.

**You may:** <edit these files | read only, answer in the reply>. Do not
commit, and do not change anything outside this task.

<!-- Only when other agents work at the same time (clojure-guide/agents.md,
     section 7); otherwise delete this part. -->
**Work in:** `<worktree>`, with your own REPL. **Others are changing:**
`<files>`. Leave those alone.

## The problem

<!-- Who needs this, and what they cannot do today. Not the fix. -->

## Behaviour

<!-- Name each function or action with its arguments, and say what it
     returns. One line per rule. Say what decides a tie, and what keeps its
     order. -->

- `<namespace/function [args]>`, <pure | effect>:
  - <rule>

## What must stay true

<!-- Invariants, by name where the code has one. Do not list the traps you
     know of here: keep them for the review. -->

- Whenever the input is a valid `<schema>`, so is the result.

## When refused

<!-- Missing, repeated or forbidden input: what comes back, and that nothing
     else happens. -->

## Follow the example of

<!-- The nearest existing function and its test. -->

- `<file>`, `<function>`; tests as in `<test file>`

## Before you answer

1. Write the tests and run them, with the existing tests of each namespace
   you changed. If you may not edit the project, use a scratch copy.
2. Lint, and run the project's format check if it has one.
3. End with at most ten lines: what you decided where this brief left room,
   what you ran and its result, and **what you did not check**.

<!-- For whoever reviews: run the work yourself instead of trusting the
     report, against at least one test the agent has not seen. Read the
     decisions first; that is where a brief usually fell short. -->
