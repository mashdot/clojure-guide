(ns myproject.rules-test
  "The rules about the code itself, checked with clojure-guide's
  guide.rules: every namespace marked Decision or Effect, Decisions pure,
  no key's value in a file, no assertion message swallowed by =."
  (:require [clojure.test :refer [deftest is]]
            [guide.rules :as rules]))

(deftest every-namespace-says-what-kind-it-is
  (is (empty? (rules/unmarked ["src"]))))

;; Only if the project keeps the kinds in src/decision/ and src/effect/.
(deftest each-kind-lives-in-its-folder
  (is (empty? (rules/misplaced "src"))))

(deftest decisions-are-pure
  (is (empty? (rules/impure-decisions ["src"]))))

(deftest no-file-holds-a-key-value
  ;; add patterns for the project's own services as the second argument
  (is (empty? (rules/key-holders ["src" "test"]))))

(deftest no-assertion-message-is-swallowed
  (is (empty? (rules/swallowed-messages ["test"]))))
