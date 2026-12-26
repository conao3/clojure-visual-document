(ns visual-document.pages.function-notation
  (:require
   [hiccup2.core :as h]))

(defn page []
  {:title "function-notation"
   :body (h/html [:main
                  [:h1 "Function notation"]
                  [:p "Some var pages include a " [:code ":c/fn-notation"]
                   " field. It shows a formula for the function."]
                  [:ul
                   [:li [:a {:href "/ns/clojure/core/count/"} "count"]
                    " shows a single expression."]
                   [:li [:a {:href "/ns/clojure/core/assoc-in/"} "assoc-in"]
                    " shows a recursive definition with two cases."]]])})
