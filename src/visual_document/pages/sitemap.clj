(ns visual-document.pages.sitemap
  (:require
   [clojure.string :as str]
   [visual-document.routes :as routes]))

(defn path->href [path]
  (routes/path->href path))

(defn sitemap-html [obj]
  {:title "sitemap"
   :body [:ul
          (for [path (sort (keys obj))
                :when (str/ends-with? path ".html")]
            [:li [:a {:href (routes/page-path->href path)}
                  (if (= path "/index.html")
                    "/"
                    (str/replace path #"/index\.html$" ""))]])]})
