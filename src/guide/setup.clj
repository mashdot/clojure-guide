(ns guide.setup
  "Effect: starts a project from templates/, for `bb setup` (README,
  \"Adopting it\"). It only adds files. One that is already there is left as
  it is and reported, so running it on an existing project, or twice, is
  safe. Babashka only: it uses babashka.cli, which is not in deps.edn."
  (:require [babashka.cli :as cli]
            [babashka.fs :as fs]
            [babashka.process :as process]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def usage
  "Usage: bb setup <project folder> [--jvm] [--name <namespace>]

  --jvm    tests run on the JVM (deps.edn), not Babashka (bb.edn)
  --name   the project's top namespace, if it is not the folder's name")

;; ---------------------------------------------------------------------------
;; Deciding: values in, values out

(defn valid-name? [s]
  (boolean (re-matches #"[a-z][a-z0-9]*(?:-[a-z0-9]+)*(?:\.[a-z][a-z0-9]*(?:-[a-z0-9]+)*)*" s)))

(defn ns-path
  "The folder a namespace's files live in: my-app.web → my_app/web."
  [project-name]
  (-> project-name (str/replace "-" "_") (str/replace "." "/")))

(defn wanted
  "The files to start with, as {template target}. `has-src?`: the project
  has code already, so it gets no first namespace."
  [{:keys [project-name jvm has-src?]}]
  (let [folder (ns-path project-name)
        build  (if jvm "deps.edn" "bb.edn")]
    (cond-> {"AGENTS.md"                    "AGENTS.md"
             "CLAUDE.md"                    "CLAUDE.md"
             "opencode.json"                "opencode.json"
             ".gitignore"                   ".gitignore"
             ".clj-kondo/config.edn"        ".clj-kondo/config.edn"
             "philosophy-note.md"           "docs/philosophy.md"
             "test/myproject/rules_test.clj" (str "test/" folder "/rules_test.clj")
             build                          build}
      (not has-src?) (assoc "src/myproject/core.clj" (str "src/" folder "/core.clj")))))

(defn fill-in
  "A template's text with the project's own name, commit, path to the guide
  and test command in it."
  [text {:keys [project-name jvm guide-path sha]}]
  (cond-> (-> text
              (str/replace "myproject" project-name)
              (str/replace "<commit>" sha)
              (str/replace "../clojure-guide" guide-path))
    jvm (str/replace "`bb test` decides whether"
                     "`clojure -M:test`, then `clj-kondo --lint src test`, decide whether")))

;; ---------------------------------------------------------------------------
;; Acting

(def guide-root
  (delay (str (fs/canonicalize (nth (iterate fs/parent (fs/path (io/resource "guide/setup.clj"))) 3)))))

(defn setup!
  "Writes the starting files into `dir`, except those already there. Returns
  {:added [path ...] :kept [[path template] ...]}."
  [dir options]
  (let [options (assoc options :has-src? (fs/exists? (fs/path dir "src")))
        files   (for [[template target] (sort-by val (wanted options))]
                  {:template template :target target :there? (fs/exists? (fs/path dir target))})]
    (doseq [{:keys [template target there?]} files :when (not there?)
            :let [to (fs/path dir target)]]
      (fs/create-dirs (fs/parent to))
      (spit (str to) (fill-in (slurp (str (fs/path @guide-root "templates" template))) options)))
    {:added (mapv :target (remove :there? files))
     :kept  (mapv (juxt :target :template) (filter :there? files))}))

(defn- stop [message]
  (binding [*out* *err*] (println message))
  (System/exit 1))

(defn- pushed-commit
  "The guide's newest commit known to be on GitHub: one that is only here
  could not be fetched by the project."
  []
  (let [{:keys [exit out]} (process/shell {:out :string :err :string :continue true :dir @guide-root}
                                          "git" "rev-parse" "origin/main")]
    (if (zero? exit)
      (str/trim out)
      (stop "Cannot find the guide's commit: run this from a git clone of clojure-guide."))))

(defn -main [& args]
  (let [{:keys [args opts]} (try (cli/parse-args args {:spec {:jvm {:coerce :boolean} :name {:coerce :string}}
                                                       :restrict true})
                                 (catch clojure.lang.ExceptionInfo e (stop (str (ex-message e) "\n\n" usage))))
        _            (when (not= 1 (count args)) (stop usage))
        dir          (str (fs/normalize (fs/absolutize (first args))))
        project-name (or (:name opts) (fs/file-name dir))
        _            (when (= dir @guide-root) (stop "That is the guide's own folder. Name the project's."))
        _            (when-not (valid-name? project-name)
                       (stop (str "\"" project-name "\" cannot be a namespace. Give one, such as: --name my-app")))
        jvm          (:jvm opts)
        {:keys [added kept]} (setup! dir {:project-name project-name :jvm jvm :sha (pushed-commit)
                                          :guide-path (str (fs/relativize dir @guide-root))})]
    (println (str "Added to " dir ":"))
    (run! #(println " " %) (or (seq added) ["nothing"]))
    (when (seq kept)
      (println "\nAlready there, so not touched. Copy in by hand what you want from each template:")
      (doseq [[target template] kept]
        (println (str "  " target "  <-  " (fs/path @guide-root "templates" template)))))
    (when-not (fs/which "clj-kondo")
      (println "\nclj-kondo is not on the PATH, and the tests need it: github.com/clj-kondo/clj-kondo"))
    (println (str "\nNext:\n"
                  "  1. " (if (seq kept) "Once those are settled, in that folder run: " "In that folder, run: ") (if jvm "clojure -M:test && clj-kondo --lint src test" "bb test") "\n"
                  "  2. Fill in docs/philosophy.md, and add the project's own facts to AGENTS.md."))))
