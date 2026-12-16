(ns visual-document.routes
  (:require
   [clojure.string :as str])
  (:import
   [java.net URI]))

(defn path->href [path]
  (.toASCIIString (URI. nil nil path nil)))

(defn page-path->href [path]
  (-> path
      (str/replace #"/index\.html$" "/")
      path->href))
