(ns visual-document.pages.ns
  (:require
   [clojure.string :as str]
   [clojure.walk :as walk]
   [clj-yaml.core :as yaml]))

(defn- restore-destructuring-defaults
  "YAML mapping keys are parsed as keywords, but :or binds defaults to symbols."
  [data]
  (if (map? (:or data))
    (update data :or update-keys symbol)
    data))

(defn format-value [val]
  (if (coll? val)
    (let [data (walk/postwalk (fn [val]
                                (cond
                                  (string? val) (symbol val)
                                  (map? val) (restore-destructuring-defaults (into {} val))
                                  (sequential? val) (vec val)
                                  :else val))
                              val)]
      (pr-str (if (map? data) data (sequence data))))
    (str val)))

(defn- var-path [source-path]
  (let [path (str/replace source-path #"\.yml$" "")
        ;; A browser and filesystem both normalize a path segment of "." or "..".
        path (str/replace path #"/(\.{1,2})$"
                          (fn [[_ segment]]
                            (if (= "." segment) "/[dot]" "/[dot-dot]")))]
    (str "/ns" path "/index.html")))

(defn- parse-metadata [source-path yml]
  (let [data (try
               (yaml/parse-string yml)
               (catch Exception error
                 (throw (ex-info (str "Invalid YAML in " source-path)
                                 {:path source-path}
                                 error))))]
    (cond
      (nil? data) {}
      (map? data) data
      :else (throw (ex-info (str "Expected a YAML mapping in " source-path)
                            {:path source-path})))))

(defn document [[source-path yml]]
  (let [data (parse-metadata source-path yml)
        title (str/replace source-path #"\.yml$" "")
        segments (rest (str/split title #"/"))
        field (fn [key fallback]
                (let [value (get data key)]
                  (if (and (string? value) (not (str/blank? value))) value fallback)))]
    {:path (var-path source-path)
     :var-name (field :name (last segments))
     :var-namespace (field :ns (str/join "." (butlast segments)))
     :page {:title title
            :body [:ul
                   (for [[k v] data]
                     [:li (str k) " " (format-value v)])]}}))

(defn page [entry]
  (let [{:keys [path page]} (document entry)]
    [path page]))

(defn pages [obj]
  (->> obj
       (map page)
       (into {})))
