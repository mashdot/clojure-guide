# clojure-guide

A guide for building Clojure projects simply, and for the AI coding agents
that help build them. It is project-neutral: start a new project from it,
and point an existing one at it.

- **`philosophy.md`**: the talks behind a simple, data-oriented way of
  building Clojure systems (Hickey, Bernhardt, Kleppmann, Sierra, Brooks), what
  each asks of a codebase, and twelve rules drawn from them. Read it before a
  design decision.
- **`agents.md`**: how a coding agent edits Clojure reliably. Lint clean
  after every edit; repair a broken delimiter with a tool, never by hand;
  check assumptions in the running REPL; write to nobody unasked. Read it
  before editing.
- **`guide.rules`** (`src/guide/rules.clj`): rule 3 ("decisions are pure;
  effects are separate") and a few mechanical rules, as checks a project's
  tests call. Each returns a list of problems, empty when all is well.
- **`templates/`**: what a new project starts with.

## Adopting it

Check this guide out beside the project, and in the guide's folder run
(Babashka and clj-kondo must be installed):

    bb setup ../my-app                # tests run on Babashka
    bb setup ../my-app --jvm          # tests run on the JVM
    bb setup ../my-app --name shop    # the namespace is not the folder's name

It makes the folder if there is none, writes the files below with the
project's name, the guide's path and its newest pushed commit filled in, and
says what to do next. It never changes a file that is already there: it
lists those, for you to copy in what you want.

In an existing project the rules test names every namespace not yet marked.
To go a step at a time, give the checks in `rules_test.clj` only the folders
you have done, and widen them as you go.

What it sets up, or what to do by hand:

1. **Agents.** Start the project's AGENTS.md with `templates/AGENTS.md`;
   below it, write only what is particular to the project. Copy
   `templates/CLAUDE.md` (Claude Code) and `templates/opencode.json`
   (opencode), which load `agents.md` for the agent. Claude Code asks once
   to approve a file outside the project. If the guide is somewhere else,
   change the path in all three.
2. **The philosophy note.** Copy `templates/philosophy-note.md` to the
   project's `docs/philosophy.md` and fill in each rule: how the project
   follows it, where, or why not. Keep it true as the code changes.
3. **The rules test.** Copy `templates/test/myproject/rules_test.clj` into
   the project's `test/`, and change `myproject` to the project's name in
   the folder and the namespace (`my-app` in a namespace is `my_app` as a
   folder). Then one of:
   - **Babashka:** start from `templates/bb.edn`, change `myproject` there
     too, and run `bb test`: the tests, then the linter.
   - **the JVM:** start from `templates/deps.edn`, and run
     `clojure -M:test`, then `clj-kondo --lint src test`. Say so in
     AGENTS.md, where the template names `bb test`.

   Either way the guide is a dependency of the tests only, so a build or
   deploy never needs it. Replace `<commit>` with the one to use
   (`git ls-remote https://github.com/mashdot/clojure-guide.git HEAD`
   prints the newest):

   ```clojure
   :extra-deps {io.github.mashdot/clojure-guide {:git/sha "<commit>"}}
   ```

   or, to follow the checkout beside the project as it changes,
   `{:local/root "../clojure-guide"}`. Mark each namespace's docstring
   `Decision:` or `Effect:` and run it.
4. **Lint.** Start from `templates/.clj-kondo/config.edn` and
   `templates/.gitignore`, and make `clj-kondo --lint src test` clean.
   clj-kondo must be on the PATH; the rules test uses it too.

To hand one task to an agent, fill in `templates/task-brief.md`. For several
agents at once, see `agents.md`, section 7, and give each its own brief.

## The checks

| Function | Finds |
| --- | --- |
| `(unmarked dirs)` | namespaces whose docstring does not start `Decision:` or `Effect:` |
| `(misplaced root)` | for projects that keep the kinds in `src/decision/` and `src/effect/`: a namespace in the wrong one |
| `(impure-decisions dirs)` | a Decision that requires an Effect, or touches the disk, network, environment, clock, chance or state |
| `(effect-calls dirs)`, `(effect-calls dirs extra-vars)` | the same as `impure-decisions`, as clj-kondo resolves each call: through aliases, `rand` passed as a value, `@x`, `LocalDate/now` but not `LocalDate/parse`; a local named `sh` passes |
| `(impure-files dirs)` | the same for files pure by contract that have no `ns` (a site's layouts) |
| `(key-holders paths)`, `(key-holders paths extra-patterns)` | a secret's value in a text file of any kind, in a folder or named by itself, so the config and deploy files too (Stripe, Resend, AWS, GitHub, Slack, PEM, and the project's own formats) |
| `(swallowed-messages dirs)` | `(is (= a b "message"))`: the message closed inside `=` |

There are two purity checks, and a project runs both. `impure-decisions`
reads source text against one pattern (`effects-on-the-world`): fast, no
setup, and it sees forms clj-kondo cannot tell apart, such as
`(java.util.Date.)`; a local name that looks like an effect (a helper
called `sh`) fails it, so rename the name rather than weaken the pattern.
`effect-calls` asks clj-kondo (which must be on the PATH) what each name
resolves to, against `effect-vars`, `effect-classes` and `effect-methods`,
so an aliased `jio/file` or a `rand` passed as a value cannot slip past.
A project adds its own effect namespaces as the second argument, in the
shape of `effect-vars`: `{'myproject.db :all}`.

In `.cljs` and `.cljc` files, `impure-decisions` and `impure-files` also
catch the browser (`effects-in-the-browser`): any `js/` name except those
that only compute, such as `js/parseInt` and `js/Math.abs`. Neither purity
check sees inside a JavaScript library (`["react" :as react]`), or knows
that a value passed in is part of the page (`(.focus el)`): that is for the
reader.

It runs on Babashka, which has its libraries built in; `deps.edn` adds
them for the JVM. `bb test` runs the guide's own tests and clj-kondo.

## How this was made

Tom Herbert used AI to help search for the sources behind this guide and to
collate them into these guidelines. The purpose is to guide agentic coding
so that it reflects the values and guidelines of humans: the ideas are those
of the people credited in `philosophy.md` under "Sources", not the AI's.

Being credited is not endorsement. Several of those people object to
generative AI, and Clojure itself accepts no generated code. What they say,
and what it asks of anyone using an agent, is in `philosophy.md` under "The
people who make things" (rule 12).

## Licence

The code (`src/`, `test/`, `templates/`) is under the Eclipse Public License
2.0 (`LICENSE`). The writing (`philosophy.md`, `agents.md`, this README) is
under Creative Commons Attribution 4.0 International (`LICENSE-docs`): reuse
and adapt it, with credit and a link to this repository.
