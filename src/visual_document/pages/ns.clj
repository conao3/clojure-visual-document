(ns visual-document.pages.ns 
  (:require
   [clojure.string :as str]
   [clojure.walk :as walk]
   [clj-yaml.core :as yaml]))

(defn format-value [val]
  (if (coll? val)
    (let [data (walk/postwalk (fn [val]
                                (cond
                                  (string? val) (symbol val)
                                  (map? val) (into {} val)
                                  (sequential? val) (vec val)
                                  :else val))
                              val)]
      (pr-str (if (map? data) data (sequence data))))
    (str val)))

(defn page [[key_ val_]]
  (let [key (-> key_
                (str/replace #"\.yml$" "/index.html")
                (->> (str "/ns")))
        val {:title (str/replace key_ #"\.yml$" "")
             :body [:ul
                    (->> val_
                         yaml/parse-string
                         (map (fn [[k v]]
                                [:li (str k) " " (format-value v)])))]}]
    [key val]))

(defn pages [obj]
  (->> obj
       (map page)
       (into {})))
