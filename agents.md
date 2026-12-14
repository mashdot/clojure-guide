# Clojure coding-agent guide

How AI coding agents (Claude Code, opencode and others) edit and check
Clojure and ClojureScript code reliably. It is project-neutral: a project's
own facts (its tasks, layout and conventions) belong in its AGENTS.md or
CLAUDE.md, which points here. Why the code is shaped as it is lives in
`philosophy.md`; this file is about the mechanics of changing it.

The tools come from bhauman/clojure-mcp-light, pinned to one commit
(v0.2.2). Nothing is installed: Babashka fetches and caches it on first use.

    CLJ_EVAL='{:deps {io.github.bhauman/clojure-mcp-light {:git/url "https://github.com/bhauman/clojure-mcp-light.git" :git/sha "cf48cc6ab1d79809a97a74355492d44ee3bbc4ba"}}}'

The project's own test task (and its linter) decides whether a change is
done. Nothing below replaces it.

## 1. Edit, repair, lint: after every change

After writing or editing a `.clj`, `.cljc`, `.cljs`, `.bb` or `.edn` file:

    bb -Sdeps "$CLJ_EVAL" -m clojure-mcp-light.paren-repair path/to/file.clj [more files]
    clj-kondo --lint path/to/file.clj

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
- **Lint must be clean** (0 errors, 0 warnings) before running tests:
  clj-kondo catches unbalanced delimiters, unresolved symbols and wrong
  arity at once, far cheaper than a test run. Where a finding is noise (code
  that is evaluated with names bound by something else, such as a site
  engine's templates), the project says so in `.clj-kondo/config.edn`, with
  a comment giving the reason. Never leave noise to be read past: a real
  finding hides in it.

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

## 3. Evaluating in a running REPL (clj-nrepl-eval)

`clj-nrepl-eval` sends code to a running nREPL:

    bb nrepl-server 7888 &          # Babashka nREPL, for bb-compatible code
    # or a JVM nREPL from the project's own alias, such as clojure -M:nrepl
    bb -Sdeps "$CLJ_EVAL" -m clojure-mcp-light.nrepl-eval -p 7888 <<'CLJ'
    (require '[some.ns :as s] :reload)
    (s/f 1)
    CLJ

- **Only short probes** (one to three lines): call a function, inspect a
  value, time something.
- It **repairs delimiters before it evaluates**, so a large form can be
  silently rewritten and evaluated as something you did not write (the
  symptom: an arity error on a call you wrote correctly). Never develop a
  big form by sending it through the REPL: write it to a file (section 1),
  then `(require 'the.ns :reload)` or `(load-file "src/…")`.
- Use a heredoc, so the shell needs no escaping. The session persists
  between calls; require with `:reload` after an edit.
- The REPL decides nothing: the project's test and lint tasks decide whether
  a change is done.
- Stop any server you started when you are finished. If an eval hangs, kill
  the server and start it again.

## 4. Layout and naming

Follow the community *Clojure Style Guide* (guide.clojure.style) for
layout, naming and idioms; cljfmt (section 1) applies most of its layout.
Where a project's own code already differs, follow the project:
consistency within a project matters more.

Comments say why, never what (`philosophy.md`, rule 11). Do not narrate a
change in a comment ("now handles nil", "added for X"): that belongs in the
commit message. Before explaining a form, try a name for it.

## 5. The shape of the code

The twelve rules in `philosophy.md` say what the code should look like. Two
are checked mechanically and worth knowing before the first edit:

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
