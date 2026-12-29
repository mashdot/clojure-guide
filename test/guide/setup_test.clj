(ns guide.setup-test
  "`bb setup` starts a project with nothing left to fill in, and never
  changes a file that is already there."
  (:require [babashka.fs :as fs]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [guide.setup :as setup]))

(def options {:project-name "my-app.web" :sha "abc123" :guide-path "../../guide"})

(defn- folder [] (str (fs/create-temp-dir {:prefix "guide-setup-"})))

(defn- contents [dir]
  (into {} (for [f (fs/glob dir "**" {:hidden true}) :when (fs/regular-file? f)]
             [(str (fs/relativize dir f)) (slurp (str f))])))

(deftest names
  (doseq [good ["app" "my-app" "my-app.web" "app2"]] (is (setup/valid-name? good) good))
  (doseq [bad ["My App" "my_app" "2app" "" "app." "-app" "app-" "../x"]] (is (not (setup/valid-name? bad)) bad))
  (is (= "my_app/web" (setup/ns-path "my-app.web"))))

(deftest a-new-project-has-nothing-left-to-fill-in
  (doseq [jvm [false true]
          :let [dir (folder)
                {:keys [added kept]} (setup/setup! dir (assoc options :jvm jvm))
                files (contents dir)]]
    (testing (if jvm "JVM" "Babashka")
      (is (= (set added) (set (keys files))))
      (is (empty? kept))
      (is (contains? files "src/my_app/web/core.clj"))
      (is (str/includes? (files "test/my_app/web/rules_test.clj") "(ns my-app.web.rules-test"))
      (is (= jvm (contains? files "deps.edn")))
      (is (= (not jvm) (contains? files "bb.edn")))
      (is (str/includes? (files (if jvm "deps.edn" "bb.edn")) "{:git/sha \"abc123\"}"))
      (is (str/includes? (files "CLAUDE.md") "@../../guide/agents.md"))
      (is (= jvm (str/includes? (files "AGENTS.md") "clojure -M:test")))
      (doseq [[path text] files, left ["myproject" "<commit>" "../clojure-guide"]]
        (is (not (str/includes? text left)) (str path " still says " left))))))

(deftest what-is-there-is-kept
  (let [dir (folder)]
    (fs/create-dirs (fs/path dir "src"))
    (spit (str (fs/path dir "AGENTS.md")) "mine")
    (let [{:keys [added kept]} (setup/setup! dir options)]
      (is (= [["AGENTS.md" "AGENTS.md"]] kept))
      (is (= "mine" (slurp (str (fs/path dir "AGENTS.md")))))
      (is (not-any? #(str/starts-with? % "src/") added) "a project with code gets no first namespace"))
    (testing "a second run changes nothing"
      (let [before (contents dir)]
        (is (empty? (:added (setup/setup! dir options))))
        (is (= before (contents dir)))))))
