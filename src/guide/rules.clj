(ns guide.rules
  "Effect: checks a project's own code against the guide's rules (see
  philosophy.md, rule 3, and agents.md, section 2). It reads the files it
  is given and returns what is wrong as a list of strings, one a problem,
  so a project's rules test is one assertion per check:

      (is (empty? (rules/unmarked [\"src\"])))

  Nothing here is about a particular project: which folders hold the
  code, which extra files must be pure and which key formats to look for
  are the caller's."
  (:require [babashka.fs :as fs]
            [clojure.set :as set]
            [clojure.string :as str]
            [edamame.core :as e]))

(def effects-on-the-world
  "What a Decision may not contain: reading or writing the disk, the
  network, the environment or a program; the clock; chance; evaluation;
  and state (atoms, volatiles, futures, promises, delays). A regular
  expression over the source text, so a local name that looks like one
  of these (a helper called `sh`) is caught too: rename it."
  #"\bslurp\b|\bspit\b|\bio/|Files/|fs/(glob|exists|create|copy|delete|move|list-dir|read|write|modified|directory\?|regular-file\?|size|walk|file-seq)|\bshell\b|\(sh\b|\bprocess/|System/|Clock/|/now\b|currentTimeMillis|\bprintln\b|http/|hk/|curl/|getenv|(?<![\w*-])(?:clojure\.core/)?eval(?![\w*-])|\b(?:load-string|load-file|intern|alter-var-root|create-ns)\b|\(java\.util\.Date\.\)|\(Date\.\)|\brand(?:-int|-nth)?(?![\w-])|random-uuid|randomUUID|SecureRandom|Thread/|\((?:atom|volatile!|future|promise|delay|force|deref)(?![\w*-])")

(def key-values
  "Values of secrets in common formats: Stripe secret, restricted and
  webhook keys, Resend, AWS access keys, GitHub tokens, Slack tokens and
  PEM private keys. A file names a key (STRIPE_KEY) and never holds one."
  #"\b(?:sk|rk)_(?:test|live)_[A-Za-z0-9]{8}|\bwhsec_[A-Za-z0-9]{8}|\bre_[A-Za-z0-9]{8}|\bAKIA[0-9A-Z]{16}\b|\bgh[pousr]_[A-Za-z0-9]{36}|\bgithub_pat_[A-Za-z0-9_]{22}|\bxox[abpr]-[A-Za-z0-9-]{10}|-----BEGIN [A-Z ]*PRIVATE KEY-----")

;; ---------------------------------------------------------------------------
;; Reading

(defn files
  "Every .clj, .cljc and .cljs file under `dirs` that exist, sorted."
  [dirs]
  (->> dirs
       (filter fs/exists?)
       (mapcat #(fs/glob % "**.{clj,cljc,cljs}"))
       (map str)
       sort))

(defn- forms
  "Every top-level form in `file`, read as data and never evaluated."
  [file]
  (e/parse-string-all (slurp file) {:all true :read-cond :allow :features #{:clj}
                                    :auto-resolve (fn [a] (if (= :current a) 'user a))}))

(defn- ns-form [file] (first (filter #(and (seq? %) (= 'ns (first %))) (forms file))))

(defn- kind
  "\"Decision\" or \"Effect\", from the first word of the ns docstring."
  [form]
  (let [doc (nth form 2 nil)]
    (when (string? doc) (first (str/split doc #":")))))

(defn- required [form]
  (->> form
       (filter #(and (seq? %) (= :require (first %))))
       (mapcat rest)
       (map #(if (sequential? %) (first %) %))
       set))

(defn- namespaces [dirs]
  (for [f (files dirs) :let [form (ns-form f)] :when form]
    {:file f :ns (second form) :kind (kind form) :requires (required form)}))

;; ---------------------------------------------------------------------------
;; The checks: each returns a list of problems, empty when all is well

(defn unmarked
  "Namespaces under `dirs` whose docstring does not start Decision: or Effect:."
  [dirs]
  (for [{:keys [file kind]} (namespaces dirs) :when (not (#{"Decision" "Effect"} kind))]
    (str file ": the ns docstring does not start with Decision: or Effect:")))

(defn misplaced
  "For a project that keeps the kinds in folders: namespaces not under
  <root>/decision/ or <root>/effect/ to match their kind."
  [root]
  (for [{:keys [file kind]} (namespaces [root])
        :let [folder (second (re-find (re-pattern (str "^" (java.util.regex.Pattern/quote root) "/(decision|effect)/")) file))]
        :when (and kind (not= (str/lower-case kind) folder))]
    (str file ": a " kind " is not under " root "/" (str/lower-case kind) "/")))

(defn impure-decisions
  "Decisions under `dirs` that require an Effect or touch the world."
  [dirs]
  (let [nss     (namespaces dirs)
        effects (set (keep #(when (= "Effect" (:kind %)) (:ns %)) nss))]
    (concat
     (for [{:keys [file ns kind requires]} nss
           :when (= "Decision" kind)
           :let [reached (set/intersection effects requires)]
           :when (seq reached)]
       (str file ": Decision " ns " requires Effect " (str/join ", " (sort reached))))
     (for [{:keys [file ns kind]} nss
           :when (= "Decision" kind)
           :let [hit (re-find effects-on-the-world (slurp file))]
           :when hit]
       (str file ": Decision " ns " touches the world (" (if (string? hit) hit (first hit)) ")")))))

(defn impure-files
  "Files under `dirs`, namespaces or not, that touch the world: for code
  that is pure by contract without an ns, such as a site's layouts."
  [dirs]
  (for [f (files dirs) :let [hit (re-find effects-on-the-world (slurp f))] :when hit]
    (str f ": touches the world (" (if (string? hit) hit (first hit)) ")")))

(defn key-holders
  "Files under `dirs` that hold what looks like a secret's value. `extra`
  is a list of patterns for the project's own services."
  ([dirs] (key-holders dirs []))
  ([dirs extra]
   (for [f (files dirs)
         :let [text (slurp f)]
         :when (some #(re-find % text) (cons key-values extra))]
     (str f ": holds what looks like a key; name it, never hold its value"))))

(defn swallowed-messages
  "`(is (= a b \"message\"))`: the message closed inside `=` (or `not=`),
  which makes the assertion compare three things and always fail or pass
  for the wrong reason. Put the message after the comparison."
  [dirs]
  (for [f (files dirs)
        x (mapcat #(tree-seq coll? seq %) (forms f))
        :when (and (seq? x) (= 'is (first x)) (seq? (second x)))
        :let [[op & args] (second x)]
        :when (and (#{'= 'not=} op) (> (count args) 2) (string? (last args)))]
    (str f ": " (pr-str x) " has its message inside " op)))
