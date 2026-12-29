(ns guide.rules-test
  "Each check finds what it should in a small project written to a
  temporary folder, and nothing in a clean one; the patterns see what
  they must and pass what they must not."
  (:require [babashka.fs :as fs]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [guide.rules :as rules]))

(defn- project
  "A temporary folder holding `files` (path → text); its path."
  [files]
  (let [dir (str (fs/create-temp-dir {:prefix "guide-"}))]
    (doseq [[path text] files]
      (fs/create-dirs (fs/parent (fs/path dir path)))
      (spit (str (fs/path dir path)) text))
    dir))

(defn- in [dir & parts] (str (apply fs/path dir parts)))

(def clean
  {"src/decision/a/price.clj" "(ns a.price \"Decision: what a thing costs.\")\n(defn total [xs] (reduce + xs))\n"
   "src/effect/a/store.clj"   "(ns a.store \"Effect: the file.\" (:require [a.price :as p]))\n(defn save! [f xs] (spit f (p/total xs)))\n"
   "test/a/price_test.clj"    "(ns a.price-test (:require [clojure.test :refer [deftest is]] [a.price :as p]))\n(deftest t (is (= 3 (p/total [1 2]))\n  \"adds\"))\n"})

(deftest a-clean-project-has-no-problems
  (let [dir (project clean)]
    (is (empty? (rules/unmarked [(in dir "src")])))
    (is (empty? (rules/misplaced (in dir "src"))))
    (is (empty? (rules/impure-decisions [(in dir "src")])))
    (is (empty? (rules/key-holders [(in dir "src") (in dir "test")])))
    (is (empty? (rules/swallowed-messages [(in dir "test")])))))

(deftest each-check-finds-its-problem
  (let [dir (project
             {"src/b/plain.clj"            "(ns b.plain \"Just words.\")\n"
              "src/decision/b/clocky.clj"  "(ns b.clocky \"Decision: today.\")\n(defn d [] (java.time.LocalDate/now))\n"
              "src/decision/b/reach.clj"   "(ns b.reach \"Decision: leans on an effect.\" (:require [b.io :as io2]))\n"
              "src/effect/b/io.clj"        "(ns b.io \"Effect: the disk.\")\n"
              "src/effect/b/wrong.clj"     "(ns b.wrong \"Decision: in the wrong folder.\")\n"
              "layouts/page.clj"           "(fn [page] (slurp \"x\"))\n"
              "src/effect/b/secret.clj"    (str "(ns b.secret \"Effect: oops.\")\n(def k \"sk_" "live_abcdefgh12345678\")\n")
              "test/b/t_test.clj"          "(ns b.t-test (:require [clojure.test :refer [is]]))\n(is (= 1 1 \"one\"))\n(is (= ::x ::x))\n"})]
    (testing "unmarked"
      (is (= [(in dir "src/b/plain.clj")] (map #(first (str/split % #":")) (rules/unmarked [(in dir "src")])))))
    (testing "misplaced"
      (is (some #(str/includes? % "wrong.clj") (rules/misplaced (in dir "src")))))
    (testing "impure decisions: the clock, and a required effect"
      (let [found (rules/impure-decisions [(in dir "src")])]
        (is (some #(str/includes? % "clocky.clj") found))
        (is (some #(str/includes? % "requires Effect b.io") found))))
    (testing "impure files without an ns"
      (is (= 1 (count (rules/impure-files [(in dir "layouts")])))))
    (testing "keys, and a project's own format"
      (is (= 1 (count (rules/key-holders [(in dir "src")]))))
      (is (empty? (rules/key-holders [(in dir "test")] [#"\bcal_[a-z0-9]{16}"]))))
    (testing "a message swallowed by ="
      (is (= 1 (count (rules/swallowed-messages [(in dir "test")])))))))

(deftest a-key-is-found-in-any-text-file-in-a-folder-or-named
  (let [key (str "sk_" "live_abcdefgh12345678")
        dir (project {"conf/server.edn"  (str "{:stripe \"" key "\"}")
                      "conf/fly.toml"    (str "KEY = \"" key "\"")
                      "conf/notes.md"    (str "The key is " key ".")
                      "conf/Dockerfile"  (str "ENV KEY=" key)
                      "conf/fine.edn"    "{:key \"STRIPE_KEY\"}"
                      "conf/picture.png" (str "\u0000 " key)
                      "alone.edn"        (str "{:k \"" key "\"}")})
        names (fn [found] (set (map #(str (fs/file-name (first (str/split % #": ")))) found)))]
    (is (= #{"server.edn" "fly.toml" "notes.md" "Dockerfile"} (names (rules/key-holders [(in dir "conf")])))
        "not only Clojure; a binary file is passed over")
    (is (= #{"alone.edn"} (names (rules/key-holders [(in dir "alone.edn")]))) "a file named by itself")
    (is (empty? (rules/key-holders [(in dir "nowhere")])) "what is not there is passed over")
    (is (not-any? #(str/includes? % key) (rules/key-holders [(in dir "conf")])) "the report does not repeat the key")))

(deftest tagged-literals-are-read
  (let [dir (project
             {"src/d/page.cljs"      "(ns d.page \"Effect: the browser.\")\n(defn f [] (g #js {:a #js [1]} #inst \"2020-01-01\" #my/tag x))\n"
              "test/d/page_test.cljs" "(ns d.page-test (:require [cljs.test :refer [is]]))\n(is (= #js {} (f) \"a message\"))\n"})]
    (is (empty? (rules/unmarked [(in dir "src")])))
    (is (= 1 (count (rules/swallowed-messages [(in dir "test")]))))))

(deftest the-effect-pattern-sees-the-world
  (doseq [bad ["(slurp f)" "(spit f x)" "(fs/exists? p)" "(shell \"ls\")" "(sh \"ls\")" "(System/getenv \"A\")"
               "(http/get u)" "(java.time.Instant/now)" "(println x)" "(eval x)" "(map eval xs)" "#'eval"
               "(load-string s)" "(alter-var-root #'f inc)" "(java.util.Date.)" "(rand-int 5)" "(rand)" "(random-uuid)"
               "(Thread/sleep 1)" "(java.net.InetAddress/getByName s)" "(InetAddress/getAllByName s)" "(InetAddress/getLocalHost)" "(atom {})" "(volatile! nil)" "(future (f))" "(promise)" "(delay (f))" "(deref x)"]]
    (is (re-find rules/effects-on-the-world bad) bad))
  (doseq [fine ["(java.util.Date. 0)" "randomness" "(defn random [pick])" "atomic" "delayed" "the future"
                "(:future m)" "*read-eval*" "(eval-form x)" "evaluation" "(side-h :a)" "(shape x)" "(java.net.InetAddress/ofLiteral s)"]]
    (is (not (re-find rules/effects-on-the-world fine)) fine)))

(deftest the-key-pattern-sees-common-secrets
  (doseq [bad [(str "sk_" "test_abcdefgh") (str "rk_" "live_abcdefgh") (str "whsec_" "abcdefgh") (str "AKIA" "ABCDEFGHIJKLMNOP")
               (str "ghp_" (apply str (repeat 36 "a"))) (str "-----BEGIN RSA " "PRIVATE KEY-----")]]
    (is (re-find rules/key-values bad) bad))
  (doseq [fine ["STRIPE_KEY" "sk_test_" "whsec_" "risk_live" "ask_test_it"]]
    (is (not (re-find rules/key-values fine)) fine)))

(deftest effect-calls-follow-what-clj-kondo-resolves
  (let [dir   (project
               {"src/c/pure.clj"   (str "(ns c.pure \"Decision: dates and strings.\"\n"
                                        "  (:require [babashka.fs :as fs] [clojure.string :as str]))\n"
                                        "(defn f [sh x] (sh x) (str/join [x]) (fs/file-name x)\n"
                                        "  (java.net.InetAddress/ofLiteral \"192.0.2.7\") (java.time.LocalDate/parse \"2020-01-01\"))\n")
                "src/c/sneaky.clj" (str "(ns c.sneaky \"Decision: effects in disguise.\"\n"
                                        "  (:require [clojure.java.io :as jio] [babashka.fs :as fs]))\n"
                                        "(defn g [x] (let [r rand] (r) @x (jio/file \"a\") (fs/exists? x) ((requiring-resolve 'c.io/h))\n"
                                        "  (java.time.LocalDate/now) (System/getenv \"A\") (java.util.UUID/randomUUID) (java.net.InetAddress/getByName x)))\n")
                "src/c/io.clj"     "(ns c.io \"Effect: allowed anything.\")\n(defn h [] (slurp \"x\") (println 1))\n"
                "src/c/mine.clj"   "(ns c.mine \"Decision: calls a project's own effect.\" (:require [c.io :as io]))\n(defn k [] (io/h))\n"})
        found (rules/effect-calls [(in dir "src")])
        named (fn [s] (some #(str/includes? % s) found))]
    (testing "a Decision with pure calls, a local called sh, and LocalDate/parse is clean"
      (is (not-any? #(str/includes? % "c.pure") found)))
    (testing "aliases, values, deref, the clock, the environment and chance are found"
      (doseq [s ["clojure.core/rand" "clojure.core/deref" "clojure.core/requiring-resolve" "clojure.java.io/file" "babashka.fs/exists?"
                 "java.time.LocalDate/now" "java.lang.System/getenv" "java.util.UUID/randomUUID" "java.net.InetAddress/getByName"]]
        (is (named s) s)))
    (testing "an Effect is not checked"
      (is (not (named "c.io"))))
    (testing "a project adds its own effect vars"
      (is (not (named "c.io/h")))
      (is (some #(str/includes? % "c.io/h") (rules/effect-calls [(in dir "src")] {'c.io :all}))))))

(deftest the-browser-pattern-sees-the-page
  (doseq [bad ["(js/fetch \"/x\")" "(.getElementById js/document \"a\")" "js/document.body" "(.setItem js/localStorage \"a\" 1)"
               "(js/setTimeout f 10)" "(js/console.log x)" "(js/Date.)" "(new js/Date)" "(js/Date)" "(js/Date.now)" "(.now js/Date)"
               "(js/Math.random)" "(.random js/Math)" "[js/window.innerWidth]" "(js/URL.createObjectURL b)" "(js/Promise. f)"
               "(js/Map.)" "(js/parseIntoPage x)"]]
    (is (re-find rules/effects-in-the-browser bad) bad))
  (doseq [fine ["(js/parseInt s 10)" "(js/isFinite n)" "(js/Math.abs n)" "js/Math.PI" "(js/Date. 0)" "(js/Date.UTC 2020 1)"
                "(instance? js/Date x)" "(js/JSON.stringify x)" "(js/Error. \"no\")" "(js/encodeURIComponent s)" "js/undefined"
                "(js/URL. s)" "{:src \"/js/app.js\"}" "{:src \"js/app.js\"}" "#js {:a 1}" "(cljs/thing)"]]
    (is (not (re-find rules/effects-in-the-browser fine)) fine)))

(deftest browser-effects-are-found-in-clojurescript
  (let [dir   (project
               {"src/e/pure.cljs"   "(ns e.pure \"Decision: numbers.\")\n(defn f [s] (js/parseInt s 10))\n"
                "src/e/page.cljs"   "(ns e.page \"Decision: not really.\")\n(defn f [] (.-title js/document))\n"
                "src/e/both.cljc"   "(ns e.both \"Decision: not really.\")\n(defn f [] #?(:clj 1 :cljs (js/fetch \"/x\")))\n"
                "src/e/macros.clj"  "(ns e.macros \"Decision: writes code for the browser.\")\n(defn f [] '(js/fetch 1))\n"
                "src/e/core.cljs"   "(ns e.core \"Effect: the page.\")\n(defn f [] (js/fetch \"/x\"))\n"
                "src/e/sneaky.cljs" "(ns e.sneaky \"Decision: state in disguise.\")\n(defn f [x] (let [r rand] (r) @x))\n"})
        src   [(in dir "src")]
        names (fn [found] (set (map #(str (fs/file-name (first (str/split % #":")))) found)))]
    (is (= #{"page.cljs" "both.cljc" "sneaky.cljs"} (names (rules/impure-decisions src)))
        "a .clj file cannot touch the page, and an Effect may")
    (is (some #(str/includes? % "js/document") (rules/impure-decisions src)) "the report names what it found")
    (is (= #{"page.cljs" "both.cljc" "sneaky.cljs" "core.cljs"} (names (rules/impure-files src)))
        "impure-files looks at every file, whatever its kind")
    (let [found (rules/effect-calls src)]
      (doseq [s ["core/rand" "core/deref"]]
        (is (some #(and (str/includes? % "sneaky.cljs") (str/includes? % s)) found) s)))))
