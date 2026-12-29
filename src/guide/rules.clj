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
            [babashka.process :as process]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.set :as set]
            [clojure.string :as str]
            [edamame.core :as e]))

(def effects-on-the-world
  "What a Decision may not contain: reading or writing the disk, the
  network, the environment or a program; the clock; chance; evaluation;
  and state (atoms, volatiles, futures, promises, delays). A regular
  expression over the source text, so a local name that looks like one
  of these (a helper called `sh`) is caught too: rename it."
  #"\bslurp\b|\bspit\b|\bio/|Files/|fs/(glob|exists|create|copy|delete|move|list-dir|read|write|modified|directory\?|regular-file\?|size|walk|file-seq)|\bshell\b|\(sh\b|\bprocess/|System/|Clock/|/now\b|currentTimeMillis|\bprintln\b|http/|hk/|curl/|getenv|(?<![\w*-])(?:clojure\.core/)?eval(?![\w*-])|\b(?:load-string|load-file|intern|alter-var-root|create-ns)\b|\(java\.util\.Date\.\)|\(Date\.\)|\brand(?:-int|-nth)?(?![\w-])|random-uuid|randomUUID|SecureRandom|Thread/|InetAddress/get(?:ByName|AllByName|LocalHost)\b|\((?:atom|volatile!|future|promise|delay|force|deref)(?![\w*-])")

(def effects-in-the-browser
  "What a ClojureScript Decision may not contain: any `js/` name except
  the few listed here that only compute. The list is of what is pure, so a
  browser feature nobody thought of is caught. `js/Date` may be built from
  a value or parsed; with no argument it reads the clock."
  #"(?<![^\s(\[{,'`@~])js/(?!(?:parseInt|parseFloat|isNaN|isFinite|NaN|Infinity|undefined|encodeURI|decodeURI|encodeURIComponent|decodeURIComponent)(?![\w.$-])|(?:Number|String|Boolean|BigInt|Symbol|Object|Array|JSON|RegExp|Error|TypeError|RangeError|Math(?!\.random)|URL(?!\.(?:create|revoke)ObjectURL)|URLSearchParams)(?![\w$-])|Date(?:\.UTC|\.parse|\.(?=\s))?(?![\w.$-]))[\w.$-]+|\((?:new\s+)?js/Date\)|\(\.now\s+js/Date\b|\(\.random\s+js/Math\b")

(def key-values
  "Values of secrets in common formats: Stripe secret, restricted and
  webhook keys, Resend, AWS access keys, GitHub tokens, Slack tokens and
  PEM private keys. A file names a key (STRIPE_KEY) and never holds one."
  #"\b(?:sk|rk)_(?:test|live)_[A-Za-z0-9]{8}|\bwhsec_[A-Za-z0-9]{8}|\bre_[A-Za-z0-9]{8}|\bAKIA[0-9A-Z]{16}\b|\bgh[pousr]_[A-Za-z0-9]{36}|\bgithub_pat_[A-Za-z0-9_]{22}|\bxox[abpr]-[A-Za-z0-9-]{10}|-----BEGIN [A-Z ]*PRIVATE KEY-----")

(def effect-vars
  "The vars a Decision may not use, by namespace, for `effect-calls`:
  either a set of names, or :all for a namespace that is nothing but
  effects, or {:all-but #{...}} for one whose few pure functions are
  listed. Using a var counts whether it is called or passed as a value."
  {'clojure.core          '#{slurp spit print println pr prn printf newline flush read-line time
                             eval load load-file load-string require requiring-resolve intern alter-var-root create-ns
                             rand rand-int rand-nth random-uuid random-sample shuffle
                             atom volatile! swap! reset! swap-vals! reset-vals! vswap! vreset!
                             add-watch remove-watch future future-call promise deliver delay force deref
                             agent send send-off ref dosync alter commute ref-set}
   'clojure.pprint        '#{pprint print-table}
   'clojure.java.io       :all
   'clojure.java.shell    :all
   'clojure.core.async    :all
   'babashka.process      :all
   'babashka.http-client  :all
   'org.httpkit.client    :all
   'clj-http.client       :all
   'next.jdbc             :all
   'clojure.tools.logging :all
   'taoensso.timbre       :all
   'babashka.fs           {:all-but '#{path file file-name extension split-ext strip-ext parent
                                       components normalize relativize unixify starts-with? ends-with?}}})

(def effect-classes
  "Java classes a Decision may not touch at all, for `effect-calls`."
  #{"java.lang.System" "java.lang.Thread" "java.lang.Runtime" "java.lang.ProcessBuilder"
    "java.time.Clock" "java.util.Random" "java.security.SecureRandom"
    "java.nio.file.Files" "java.util.concurrent.Executors"})

(def effect-methods
  "Static methods a Decision may not call, as [class method]; a nil class
  is any class (every `now`, from java.time and elsewhere, reads the clock)."
  #{[nil "now"] ["java.util.UUID" "randomUUID"] ["java.lang.Math" "random"]
    ;; each may ask the network for a name; ofLiteral reads an address and never does
    ["java.net.InetAddress" "getByName"] ["java.net.InetAddress" "getAllByName"] ["java.net.InetAddress" "getLocalHost"]})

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

(defn- text-files
  "Every text file in `paths`, each a folder or a file by itself: what is
  not there, a hidden file or folder, and a file with a zero byte near
  its start (a picture, a font) are passed over."
  [paths]
  (let [text? (fn [f] (with-open [in (io/input-stream (str f))]
                        (not-any? zero? (.readNBytes in 8000))))]
    (->> paths
         (filter fs/exists?)
         (mapcat #(if (fs/directory? %) (fs/glob % "**") [%]))
         (filter #(and (fs/regular-file? %) (text? %)))
         (map str)
         sort)))

(defn- forms
  "Every top-level form in `file`, read as data and never evaluated. A
  tagged literal (`#js {...}`) reads as the form after its tag."
  [file]
  (e/parse-string-all (slurp file) {:all true :read-cond :allow :features #{:clj}
                                    :readers (constantly identity)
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

(defn- touches-the-world
  "The first effect the text of `file` shows, or nil. Only .cljs and .cljc
  are read for the browser's: `js/` means nothing in .clj."
  [file]
  (let [text (slurp file)
        hit  (or (re-find effects-on-the-world text)
                 (when-not (str/ends-with? file ".clj") (re-find effects-in-the-browser text)))]
    (if (string? hit) hit (first hit))))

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
           :let [hit (touches-the-world file)]
           :when hit]
       (str file ": Decision " ns " touches the world (" hit ")")))))

(defn impure-files
  "Files under `dirs`, namespaces or not, that touch the world: for code
  that is pure by contract without an ns, such as a site's layouts."
  [dirs]
  (for [f (files dirs) :let [hit (touches-the-world f)] :when hit]
    (str f ": touches the world (" hit ")")))

(defn- effect-var?
  "ClojureScript's own namespaces are judged as Clojure's: clj-kondo calls
  them cljs.core, cljs.pprint and so on."
  [vars {:keys [to name]}]
  (let [rule (or (get vars to)
                 (get vars (symbol (str/replace-first (str to) #"^cljs\." "clojure."))))]
    (cond (= :all rule)  true
          (set? rule)    (contains? rule name)
          (map? rule)    (not (contains? (:all-but rule) name))
          :else          false)))

(defn- effect-java? [{:keys [class method-name]}]
  (or (contains? effect-classes class)
      (contains? effect-methods [nil method-name])
      (contains? effect-methods [class method-name])))

(defn- kondo-analysis
  "clj-kondo's analysis of `dirs`: every var used and every Java class
  touched, resolved through aliases and refers. Needs clj-kondo on the
  PATH."
  [dirs]
  (let [config "{:output {:format :edn} :analysis {:java-class-usages true}}"
        {:keys [out err]} (try (process/shell {:out :string :err :string :continue true}
                                              "clj-kondo" "--parallel" "--lint" (str/join ":" dirs) "--config" config)
                               (catch java.io.IOException _
                                 (throw (ex-info "effect-calls needs clj-kondo on the PATH (github.com/clj-kondo/clj-kondo)" {}))))]
    (or (:analysis (edn/read-string out))
        (throw (ex-info (str "clj-kondo gave no analysis: " err) {})))))

(defn effect-calls
  "Decisions under `dirs` that use an effect, as clj-kondo resolves it:
  an effect var (`effect-vars`, plus the project's own in `extra`, in the
  same shape), an effect class or a clock or chance method. Unlike
  `impure-decisions` it follows aliases (`(:require [clojure.java.io :as
  jio])`), sees `rand` passed as a value and `@x` as deref, tells
  `LocalDate/now` from `LocalDate/parse`, and ignores a local that happens
  to be called `sh`. It cannot tell `(java.util.Date.)` from
  `(java.util.Date. 0)`, and does not look at `js/` names:
  `impure-decisions` still catches both."
  ([dirs] (effect-calls dirs {}))
  ([dirs extra]
   (let [canon     #(str (fs/normalize (fs/absolutize %)))
         decisions (into {} (for [{:keys [file ns kind]} (namespaces dirs) :when (= "Decision" kind)]
                              [(canon file) ns]))
         vars      (merge effect-vars extra)
         {:keys [var-usages java-class-usages]} (when (seq decisions) (kondo-analysis (filter fs/exists? dirs)))
         where     #(str (:filename %) ":" (:row %))]
     (concat
      (for [u var-usages
            :let [ns (decisions (canon (:filename u)))]
            :when (and ns (effect-var? vars u))]
        (str (where u) ": Decision " ns " uses " (:to u) "/" (:name u)))
      (for [u java-class-usages
            :let [ns (decisions (canon (:filename u)))]
            :when (and ns (effect-java? u))]
        (str (where u) ": Decision " ns " uses " (:class u) (some->> (:method-name u) (str "/"))))))))

(defn key-holders
  "Text files of any kind in `paths`, folders or single files, that hold
  what looks like a secret's value: name the config, the docs and the
  deploy files too, where a key is likeliest to be pasted. `extra` is a
  list of patterns for the project's own services."
  ([paths] (key-holders paths []))
  ([paths extra]
   (for [f (text-files paths)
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
