(ns visual-document.pages.sitemap 
  (:require
   [clojure.string :as str])
  (:import
   [java.net URI]))

(defn path->href [path]
  (.toASCIIString (URI. nil nil path nil)))

(defn sitemap-html [obj]
  {:title "sitemap"
   :body [:ul
          (->> obj
               (sort-by key)
               (filter (fn [[key _val]]
                         (str/ends-with? key ".html")))
               (map (fn [[key_ _val]]
                      (let [key (if (= key_ "/index.html")
                                  "/"
                                  (str/replace key_ #"/index\.html$" ""))]
                        [:li [:a {:href (path->href key)} key]]))))]})
