(ns visual-document.core
  (:require
   [clojure.tools.logging :as log]
   [hiccup.page :as h.page]
   [hiccup2.core :as h]
   [ring.adapter.jetty :as jetty]
   [ring.middleware.content-type :refer [wrap-content-type]]
   [stasis.core :as stasis]
   [visual-document.pages.function-notation :as c.pages.function-notation]
   [visual-document.pages.index :as c.pages.index]
   [visual-document.pages.ns :as c.pages.ns]
   [visual-document.pages.sitemap :as c.pages.sitemap])
  (:gen-class))

(def blog-name "clojure.core cheatsheet")
(def stasis-config {:stasis/ignore-nil-pages? true})

(defn render-page [{:keys [title body]}]
  (str
   (h/html {:mode :html}
           (h.page/doctype :html5)
           [:html {:lang "en"}
            [:head
             [:meta {:http-equiv "Content-Type" :content "text/html; charset=utf-8"}]
             [:meta {:name "viewport" :content "width=device-width,initial-scale=1"}]
             [:title (format "%s - %s" title blog-name)]
             (h.page/include-css "/assets/modern-css-reset.css")
             (h.page/include-css "/assets/spectrum/color-palette.css")
             (h.page/include-css "/assets/spectrum/typography.css")
             (h.page/include-css "/assets/index.css")]
            [:body
             [:h2 blog-name]
             [:nav {:class "site-nav" :aria-label "Site"}
              [:a {:href "/"} "Home"]
              [:a {:href "/sitemap/"} "Sitemap"]]
             body]])))

(defn- read-inputs []
  {:sources (stasis/slurp-directory "resources/prd/ns" #"\.yml$")
   :public (stasis/slurp-directory "resources/public" #"\.[^.]+$")
   :spectrum (stasis/slurp-directory "generated/spectrum" #"\.[^.]+$")})

(defn- render-site [{:keys [sources public spectrum]}]
  (let [docs (mapv (fn [[source :as entry]]
                     (assoc (c.pages.ns/document entry) :source source))
                   sources)
        _ (doseq [[path matches] (group-by :path docs)
                  :when (next matches)]
            (let [files (mapv :source matches)]
              (throw (ex-info (str "Duplicate route " path " from " files)
                              {:path path :sources files}))))
        obj (stasis/merge-page-sources
             {:public public
              :spectrum (update-keys spectrum (partial str "/assets/spectrum"))
              :prd-ns (into {} (map (juxt :path (comp render-page :page))) docs)
              :static {"/index.html" (render-page (c.pages.index/page docs))
                       "/function-notation/index.html" (render-page (c.pages.function-notation/page))}})]
    (-> obj
        (assoc "/sitemap/index.html" (-> (c.pages.sitemap/sitemap-html obj) render-page)))))

(defn site []
  (render-site (read-inputs)))

(defn export [& _args]
  (let [pages (site)
        export-dir "./target"
        load-export-dir #(stasis/slurp-directory export-dir #"\.[^.]+$")
        old-files (load-export-dir)]
    (stasis/empty-directory! export-dir)
    (println "Exporting...")
    (stasis/export-pages pages export-dir stasis-config)
    (println "Export complete:")
    (stasis/report-differences old-files (load-export-dir))))

(defn- render-state []
  ;; Include private helpers and values such as blog-name in REPL reloads.
  (into {} (for [ns-sym '[visual-document.core visual-document.routes
                          visual-document.pages.function-notation
                          visual-document.pages.index visual-document.pages.ns
                          visual-document.pages.sitemap]
                 v (vals (ns-interns ns-sym))]
             [v @v])))

(defn- cached-site [load-inputs]
  (let [cache (atom nil)]
    (fn []
      (let [inputs (load-inputs)]
        (locking cache
          (let [state (render-state)
                [old-state old-inputs pages] @cache]
            (if (and (= state old-state) (= inputs old-inputs))
              pages
              (let [fresh (render-site inputs)]
                (when (= state (render-state))
                  (reset! cache [state inputs fresh]))
                fresh))))))))

(defn- serve [get-pages]
  (wrap-content-type (stasis/serve-pages get-pages stasis-config)))

(defn handler []
  (serve (cached-site #'read-inputs)))

(defn start-server [& _args]
  (jetty/run-jetty
   (handler)
   {:port 8080 :join? false}))

(defn -main
  "The entrypoint."
  [& args]
  (log/info args))
