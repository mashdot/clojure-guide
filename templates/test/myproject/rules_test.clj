(ns myproject.rules-test
  "The rules about the code itself, checked with clojure-guide's
  guide.rules: every namespace marked Decision or Effect, Decisions pure,
  no key's value in a file, no assertion message swallowed by =."
  (:require [clojure.test :refer [deftest is]]
            [guide.rules :as rules]))

(deftest every-namespace-says-what-kind-it-is
  (is (empty? (rules/unmarked ["src"]))))

;; Off: only for a project that keeps the kinds in src/decision/ and
;; src/effect/. To turn it on, delete the #_.
#_(deftest each-kind-lives-in-its-folder
    (is (empty? (rules/misplaced "src"))))

(deftest decisions-are-pure
  (is (empty? (rules/impure-decisions ["src"]))))

;; Needs clj-kondo on the PATH. Add the project's own effect namespaces as
;; a second argument, such as {'myproject.db :all}.
(deftest decisions-call-no-effect
  (is (empty? (rules/effect-calls ["src"]))))

(deftest no-file-holds-a-key-value
  ;; folders and single files; add patterns for the project's own services as the second argument
  (is (empty? (rules/key-holders ["src" "test" "docs" "README.md" "AGENTS.md" "bb.edn" "deps.edn"]))))

(deftest no-assertion-message-is-swallowed
  (is (empty? (rules/swallowed-messages ["test"]))))
