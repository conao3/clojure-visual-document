(ns visual-document.pages.index
  (:require
   [visual-document.routes :as routes]))

(defn page
  ([] (page []))
  ([documents]
   {:title "index"
    :body [:main {:data-catalog true}
           [:h1 "Browse Clojure vars"]
           [:div {:class "catalog-filter" :hidden true}
            [:label {:for "catalog-query"} "Filter by var name"]
            [:input {:id "catalog-query" :type "search"
                     :placeholder "map or clojure.core/map"}]
            [:p {:role "status"}]]
           (if (seq documents)
             [:ul {:class "catalog-list" :role "list"}
              (for [{:keys [path var-name var-namespace]}
                    (sort-by (juxt :var-name :var-namespace :path) documents)]
                [:li {:data-var-name var-name
                      :data-qualified-name (str var-namespace "/" var-name)}
                 [:a {:href (routes/page-path->href path)}
                  [:code var-name]]])]
             [:p "No vars are available."])
           [:script {:src "/assets/catalog.js" :defer true}]]}))
