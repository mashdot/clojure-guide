<!-- The section every project's AGENTS.md starts with. Adjust the path to
     where the guide is checked out; the project's own facts follow it. -->

## Clojure

Before editing Clojure, read `../clojure-guide/agents.md`: lint clean
after every edit; repair a broken delimiter with `paren-repair`, never by
hand; check assumptions in the running REPL, with code kept in files. Before a design decision, read the rules in
`../clojure-guide/philosophy.md` ("The rules, in one place").
`docs/philosophy.md` says which of them this project follows, where, and
where it does not. Change the code and that note together.

`bb test` decides whether a change is done.
