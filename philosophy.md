# Philosophy for Clojure projects

The talks behind a simple, data-oriented way of building Clojure systems: what
each argues, and what it asks of you in practice. It is project-neutral. A
project links to it rather than copying it, and adds a short note of its own
saying which rules it follows, where, and where it does not
(`templates/philosophy-note.md`). Rule 3 can be checked by a test:
`guide.rules` (see the README).

It is written for people and for the coding agents they direct, so that
generated code follows what the people cited here argued for. What those
people say about such agents is in "The people who make things", and should
be read first.

The summaries are in our own words, with a few short quotes. Each talk ends
with **In practice**, the rules it suggests for a codebase. Where a talk
rests on a published description and not a full transcript, that is said.

## The thread

Most of these talks are one argument seen from different distances.

1. **Keep things apart.** Complexity is things braided together (*Simple Made
   Easy*). Value, identity, state and time braided together is what makes
   mutable objects hard (*Are We There Yet?*). Decision braided with effect is
   the same fault one level up (*Boundaries*).
2. **Record what happened; work out the rest.** Facts are never overwritten
   (*The Value of Values*). A database is an accumulation of facts with
   everything else derived (*Deconstructing the Database*, *Turning the
   Database Inside-Out*).
3. **Meet in plain data.** The parts of a system, and systems with each other,
   exchange maps and vectors, not language-specific objects (*The Language of
   the System*, *Effective Programs*).
4. **Change by adding.** A commitment to others is not taken back
   (*Spec-ulation*).
5. **Think first, and add only the structure you need.** (*Hammock Driven
   Development*, *Design in Practice*, *Components*.)
6. **People make things, and answer for them.** (*Clojure Etiquette*, *A
   History of Clojure*, *How to Make Things, and Why*.)

## The rules, in one place

If you read nothing else, adopt these. Each is argued below.

1. Pick **simple** (not intertwined) over **easy** (familiar, at hand) when
   they conflict. Judge a tool by the running system it produces, not by how
   pleasant it is to type. Where a real constraint forces the easy way, write
   down the constraint and what would make you come back.
2. **Data first.** Domain information is plain maps, vectors, sets, keywords,
   strings and numbers. No records or classes for domain data.
3. **Decisions are pure; effects are separate.** A function that decides takes
   values and returns values. A function that acts decides nothing. Effects
   are returned as data and carried out at the edge.
4. **Time is an argument.** Nothing that decides reads the clock. Pass `now` or
   `today` in.
5. **Facts, not places**, for what you own and must remember. Record what
   happened as immutable facts. A correction is a new fact. Work out current
   state from the facts when needed; do not store it. Secrets and working
   state are not facts worth keeping ("Where the talks do not fit"). Say in
   writing which is which.
6. **Check values at the edges**, where the outside world comes in. Inside,
   trust what you are given, with one exception: **check again just before
   anything dangerous**, such as opening a file, redirecting, running a
   command or writing a secret to a log ("Where the talks do not fit").
7. **One place per outside service.** Each external service is used from one
   namespace, so its quirks stay in one place.
8. **Change by adding**, wherever someone else depends on the name. Add a key,
   a fact type, a function, a namespace. Never change what an existing name
   means, and never take something away that someone depends on. Where nobody
   does (one owner, one repository), say so and rename freely.
9. **Write the problem down before the code.** State it as its cause, not as
   the fix you want. List what is known and unknown. Compare at least two
   approaches against criteria you name.
10. **Add structure only for a real need.** The simplest function that meets a
    need; no general mechanism until the third case.
11. **Code says what; comments say why.** Before writing a comment, make the
    code clear: a name, a `let` binding or a small function in place of a
    sentence. A comment says what the code cannot: the reason, the
    constraint, the option turned down. A docstring is the contract for
    callers: what goes in and what comes out.
12. **A person answers for the work.** An agent is automation: it has no
    judgement to lean on and takes no responsibility. A person states the
    problem and makes the decision, reads and can explain what is merged,
    and says where an agent was used. Nothing generated goes to another
    person or project unasked, and never to one that refuses it.

---

## 1. *Simple Made Easy*
Rich Hickey, Strange Loop 2011.

### The argument

- **Simple** is about structure: one fold, one braid, one role, one concept.
  It is objective: you can look at a thing and see whether it is entangled with
  another. It is not about counting. One thing can be complex and ten things
  can be simple.
- **Easy** is about nearness, in three senses: physically at hand, familiar,
  within your capability. It is relative: easy for whom?
- People say "simple" and mean "familiar", and then no objective discussion of
  a design is possible.
- **Complect** is the verb for braiding things together. Programmers judge
  *constructs* (languages, libraries, syntax) by how pleasant they are to
  write, but a business ships *artifacts*: running software over years. A
  construct should be judged by the artifact it yields.
- We reason about software to change it, and complexity is what limits that
  reasoning. A person holds a few things in mind at once, and every
  entanglement adds to them.
- Tests and types are **guardrails**: they stop catastrophe but do not steer.
  Every bug found in the field passed both. They do not remove complexity.
- Ease gives speed at the start and loses it over the long run; simplicity
  starts slower and keeps going. (He says the graph is invented.)
- **Incidental** complexity is the kind we bring ourselves, by our tools.
  Quoted: "It's your fault if you don't have a simple system."

### What complects, and what is simpler

| Complecting | Braids | Simpler |
| --- | --- | --- |
| State, objects | value with time | values; managed references for time |
| Methods | function with state, namespace | functions; namespaces |
| Variables | value with time | values |
| Inheritance | types | polymorphism à la carte |
| Switch, matching | many things with one place | open polymorphism |
| Syntax | meaning with order | data |
| Loops | what with how | set functions |
| Actors | what with who | queues |
| ORM | | declarative data manipulation |
| Conditionals scattered through code | | rules |
| Inconsistency | | transactions and values |

State is never simple. It braids value and time, and it infects everything that
touches it; encapsulation does not contain it. This has nothing to do with
concurrency, only with understanding a program.

### Questions to ask of a design

Who, what, when, where, why, how, kept in separate places. *What* as small
sets of operations. *Who* as parts passed in as arguments. *How* behind
polymorphism. *When* and *where* decoupled by queues. *Why* as rules a
non-programmer can read. *Information* as plain maps and sets, not wrapped in
objects.

Develop "entanglement radar". Choose simpler constructs, spend time simplifying
before building, and accept that simple designs often have more separate parts.
They are easier to change, which is the point.

### In practice

- When two options conflict, write down which is simple and which is easy.
  Choose simple, and say so in the commit or the doc.
- A green test suite does not show that the code got simpler. Ask separately.
- Do not wrap state in a module and call it contained. If callers must know
  about the state, they are stateful too.
- Give each external concern (money scheduling, mail, storage) exactly one
  owner. Two schedulers that must agree is a bug waiting.

---

## 2. *The Value of Values*
Rich Hickey, GOTO 2012.

### The argument

- **Information** is facts: events or things known to have happened. A fact is
  a record of something done, not a storage slot.
- **Place-oriented programming:** whenever new information replaces old, you
  are doing it, in memory, in a row, or in a file. It dates from machines with
  tiny memories, where the programmer had to account for every address. That
  constraint is gone; the habit stayed. Places are acceptable only while a
  value is being built, before anyone else sees it.
- **Values** are immutable and semantically transparent. A string is a value
  because it is immutable; composites of values are values.
- **What values give you:** sharing without copies or locks; perception of the
  whole thing at once; conveying exactly what you meant when you send one;
  remembering (hold a reference); reproducing bugs (a customer's input and query
  can be mailed to a developer); easy test data in any language; language
  independence; generality from a few shapes; aggregates that are themselves
  values; coordination without locks; and caching anywhere.
- A place "has no role in an information model."
- **Facts do not change.** A friend's new email address does not make the old
  one false: there is a new fact, and the old remains true of its time. "You
  cannot update a fact." Decisions rely on comparing facts across time: trends,
  rates, change. A system holding only the current value cannot support them.
- Version control and logs are how we already treat the things we care about.
  Big data is a symptom: businesses want the history they threw away.

### In practice

- Store facts as immutable maps with a kind (`{:type :order/placed ...}`) and a
  time. Never update or delete one. A correction is a new fact.
- Current state is a pure function of the facts (`(reduce apply-fact initial
  facts)`). Do not store it. Any "current" column is a cache that can disagree.
- Sort facts by when they happened, not by when they arrived, so late
  messages fold in the right order.
- Keep real captured inputs (webhook payloads, request bodies) as test
  fixtures. They are values and they reproduce bugs.

---

## 3. *Are We There Yet?*
Rich Hickey, JVM Language Summit 2009.

### The argument

- Mainstream languages are "all different cars, but they're all on the same
  road": single dispatch, mutable objects, shared Smalltalk ancestry.
  Differences of syntax or typing matter less than that shared base.
- The worst complexity is **disguised as simplicity.** Manual memory
  management was one (GC removed it); mutable objects are another. You cannot
  know whether the thing you hold will stay stable, and concurrency is "the
  straw that breaks the camel's back".
- Pure functions are better bricks than objects: immutable in, immutable out,
  no time. But a real program is a *process* that runs indefinitely and meets
  the world. Objects try to model that by **conflating identity, state, time and
  behaviour**, with no explicit notion of time.
- **Definitions:**
  - *Value*: immutable. 42 is a good one.
  - *Identity*: a label (Fred, the river) for a causally related series of
    values. A mental overlay, not a thing in the world.
  - *State*: a snapshot, the value of an identity at a point in time. So
    "mutable state" is not a coherent idea.
  - *Time*: only a relation: before, after, at the same time. Derived.
- Whitehead's process philosophy: reality happens in atomic transitions, the
  future is a function of the past, and continuity is something we derive from
  them. "There's no such thing as a mutable object."
- **Observers.** We perceive the past, in snapshots. Perception is massively
  parallel and does not stop what it watches. "We don't get to stop the world,
  especially not to observe it." Keep perception out of the timeline: action is
  sequential per entity; perception can be parallel and must never interfere.
- Building it takes efficient values (persistent structures) and explicit time
  constructs with different semantics: an atomic reference for one identity,
  agents for asynchronous updates, transactions to coordinate several, and
  multi-version history so readers never block writers. If you need a
  transaction just to read consistently, time has been modelled wrongly.
- He asks for: immutable values by default; time made explicit; pure functions
  for transitions; snapshots for observers; declarative, parallel-friendly
  transformations; and accepting less control, since "transactionality is
  control".

### In practice

- No decision function reads the clock. `now` and `today` are arguments, so a
  date-dependent rule is tested by passing a date.
- A date arriving should change what is *worked out*, not what is *stored*.
  Nothing needs a timer to update stored state.
- A thing's state at a date is derived: `(state-at facts date)`. Ask it about
  any past date for free.
- Reads take a snapshot (a value). Do not take locks to read.
- Use `atom`, `ref` or `agent` at the edge, for the few real identities, and
  keep everything inside them as plain immutable values.

---

## 4. *Deconstructing the Database*
Rich Hickey, QCon San Francisco 2012 (first given at JaxConf 2012).

### The argument

- Most databases are **places**: an update overwrites, the same query returns
  different answers at different times, and there is no stable snapshot to hold.
  The granularity of an update and its visibility are left vague. Reads are
  coupled to coordination.
- The alternative is **accretion.** A fact already happened and cannot be
  altered; change is more facts. Storage is cheap enough to keep everything.
- The unit is the **datom**: entity, attribute, value, and the transaction that
  supplies time and provenance. Process, new information arriving, is made
  explicit as assertions and retractions. That gives audit ("what happened, and
  why?") and analysis over time.
- **Separate process from perception.** Process needs coordination and rules.
  Reading "is not a coordinated activity." Split into a transactor, storage of
  immutable segments (only a few mutable root pointers need strong consistency)
  and peers that each run their own query engine.
- **The database as a value.** The whole database is an immutable value growing
  over time, like tree rings. A query takes the database as an argument, so it
  can combine several sources, including in-memory data.
- **Basis.** Because a value is stable it can be a reference for conversation:
  *as of* a past moment, *since* a window, *with* hypothetical facts added
  locally. Queries against one basis return the same results, so a link can be
  sent and examined later.
- Costs he admits: writes go through one transactor (highly available only
  through standby), so a partition reduces write availability. A deliberate
  trade for consistency.

### In practice

- You do not need Datomic to use the discipline. An ordinary database behind
  one namespace, with an append-only table of facts, gets most of it.
- Ask of the design: "what was true on a past date?" If facts only accrete and
  a date is an argument, the answer is already yes.
- Give every fact a time it happened, a time it was recorded, and where it came
  from. They are different, and you will want all three.
- Test a hypothetical ("what if this fact were added") by folding the facts plus
  one more, locally. That is *with*.

---

## 5. *The Language of the System*
Rich Hickey, Clojure/Conj 2012.

### The argument

- Programmers equate their world with their language and its runtime. A
  language provides a memory model, calling convention, GC and coordination,
  and those guarantees hold across every library in that runtime. Once the
  software is several cooperating programs, they stop at the process boundary.
  "The programming languages pretty much stop before the system."
- A system is an ensemble of independent programs cooperating. There is no
  global supervisor. Meaning emerges from the connections.
- The decisions are in the **format**, not the protocol. Judge a format by
  extensibility, self-description, and whether the schema travels in band
  (out-of-band schemas prevent generic intermediaries). JSON relies on
  agreements that live "on a napkin".
- Remote calls dressed as local calls (RMI, DCOM, CORBA) failed for good reason.
  Systems should communicate through **plain data.** Programs are mostly verbs;
  systems mostly nouns.
- **Values in a system must be named** when large, persisted, or shared. Names
  for values can be cheap and conflict-free (UUIDs); names for identities must
  be qualified (DNS). A system needs very few identities.
- **Flow.** Organise around a production line: *transform* (pure functions),
  *move*, *route*, *remember*. Keep them separate. Queues decouple producers
  from consumers in identity and availability.
- **Failure is the normal case**, partial and uncorrelated: timeouts, retries,
  idempotent requests. "Distributed error modes are the only error modes."
- Build small services that do one thing, with small APIs and no custom
  formats. Design the abstraction early, and imagine a second implementation.

### In practice

- Where two parts of a system meet (a site and a server, two services), make the
  meeting point a data file or a documented map, and let neither call the other.
- Use edn for data you own. Qualify the keys that cross a boundary.
- Assume inbound events can arrive twice, late, and out of order. Handle each
  idempotently and apply in the order things happened.
- Return an effect as data (`{:effect :email/send ...}`) and carry it out at the
  edge. That is a message you could put on a queue later.

---

## 6. *Spec-ulation*
Rich Hickey, Clojure/Conj 2016.

### The argument

- Not a talk about `spec`; about what spec is *for*: giving something to someone
  that they can **use**, and making a **commitment** not to take it away. A
  positive promise, not a list of rules to obey.
- "Change" comes from a root of exchange or barter. Changing software without
  the consumer's participation takes something from them. The word is too vague
  to be of any use; use *growth* and *breakage*.
- **Three levels, one problem.** Functions call functions by name; namespaces
  require namespaces; artifacts declare dependencies. At each level an interface
  *requires* something of callers and *provides* something back. Build tools
  resolve a version conflict by picking one; the runtime classpath is the truth,
  and a library often runs in a context it was never tested in.
- **Semantic versioning** lumps every kind of change into one number. A major
  bump says only "you might be screwed", and not how: "you might as well
  just change the name".
- **Growth** is providing more, requiring less, or fixing without changing the
  contract. **Breakage** is requiring more or providing less. Renaming with a
  changed meaning is breakage too. For collections (maps, namespaces,
  artifacts), adding members is growth; removing is breakage.
- **Advice:** never break. Add a new function under a new name; put variants in
  a new namespace; keep old and new side by side; migrate by alias. Names should
  be enduring. His model is Maven Central: immutable and trusted.
- **Open specs.** Say what a consumer can do, not what it may not. Forbidding
  extra keys on a map turns future growth into breakage all the way up the
  chain. Tolerate unknown keys, and put strictness in a separate layer.
- Maintainers care about consumers they will never meet, and release-time
  testing is limited by that. "You should value exchange over change."

### In practice

- Stored facts: a new type or key is growth. Changing what an existing one
  means is breakage. To change a meaning, add a new type and fold both.
- Keep a fixture file with one stored fact of every type exactly as written,
  and what each must fold to. It only grows. A test over it catches an
  accidental break.
- A catalogue, config or API: adding is fine; renaming or repurposing a name
  customers hold is not. Add a new name.
- Maps flow through code with the keys a function needs and no promise about
  the rest. A function reads what it uses and ignores the rest.
- Moving customers or data over from an old system is where this talk is most
  likely needed. Plan it as adding, not as an in-place migration.

---

## 7. *Hammock Driven Development*
Rich Hickey, Clojure/Conj 2010. (Its transcript is catalogued as "Step Away
from the Computer".)

### The argument

- Most serious software failures are **misconceptions**, not defects. "Problems
  of misconception are not generally addressed by testing or type systems." A
  feature list is not a problem statement; features are attributes, not
  purposes. Avoiding a problem is not solving it.
- Problem-solving is a skill and can be practised. He recommends Pólya's *How
  to Solve It*.
- **Stages:** state the problem, in writing and aloud; understand it. Separate
  known facts, known unknowns and unknown unknowns. Gather inputs and study
  prior solutions, and criticise them hard. Be discerning about your own
  solution, and leave question marks on the page where knowledge is missing: a
  page with none missed a step. Weigh tradeoffs, which needs at least two
  candidates; listing the flaws of one is not a tradeoff.
- **Two minds.** The waking mind is analytical and tactical, takes the nearest
  hill, and critiques. The background mind, working most when you sleep, does
  synthesis, analogy and strategy. The waking mind's job is to load the
  background mind with well-framed problems.
- **Practice.** Get away from the computer; tell people you are in focus time.
  Load the problem, close your eyes, recall and rearrange it. Sleep on
  important decisions. Juggle projects so a stuck one can rest. Write down what
  you wake with. Then try it, typing little: a small answer is often a good
  sign. "Do not be afraid of being wrong."
- He does not endorse waterfall: try, return to earlier stages, revise. The
  point is only not to skip the thinking.

### In practice

- Write the needs before the code: a numbered list, each a plain sentence.
  Name tests after them. A need is tested, or on a shrinking not-yet list.
- For a decision, write at least two options and a recommendation. Do not
  list the flaws of one and call it a tradeoff.
- Keep a list of known unknowns. Park a stalled piece of work with a note on
  what is missing, and come back to it.
- Say when something has grown past its purpose, and take away before adding.

---

## 8. *Effective Programs: 10 Years of Clojure*
Rich Hickey, Clojure/Conj 2017.

### The argument

- A language author's story is rarely a grand plan. Hickey began Clojure in 2005
  after 18 years of programming and a Common Lisp scheduler that was rejected
  and rewritten in C++: four times the effort, five times the code, no faster.
  The JVM made it acceptable to organisations.
- **Situated programs.** Most valuable software is entangled with the world: it
  runs for decades, consumes and produces information, grows a memory of past
  activity, and must handle irregularity ("two for Tuesday" broke an elegant
  scheduling rule). Compilers and theorem provers define their own small
  universe; most programs do not.
- **Effective, not correct.** Reclaim the word: producing the intended result,
  by the user's definition, not satisfying a type checker. Programs are
  effective the way people are: by turning experience into predictive power.
  Information is the raw material; computation is a subset of the job.
- Information processing is the bulk of the effort and languages handle it
  poorly. Each system and library imposes its own view, and the seams cost more
  than the problem.
- **Maps, not classes.** A class gives meaning to an attribute only inside
  itself; each slice spawns another non-composable type. Positional arguments
  and product types fail as they grow. Plain associative maps are open,
  need-to-know, and composable: merge them, select from them, pass them on.
  Namespace-qualified keys tie meaning to the attribute, so data from different
  sources merges without a schema negotiation. Mismatched schemas cost real
  money (duplicate mailings).
- **edn** as a shared lingua franca: `read` and `print` are a built-in wire
  protocol. The REPL makes the running program tangible.
- Programs are never finished; rules, networks and libraries change. Dynamic
  typing, open data and runtime polymorphism lower the cost of change. He
  quotes Simon Peyton Jones, who calls ruling out certain errors "the least
  benefit" of static types, and argues that types add coupling and can force
  edits in hundreds of places when a structure changes. Verification should be
  à la carte (spec), chosen for the job.
- Libraries put you in an ecosystem; each is a relationship with protocols.
  Close: build programs that other programs can inspect and manipulate, and
  solve "problems, not puzzles".

### In practice

- Domain data is plain maps and vectors. No `defrecord` or `deftype` for it.
- Keys are plain keywords; the *kind* of a map is a qualified keyword in one
  place (`:type`, `:effect`, `:refused`).
- Check values at the edges, where the outside comes in, and not all the way
  through (rule 6 has the one exception). A schema library
  (Malli, spec) belongs there, and for configuration, so a missing value stops
  start-up with its name.
- Test against real captured inputs, not hand-written ones, because what matters
  is that the code works on what the outside actually sends.

---

## 9. *Boundaries*
Gary Bernhardt, SCNA 2012.

This summary rests on the talk's published description and excerpts of the
recording, not a full transcript.

### The argument

- Use simple **values**, not complex objects, not only to hold data but as the
  **boundaries between components.** A boundary should be a value that can be
  handed over, not a reference into someone's mutable state.
- **Functional core, imperative shell.** The core is the bulk of the program and
  holds the intelligence: it takes values and returns values, and does not change
  anything outside itself. The shell is a thin layer around it that talks to the
  world (database, mail, user input) and calls into the core. His example is a
  sweeper that reads expired users, filters them with a pure function, and emails
  each. The filter is the core; the reading and emailing are the shell. A text
  client for a feed is the same: a keypress goes to the core, which returns a
  new cursor value; the shell stores it.
- **Testing follows.** A core of values needs isolated tests with no test
  doubles. The shell needs only a few integration tests, since it has few
  branches. Mocks are a sign that logic and I/O are tangled.
- **Concurrency follows.** Every value that is struct-like and easily serialised
  is a potential message between processes; the boundary between components can
  be a value on a wire.
- Mutability, he argues, is a large part of what makes object-oriented code hard
  to isolate.
- The same split has other names. Eric Normand's *Grokking Simplicity* (2021)
  calls the core's functions **calculations** and the shell's **actions**,
  with **data** as a third kind: an action is anything whose result depends on
  when or how many times it runs, and calling one makes the caller one too.
  Decision and Effect here are calculation and action.

### In practice

- Mark each namespace as one kind: **Decision** (pure, no I/O, no clock) or
  **Effect** (touches the world). Write it in the first line of the docstring.
- Enforce it with a test: a decision namespace may not require an effect
  namespace, read the clock, or touch the disk.
- A handler is a shell: read, call a decision, carry out what it returns. If the
  branching is inside the handler, pull it out as a function of values.
- If a test of a decision needs a fake or a mock, the logic has not been pulled
  out far enough.

---

## 10. *Turning the Database Inside-Out*
Martin Kleppmann, Strange Loop 2014.

### The argument

- The usual app is a client, a stateless backend and a database. The stateless
  backend scales because it pushed all state into the database, which became a
  large shared mutable global. We spent decades removing shared mutable state
  from programs and accept it at system scale.
- The database already contains the pieces, hidden:
  - **Replication** is a stream of changes: a log of facts about what changed.
  - **Secondary indexes** are derived data, kept up to date mechanically.
  - **Caches** are derived data kept by hand: invalidation is brittle,
    concurrent writes race, cold starts overload the database.
  - **Materialized views** are the right idea, weakly implemented.

  Creating an index is one line of SQL; maintaining a cache is a mess.
- Turn it inside out: make the **event log the source of truth** and everything
  else a **derived view** (key-value, search index, analytics), rebuilt by
  replaying the log. A new view is like a new index on an existing table.
- **Write path and read path are separate.** Writes append to the log (simple,
  fast, ordered); reads come from views fitted to their queries. The log fixes
  the order, so all views apply changes in the same sequence.
- Benefits: better data (events preserve what overwriting destroys; errors can be
  traced and undone); fully precomputed caches (no cold start, fewer races); new
  features tested by building a view and moving users to it gradually. Taken
  together: simpler code, better scalability and robustness, lower read latency,
  more flexibility.
- Caveats, plainly given: transactions over an asynchronous log are an open
  problem; ad-hoc analytics want raw events; operating stream jobs is immature;
  application logic inside the database is hard to monitor and deploy.

### In practice

- It is the same claim as *The Value of Values* from the infrastructure side:
  a log of immutable facts, everything else derived.
- When a new page or report needs a new shape of the same facts, build it as
  another fold over the facts. Do not add a column.
- Rebuilding a view from the facts is the migration. Moving data from an old
  system is replaying its history as facts.
- Take the shape, not the machinery. Kafka and stream jobs only pay at a scale
  few projects have.

---

## 11. *Components: Just Enough Structure*
Stuart Sierra, Clojure/West 2014.

### The argument

- Real applications are not three layers; they send mail and texts, use several
  stores, run schedulers, and hold connections, sockets, threads and atoms.
  Where does that state live? Object languages answer with classes. Clojure has
  no default, and the temptation is a `def` of a global singleton: hard to
  reason about, test, or separate.
- Keeping state local, passing all of it in one big map, helped a little but
  recreated global state: every function sees everything, the map nests, and
  start-up order lives in someone's head.
- **A component** is a map or record with a lifecycle (`start`, `stop`) and
  declared dependencies on other components. Its constructor is pure; start and
  stop do the side effects and return an updated component. Three kinds: a
  **wrapper** of state (a connection), a **service provider** (a mail client), a
  **domain model** (customers) whose data stays plain Clojure data.
- A **system** is a map of components that starts them in dependency order
  (topological sort) and stops them in reverse, so ordering is not something to
  remember.
- **Dependency injection is `assoc`** before `start`: swap the real mail client
  for a stub that records to a channel, or a database for one created and dropped
  per test. Each test builds its own system and can run in parallel. This
  replaces `with-redefs` and `binding`, which are scoped in time and race.
- **Tradeoffs, plainly given:** it works best applied to a whole application;
  retrofitting is laborious; functions destructure their dependencies; a started
  system is large to print; the library starts and stops only the whole system.
  The stance is "just enough": a small step between globals and a framework.

### In practice

- Start with an explicit map of parts built in one function, with `start` and
  `stop` for the whole. That is already the pattern.
- Reach for the Component library when that function grows and start-up order
  starts to matter.
- A component is an effect with a lifecycle. Records are fine for parts; the
  rule against records is for domain data.
- Nothing in a decision namespace should ever receive a component. Pass the
  values it needs.

---

## 12. *Maybe Not*
Rich Hickey, Clojure/Conj 2018.

### The argument

- `Maybe` and optional fields put two things in one place: the **shape** of the
  data and what a given piece of code **requires** of it. "Two things were
  combined that should not have been combined."
- The shape (a schema) is shared and reused: an address, a user. What is
  required or provided depends on the context. Finding film times needs a
  user's id and postcode; placing an order needs the name and full address.
  Marking keys optional at the top of one schema cannot say both, and the data
  is a tree, so the requirement must be able to reach inside it.
- Split them: **schema** for the shape, **selection** for what one context
  needs. Then one schema serves every use, and changing what one function
  needs is not a change to the shape.
- `Maybe` also turns growth into breakage. A function that used to return
  `Maybe y` and now always returns `y` gives callers a stronger promise; one
  that now accepts a missing argument asks less of them. Both should be
  compatible, and in a type system both break every existing caller.
- Hickey came back to this in *In Context* (Clojure/Conj 2026): what a map
  must hold depends on where it is used, so the requirement is stated there,
  and a key nobody asked for is never an error: "select things out, don't
  reject things". Clojure 1.13 builds this into destructuring. (From the
  talk's abstract, its slides and excerpts of the recording, not a full
  transcript.)

### In practice

- Describe a map's shape once, with every key optional. Check the keys a
  function needs where that function is called from outside, not in a global
  schema.
- Take the keys you need and let the rest pass through. Do not reject a map
  for holding more than you asked for.
- When a function needs one more key, that is a new requirement on its callers:
  *Spec-ulation*'s breakage, so add a new function or give a default.

---

## 13. *Design in Practice*
Rich Hickey, Clojure/Conj 2023.

### The argument

- How the Clojure and Datomic team designs, as concrete techniques. In our
  reading it is *Hammock Driven Development* made into team practice: the same
  thinking, written down, since writing thoughts down "helps you form them".
- **Phases**, each a word with a D: *Describe* the situation, *Diagnose* the
  possible problems, *Delimit* the one you will solve, choose a *Direction*
  (strategy), *Design* (tactics, the plan), *Dev* (build it). At any point,
  *Decide* to go on or not. Not a waterfall and not iteration ("do-over"):
  incremental, like a hike that trends upward, with backtracking said aloud.
- **The problem statement** is "the most important artifact you will have": a
  short statement of the user's unmet objective and its cause. Not symptoms or
  anecdotes, and not the remedy or the feature. Refine it as you learn; do not
  let it go stale.
- **Use cases** say what a user could accomplish were the problem solved, not
  how. Leave a blank *how* column to fill in once the design exists.
- **The decision matrix** is the heart of it: a sheet, not prose, because prose
  makes contrast hard. Cell A1 says what decision is being made, for which
  problem; if A1 is empty, that is the work. Approaches are columns (when
  changing something, the first is the status quo), criteria are rows, and
  each cell says how that approach meets that criterion. Colour is the only
  judgement on the sheet: yellow for a drawback, red for blocking, green for
  better than the rest. "The answer is often an approach you don't begin
  with."
- Keep a **glossary**: define terms in one place and use them the same way.
  When a term breaks, fix it or drop it.

### In practice

- Write the problem statement first, as a cause. If it names a feature, it is a
  remedy; ask what it would fix.
- For a real choice, make the matrix: the question in A1, the current way as
  one column and at least one other, the criteria as rows. A recommendation is
  read off it, not argued beside it.
- Say which phase a piece of work is in, and when it goes back a phase.
- Small decisions do not need the whole method. Use it where a choice is hard
  to undo.

---

## 14. *Simplicity Ain't Free*
Aaron Brooks, Clojure/Conj 2026.

### The argument

- Simplicity is among the best tools in software, but "it's a tool. It comes
  with trade-offs". Treated as always right, it turns into dogma. Over years
  of Clojure projects he saw messy ones succeed and tidy ones fail.
- **What it costs.** Finding the simple parts takes time, skill and attention,
  and building up from them delays the first useful result. More parts are
  also more to keep in mind each time they are put together. An *ease
  interface* over them helps; keep it in its own namespace, and know that
  whatever is built on it is built on something tangled.
- **Constraints decide.** From Goldratt's theory of constraints: one bottleneck
  limits the whole system, and work anywhere else does not speed it up. Know
  what yours is (money, time, people, slow feedback) before choosing where to
  simplify.
- **Where not to spend it:** throwaway code; code nobody will touch again
  ("Complected code runs just as well as simple code. It's just harder to
  change"); an emergency, usually; a problem you are not yet sure is the right
  one, where something rough that tests the idea is worth more.
- **Where it pays:** code that changes often; interfaces and stored data, where
  breakage is bad; what other people build on; fragile parts, and those the
  business depends on; a problem you are close to and still circling.
- **The choice is not made once.** Some calls will be wrong, and "right choices
  become wrong choices later" as constraints change. When something changes (the
  team, the market, the size of the system), look at the trade-offs again.
- **Repair is possible.** Rewrite while the system is small. Once it is not, put
  a new interface in front of the old one and move traffic across bit by bit,
  or rebuild one painful part at a time out of simple ones.
- AI makes rough trials and refactoring cheaper. It is "not a great
  decomplexer, but it can be a good thinking partner", and it knows only what
  it is told of your constraints. The judgement stays with a person (rule 12).
- So where does simplicity apply? "Everywhere that your constraints allow."

### In practice

- Before untangling code that works, say what it will make easier to change,
  and whether that change is coming. If neither has an answer, leave it.
- Never take the easy way on a published name or a stored fact: those are the
  hardest to repair (rule 8).
- When you take the easy way on purpose, write down the constraint that forced
  it and what would make you come back. Without that it is only a mess.
- Keep the easy way behind one namespace, so that it can be replaced.
- Replace a tangled part in steps that each leave the system working.

---

## Comments and docstrings

Not a talk: the rule the community *Clojure Style Guide* states, with Martin
Fowler and Kevlin Henney behind it.

### The argument

- **A comment that says what the code does is a second copy of it.** The
  code is checked by the compiler, the linter and the tests; the comment by
  no one. When the code changes and the comment does not, the reader is told
  something false.
- **Clear the code first.** The style guide: "Good code is its own best
  documentation. As you're about to add a comment, ask yourself, 'How can I
  improve the code so that this comment isn't needed?'" Fowler, in
  *Refactoring*: "When you feel the need to write a comment, first try to
  refactor the code so that any comment becomes superfluous."
- **A comment cannot rescue unclear code.** Henney: "A comment explaining
  what a piece of code should already say is an invitation to change code
  structure or coding conventions so the code speaks for itself." Someone
  who could not say it in code rarely says it better in prose.
- **What the code cannot say is why.** Why 30 days and not 28; why this
  order; why the obvious way was tried and dropped; which outside rule forced
  the choice. That is what a comment is for, and no rewrite of the code
  removes the need.
- **A docstring is not a comment.** It is part of the name's public face:
  `doc`, the editor and the reader of the call site see it without opening
  the body. For a caller, *what* is the point: what it takes, what it
  returns, what it promises. Saying so there is the contract, not a second
  copy of the implementation.

### In practice

- Before a `;;` comment that explains what, try a name: a `let` binding for
  the intermediate value, a predicate such as `overdue?` for the condition,
  destructuring for the shape of the argument. Write the comment only if the
  need survives.
- Comments give reasons. A lint suppression, a magic number, an odd order,
  a workaround: each says why, and names the outside rule or bug where
  there is one.
- Docstrings describe the contract, not the steps: what goes in, what comes
  out, what the caller may rely on. A namespace's docstring starts
  `Decision:` or `Effect:` (rule 3).
- A schema at the edge (rule 6) states a shape better than prose, because it
  is checked. Prefer it to a comment listing keys.
- Examples go in a `(comment ...)` block, where they can be run at the REPL,
  not in prose that cannot.
- Delete a comment the code has made untrue, or that says only what the next
  line says.

---

## The people who make things

Not a talk, and not about code: what the community asks of the people in it,
and what its founders say about the automation this guide is written for.
Quotes from recordings are from their transcripts.

### The argument

- **A community of makers.** Clojure's forums are "run by, and for, people
  who make things" (*Clojure Etiquette*, from a post of Hickey's). A message
  offers something made, asks for help, or gives it. A disagreement is a
  technical argument: short, facts, logic, "leave people out of it". To
  ignore this "fails to respect the time and effort of people who make
  things".
- **Supportive, by requirement.** Hickey "established and required a tone of
  supportiveness, positivity and respect", and the community took it up as
  its own (*A History of Clojure*). Someone says "I don't get it" and is
  shown how. Experience is "a treasure", and it was got from other people
  (opening remarks, Clojure/Conj 2025).
- **Stability is owed to users.** Clojure was to be "a stable tool for
  professionals, not a platform for experimentation"; breaking change is
  "strenuously avoided" (*A History of Clojure*). Rule 8 is that value
  inside a project.
- **Nobody is owed a maintainer's time.** A user of open source is "not
  thereby entitled to anything at all": not to contribute, not to features
  (Hickey, *Open Source is Not About You*).
- **An LLM is automation, not a tool** (Hickey, *'AI' is Not a Tool*). A tool
  is wielded: held, directed continuously, felt. "Tools are implements with
  which you do something, they do not do things for you", and using one
  builds skill. With an LLM "you make requests and it acts on its own". What
  is given up is the learning: "It read the papers, not you." In *Thanks
  AI!* he lists wider costs (work taken without consent, entry-level jobs
  and with them the path to experience, an internet filled with "slop") and
  expects agents to flood "the remainder of human communication channels"
  with messages nobody meant.
- **Judgement is not automated** (Stuart Halloway, Clojure/Conj 2026). LLMs
  "are automation. They are directed by people ... They have no agency and
  they take no responsibility." Skill comes from repeated work with
  friction, and balancing a program's competing qualities is judgement no
  instruction manual holds: "Programming remains a human activity." He asks
  for disclosure of AI use, calls unread generated text sent to others rude
  ("text used to be proof of effort"), and says to "automate for quality".
  He also says uses differ (a throwaway prototype checked by eye is not work
  that needs care), and that what the community values "still matters":
  stability, immutability, good libraries, each other.
- **Clojure takes no generated code.** "Clojure's code is written and
  reviewed by humans"; code generated by a language model is "not
  acceptable as code for Clojure" (clojure.org, Contributing). Leiningen
  refuses it too.
- **Those who do use agents say prose will not hold them.** Cameron Barre
  (Clojure/Conj 2026): an agent's choices are "completely unconstrained" by
  default; it drifts in days, weeks or months where a team drifts in years;
  told what to do in words, it can "do the exact opposite". He constrains by
  structure, and keeps people accountable for the work.

This guide steers agents. The people quoted did not ask for that, and some
oppose it. They are cited as the source of the ideas, not as endorsing the
use.

### In practice

- A person states the problem and makes the decision (rule 9). An agent may
  gather and set out; it does not choose.
- The owner reads everything that is merged and can explain it. A change too
  large to read is not done. Keep changes small.
- Say where an agent was used: in the commit, and in the project's README.
- Nothing generated goes to another person unasked: no issue, pull request,
  review, email or post. When the owner decides to write to a maintainer, it
  is in the owner's words: short, the facts, a reproduction, and after
  reading that project's rules for contributions.
- Never prepare a patch for Clojure, its contrib libraries, or any project
  that refuses generated code.
- A rule that matters is checked by code (`guide.rules`, the linter, the
  tests), not left to prose an agent may not follow.
- Automate for quality: checks, and repetition a person would get wrong. Not
  volume.
- Keep the friction that builds skill. Do by hand what you need to
  understand, and do not cite as read what only an agent read.

---

## Reading order

*Simple Made Easy*, *The Value of Values*, *Boundaries*, then *Are We There
Yet?* The rest as the work reaches them: *Spec-ulation* and *Maybe Not* before
you store a fact type or publish a name others depend on, *Components* before
wiring grows, *Turning the Database Inside-Out* and *Deconstructing the
Database* before a new read model, *Hammock Driven Development* and *Design in
Practice* before any large decision, *Simplicity Ain't Free* before untangling
code that already works.

## Where the talks do not fit

- **Datomic.** Two talks describe a database built around these ideas. An
  ordinary database behind one namespace takes the discipline without the
  product.
- **Scale.** Most of these talks concern many machines and many engineers. For a
  small system, add only what is needed; this document is a source of reasons,
  not a list of things to build.
- **Static typing.** Hickey argues against it for this kind of work. Plenty of
  good Clojure teams use tests, clj-kondo and a schema at the edge, and that is
  a consistent position. Types are a choice, not a requirement of the rest.
- **Secrets and working state.** The talks are about information worth
  keeping. A session, a login link or a cache entry is state you want to lose
  on schedule: a log that never forgets a login token is a liability. Keeping
  such things current-only, and dropping them when they expire, is consistent
  with the rest. The facts you keep are the ones you would want to look back
  on.
- **Security.** The talks are about programs that are hard to understand, not
  about people who mean harm. One check at the edge is enough against
  mistakes; an attacker needs only the one case it missed. So the Effect that
  does something dangerous checks for itself, in its own terms: not "is this
  a good path?", which the edge asked, but "is the file I am about to open
  inside the folder I serve?". The case behind this: a server's edge check
  refused `..` and passed `//`, which named a file from the disk's root, and
  nothing after it looked again. Test each check with the other taken out.
- **One owner, no other consumers.** *Spec-ulation* is about consumers you
  will never meet. In a repository with a single owner, the strict form of
  "never break a name" does not bind; a rename is an afternoon. State that in
  the project, so it is a decision and not an omission.
- **Immutability and the law.** The talks are firm that facts do not change.
  Erasure of personal data is a legal duty no talk covers. Cut the link to the
  person and keep the rest.

## Further reading

Two books carry the same ideas further, and are not summarised here:

- Zachary Tellman, *Elements of Clojure* (2019): names, idioms,
  indirection and composition. The best long treatment of rule 1 at the
  scale of a single function or namespace.
- Yehonathan Sharvit, *Data-Oriented Programming* (Manning, 2022): four
  principles (separate code from data, generic data structures, immutable
  data, schema apart from representation) that match rules 2 and 5, worked
  through outside Clojure as well.

Talks that carry the same ideas, also not summarised here:

- Rich Hickey, *Simplicity Matters* (RailsConf 2012): *Simple Made Easy* in
  half the time. *Design, Composition, and Performance* (2013): design as
  taking things apart, and why constraints help.
- Rafal Dittwald, *Solving Problems the Clojure Way* (Clojure/north 2019):
  rule 3 worked through, an imperative program refactored step by step into
  a pure core and a thin shell.
- Stuart Halloway, *Debugging with the Scientific Method* (Clojure/conj
  2015): state a hypothesis, run the experiment that could refute it, write
  it down. *Running with Scissors* (Strange Loop 2018): working at the REPL
  inside the running program.
- Ben Moseley and Peter Marks, "Out of the Tar Pit" (2006): the paper behind
  much of rule 1 and rule 3, state as the chief source of complexity.
- *Clojure: The Documentary* (2026), with its show notes at
  clojure.org/about/documentary: where the language and its community came
  from.

How code looks (layout, naming, idioms) is the community's *Clojure Style
Guide* (guide.clojure.style); this document is about how it is shaped.

## Sources

- Rich Hickey, *Simple Made Easy*, Strange Loop 2011.
- Rich Hickey, *The Value of Values*, GOTO 2012.
- Rich Hickey, *Are We There Yet?*, JVM Language Summit 2009.
- Rich Hickey, *Deconstructing the Database*, JaxConf 2012 and QCon San
  Francisco 2012.
- Rich Hickey, *The Language of the System*, Clojure/Conj 2012.
- Rich Hickey, *Spec-ulation*, Clojure/Conj 2016.
- Rich Hickey, *Hammock Driven Development*, Clojure/Conj 2010.
- Rich Hickey, *Effective Programs: 10 Years of Clojure*, Clojure/Conj 2017.
- Rich Hickey, *Maybe Not*, Clojure/Conj 2018.
- Rich Hickey, *Design in Practice*, Clojure/Conj 2023
  (slides: download.clojure.org/presentations/DesignInPractice.pdf).
- Rich Hickey, *In Context*, Clojure/Conj 2026.
- Aaron Brooks, *Simplicity Ain't Free*, Clojure/Conj 2026 (ClojureTV,
  youtu.be/o2pdLLSnHfU).
- Gary Bernhardt, *Boundaries*, SCNA 2012
  (destroyallsoftware.com/talks/boundaries).
- Martin Kleppmann, *Turning the Database Inside-Out with Apache Samza*, Strange
  Loop 2014 (martin.kleppmann.com, transcript of 2015-03-04).
- Stuart Sierra, *Components: Just Enough Structure*, Clojure/West 2014.
- Eric Normand, *Grokking Simplicity*, Manning 2021.
- Martin Fowler, *Refactoring*, Addison-Wesley 1999 (chapter 3, "Comments").
- Kevlin Henney, "Comment Only What the Code Cannot Say", in *97 Things
  Every Programmer Should Know*, O'Reilly 2010.
- Bozhidar Batsov and contributors, *The Clojure Style Guide*
  (guide.clojure.style), section "Comments".

For "The people who make things":

- *Clojure Etiquette*, clojure.org/community/etiquette.
- Rich Hickey, "A History of Clojure", HOPL IV, 2020
  (download.clojure.org/papers/clojure-hopl-iv-final.pdf).
- Rich Hickey, "Open Source is Not About You", 2018 (a gist).
- Rich Hickey, opening remarks, Clojure/Conj 2025 (ClojureTV).
- Rich Hickey, "Thanks AI!", December 2025 (a gist).
- Rich Hickey, "'AI' is Not a Tool", October 2026 (a gist, and on LinkedIn).
- Stuart Halloway, *How to Make Things, and Why*, closing keynote,
  Clojure/Conj 2026 (on ClojureTV as *Making a Living (in the Age of AI)*).
- Cameron Barre, *Building Simple Systems in the World of Natural Language
  Programming*, Clojure/Conj 2026.
- "No Generated Code", clojure.org/community/contributing.

Community transcripts of the Hickey talks and Sierra's:
github.com/matthiasn/talk-transcripts.
