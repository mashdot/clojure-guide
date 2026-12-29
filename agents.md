# Clojure coding-agent guide

How AI coding agents (Claude Code, opencode and others) edit and check
Clojure and ClojureScript code reliably. It is project-neutral: a project's
own facts (its tasks, layout and conventions) belong in its AGENTS.md or
CLAUDE.md, which points here. Why the code is shaped as it is lives in
`philosophy.md`; this file is about the mechanics of changing it.

The tools come from bhauman/clojure-mcp-light, pinned to one commit
(v0.2.3). Nothing is installed: Babashka fetches and caches it on first use.

    CLJ_EVAL='{:deps {io.github.bhauman/clojure-mcp-light {:git/url "https://github.com/bhauman/clojure-mcp-light.git" :git/sha "aa29071c5932f5e79210d391d7397249f1435e82"}}}'

The project's own test task (and its linter) decides whether a change is
done. Nothing below replaces it. It decides only for the version it ran on:
**test on the version you deploy**. A call to Java that works in one Babashka
may be missing from another, so have a test compare the two versions.

## 1. Edit, lint; repair when a delimiter breaks

After writing or editing a `.clj`, `.cljc`, `.cljs`, `.bb` or `.edn` file:

    clj-kondo --lint path/to/file.clj

If it reports an unbalanced or mismatched delimiter, repair with the tool:

    bb -Sdeps "$CLJ_EVAL" -m clojure-mcp-light.paren-repair path/to/file.clj [more files]

- **Lint must be clean** (0 errors, 0 warnings) before running tests:
  clj-kondo catches unbalanced delimiters, unresolved symbols and wrong
  arity at once, far cheaper than a test run. Where a finding is noise (code
  that is evaluated with names bound by something else, such as a site
  engine's templates), the project says so in `.clj-kondo/config.edn`, with
  a comment giving the reason. Never leave noise to be read past: a real
  finding hides in it.
- **Never count or patch delimiters by hand.** No `sed` or `awk` paren
  arithmetic, no "one closer short on line 227" edits. That is the paren
  edit death loop: each manual fix misreads the last one.
- `paren-repair` fixes delimiters with parinfer, which **trusts
  indentation**, then formats the whole file with cljfmt. Indent the code as
  you mean it and the closers land where you meant them. Expect cljfmt to
  change a few lines of indentation you did not touch; that is the formatter,
  not your edit.
- **If one repair does not settle it, stop and rewrite the whole top-level
  form** (or the file) from scratch. Do not iterate.
- Prefer rewriting a whole top-level form over line patches whenever the
  form is deeply nested (route tables, nested maps, `let` and `cond` chains).
- Repair used to be run after every edit. The tool's author no longer
  recommends that: recent models seldom break delimiters. A model that
  often does should still run it after every edit, and a project may say so
  in its own AGENTS.md.

## 2. Balanced is not the same as correct

Repair fixes balance, not meaning. A closer on the wrong line can swallow an
argument and still lint clean:

    (is (= expected actual "newest first"))   ; WRONG: = gets 3 args, always false
    (is (= expected actual)
        "newest first")                        ; right: the message belongs to is

- Put an `is` message **on its own line** after the assertion.
- Read the repaired form back before running tests.
- A project's rules test catches this one for good:
  `(is (empty? (rules/swallowed-messages ["test"])))` (see the README).

## 3. Working in a running REPL (clj-nrepl-eval)

Clojure is developed inside the running program, and an agent should work
that way too: look before assuming, and try a change as it is made.
`clj-nrepl-eval` sends code to a running nREPL:

    bb nrepl-server 0 &             # Babashka nREPL, for bb-compatible code
    # or a JVM nREPL from the project's own alias, such as clojure -M:nrepl
    bb -Sdeps "$CLJ_EVAL" -m clojure-mcp-light.nrepl-eval -p <port> <<'CLJ'
    (require '[some.ns :as s] :reload)
    (s/f 1)
    CLJ

- **Know whose REPL it is.** Port 0 picks a free port and prints it; use
  that number. A port someone else is using belongs to another program, and
  code sent there runs against their files. `(System/getProperty "user.dir")`
  says which folder a REPL was started in.
- **Use it to find out.** Call the function with a real input before
  changing it. Inspect the value a step actually returns; do not guess its
  shape from the source. Reproduce a bug before fixing it, and run the same
  call again after. Read a docstring or a namespace's public names from the
  running program.
- **Code lives in files.** Write or change a function in its file (section
  1), then `(require 'the.ns :reload)` or `(load-file "src/…")` and call it.
  What is sent through the REPL is the call, not the definition.
- It **repairs delimiters before it evaluates**, so a large form can be
  silently rewritten and evaluated as something you did not write (the
  symptom: an arity error on a call you wrote correctly). That is why a big
  form goes in a file and never straight through the REPL.
- Use a heredoc, so the shell needs no escaping. The session persists
  between calls; require with `:reload` after an edit.
- What the REPL showed is evidence, not the verdict: the project's test and
  lint tasks decide whether a change is done. A check worth keeping becomes
  a test.
- Stop any server you started when you are finished, and no other. If an
  eval hangs, kill your server and start it again.

### Between edits: one namespace at a time

The whole test task is for the end. While working, run the tests of the
namespace you are changing:

    # JVM, with cognitect's test-runner in the :test alias
    clojure -M:test -n my.ns-test
    # Babashka
    bb -cp src:test -e "(require 'my.ns-test) (clojure.test/run-tests 'my.ns-test)"
    # ClojureScript, with a shadow-cljs :node-test build named :test
    npx shadow-cljs compile test && node <the build's :output-to> --test=my.ns-test

The Babashka line prints failures but still exits 0: read the summary. A
project whose commands differ gives its own in AGENTS.md.

### ClojureScript

- **Keep logic in `.cljc`.** Then everything above works on it from a JVM or
  Babashka REPL, with no browser. `.cljs` is for what touches the page.
- **Run its tests on node too** before saying it is done. Passing on the JVM
  is not enough: numbers, regular expressions and host calls differ.
- **Read the compiler's warnings.** `shadow-cljs compile` exits 0 with "Use
  of undeclared Var" in its output, so a script sees success. Aim for
  `0 warnings`.
- What only a browser shows (focus, layout, how a gesture feels), no test
  here covers: say it was not checked, and what the owner should try.

## 4. Layout and naming

Follow the community *Clojure Style Guide* (guide.clojure.style) for
layout, naming and idioms; cljfmt (section 1) applies most of its layout.
Where a project's own code already differs, follow the project:
consistency within a project matters more.

Where the project has a format check (`bb fmt:check`, or `cljfmt check`),
the files you changed must pass it, as they must pass lint. Format only
those files. Where it has none, match the code around yours.

Comments say why, never what (`philosophy.md`, rule 11). Do not narrate a
change in a comment ("now handles nil", "added for X"): that belongs in the
commit message. Before explaining a form, try a name for it.

## 5. The shape of the code

The twelve rules in `philosophy.md` say what the code should look like. In
short (the wording there is the rule; read it before a design decision):

1. Simple (not intertwined) over easy (familiar).
2. Domain data is plain maps, vectors, sets, keywords, strings and numbers.
3. Decisions are pure; effects are separate, and returned as data.
4. Time is an argument.
5. Record facts; work out current state from them.
6. Check values at the edges, and again just before anything dangerous.
7. One namespace per outside service.
8. Change by adding; never change what a name others depend on means.
9. Write the problem down, and compare two approaches, before the code.
10. Add structure only for a real need.
11. Code says what; comments say why.
12. A person answers for the work.

Rules 3 and 4 are checked mechanically and worth knowing before the first
edit:

- **Every namespace says what it is** in the first word of its docstring:
  `Decision:` (pure: values in, values out, no disk, network, environment,
  clock, chance or state) or `Effect:` (touches the world). A Decision never
  requires an Effect.
- **Time is an argument.** Nothing that decides reads the clock; `now` or
  `today` is passed in.

Two checks enforce it. One matches source text, so a local name that
looks like an effect (a helper called `sh`) fails it: rename it rather than
weaken the check. The other asks clj-kondo what each name resolves to,
so an alias (`jio/file`) or `rand` passed as a value does not slip
past.

## 6. People

An agent is automation the owner directs, and the owner answers for the
work (`philosophy.md`, rule 12 and "The people who make things").

- **Design decisions are the owner's.** For a choice that is hard to undo,
  set out the problem and at least two options (rule 9), and stop.
- **Keep a change small enough to read.** The owner reads everything that is
  merged. Do not add clean-up beside the change that was asked for.
- **Say what was checked and what was not.** Never report a source as read,
  a test as run or a quote as exact when it was not.
- **Write to nobody unasked.** No issue, pull request, review comment, email
  or forum post on anyone else's project. If the owner asks for one, draft
  it for the owner to send: short, the facts, a reproduction.
- **Read a project's contribution rules first.** Clojure, its contrib
  libraries and Leiningen accept no generated code: do not prepare a patch
  for them. Tell the owner what you found instead.
- **Mark the work.** A commit made with an agent says so, with a
  `Co-Authored-By` trailer or the project's own convention.

## 7. Working alongside other agents

For when more than one agent changes a project at the same time. Where the
project's AGENTS.md sets its own way of working together, follow that.

- **Split only what is independent.** If two tasks meet at a function or a
  map, settle its name and shape first and write it in both briefs. If that
  cannot be settled yet, it is one task.
- **One coordinator**, a person or an agent, writes the briefs
  (`templates/task-brief.md`), combines the work and reports to the owner.
  Design decisions are still the owner's (section 6).
- **One worktree each**, beside the project and not inside it, so that
  `../clojure-guide` still leads here:

      git worktree add ../myproject-<task> -b <task>

  If your tool puts worktrees inside the project (Claude Code uses
  `.claude/worktrees/`), link the guide in beside them, once:

      ln -s ../../../clojure-guide .claude/worktrees/clojure-guide

  Files git ignores (`.env`, `node_modules`) are not in it. Ask before
  copying a secret. An agent that only reads needs no worktree.
- **One REPL each**, started in that worktree, on its own port (section 3).
- **One owner for each file.** No file is in two briefs. Files that everyone
  needs (`deps.edn`, `bb.edn`, a shared schema, AGENTS.md) are the
  coordinator's: ask for the change, do not make it.
- **Leave alone what is not yours.** A change, branch or server you did not
  make belongs to someone. Never undo, tidy or stop it; say what you found.
- **Combine one branch at a time**, and run the project's whole test task and
  linter after each. Two branches can each pass and fail together.
- **Someone else reviews.** The agent that wrote a change does not approve
  it. The reviewer runs the work: a report that says "tests pass" is a claim
  until someone has seen them pass.
