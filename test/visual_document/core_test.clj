(ns visual-document.core-test
  (:require
   [clj-yaml.core :as yaml]
   [clojure.string :as str]
   [clojure.test :as t]
   [clojure.walk :as walk]
   [hiccup2.core :as h]
   [stasis.core :as stasis]
   [visual-document.core :as c]
   [visual-document.pages.index :as c.pages.index]
   [visual-document.pages.ns :as c.pages.ns]
   [visual-document.pages.sitemap :as c.pages.sitemap])
  (:import
   [java.net URI]))

(defn- render-var [yml]
  (let [[_key val] (c.pages.ns/page ["/clojure/core/foo.yml" yml])]
    (str (h/html (:body val)))))

(t/deftest ns-page-test
  (t/testing "a key and its value are separated"
    (t/is (= "<ul><li>:added 1.0</li><li>:line 16</li><li>:dynamic true</li></ul>"
             (render-var "added: '1.0'\nline: 16\ndynamic: true\n"))))
  (t/testing "collections are printed as Clojure data"
    (t/is (= "<ul><li>:arglists ([] [f coll] [f c1 &amp; colls])</li></ul>"
             (render-var "arglists:\n- []\n- [f, coll]\n- [f, c1, '&', colls]\n")))
    (t/is (= "<ul><li>:arglists ([m [k &amp; ks] v])</li></ul>"
             (render-var "arglists:\n- - m\n  - [k, '&', ks]\n  - v\n")))
    (t/is (= "<ul><li>:arglists ([step &amp; {:keys [vf kf], :or {vf identity, initk nil}}])</li></ul>"
             (render-var "arglists:\n- - step\n  - '&'\n  - keys: [vf, kf]\n    or: {vf: identity, initk: null}\n")))
    (t/is (= "<ul><li>:inline-arities (1 2)</li></ul>"
             (render-var "inline-arities: [1, 2]\n")))))

(t/deftest render-page-test
  (t/testing "strings in the title and the body are escaped"
    (let [html (c/render-page {:title "clojure/core/<" :body [:p "<lambda> & \"x\""]})]
      (t/is (string? html))
      (t/is (str/starts-with? html "<!DOCTYPE html>\n<html lang=\"en\">"))
      (t/is (str/includes? html "<title>clojure/core/&lt; - clojure.core cheatsheet</title>"))
      (t/is (str/includes? html "<p>&lt;lambda&gt; &amp; &quot;x&quot;</p>"))))
  (t/testing "a rendered body is kept as is"
    (t/is (str/includes? (c/render-page {:title "foo" :body (h/html [:p "a & b"])})
                         "<p>a &amp; b</p>"))))

(t/deftest sitemap-test
  (t/is (= [:ul
            [[:li [:a {:href "/"} "/"]]
             [:li [:a {:href "/ns/clojure/core/*print-length*/"} "/ns/clojure/core/*print-length*"]]
             [:li [:a {:href "/ns/clojure/core/-%3E/"} "/ns/clojure/core/->"]]
             [:li [:a {:href "/ns/clojure/core/a%25b%23c/"} "/ns/clojure/core/a%b#c"]]
             [:li [:a {:href "/ns/clojure/core/coll%3F/"} "/ns/clojure/core/coll?"]]
             [:li [:a {:href "/ns/clojure/core/map/"} "/ns/clojure/core/map"]]]]
           (:body (c.pages.sitemap/sitemap-html {"/index.html" ""
                                                 "/assets/index.css" ""
                                                 "/ns/clojure/core/*print-length*/index.html" ""
                                                 "/ns/clojure/core/->/index.html" ""
                                                 "/ns/clojure/core/a%b#c/index.html" ""
                                                 "/ns/clojure/core/coll?/index.html" ""
                                                 "/ns/clojure/core/map/index.html" ""})))))

(def ^:dynamic ^:private *site* nil)

(t/use-fixtures :once
  (fn [run-tests]
    (binding [*site* (delay (c/site))]
      (run-tests))))

(t/deftest site-test
  (t/is (empty? (->> @*site*
                     (filter (fn [[key val]]
                               (and (str/ends-with? key ".html")
                                    (re-find #"@[0-9a-f]{6,}" val))))
                     (map key)))))

(t/deftest production-metadata-test
  (let [documents (update-vals (stasis/slurp-directory "resources/prd/ns" #"\.yml$")
                               yaml/parse-string)]
    (t/testing "arglists match the metadata of the documented var"
      (let [strip-ns (partial walk/postwalk #(if (symbol? %) (symbol (name %)) %))]
        (doseq [[path {:keys [ns name arglists]}] documents
                :let [documented-var (ns-resolve (symbol ns) (symbol name))]]
          (t/is (some? documented-var) path)
          (t/is (= (strip-ns (:arglists (meta documented-var)))
                   (some-> arglists c.pages.ns/format-value read-string))
                path))))
    (t/testing "annotations use known keys and categories"
      (doseq [[path data] documents]
        (t/is (empty? (remove #{:c/category :c/source :c/function :c/fn-notation :c/fn-notation-env :c/impl}
                              (filter #(= "c" (namespace %)) (keys data))))
              path)
        (t/is (contains? #{nil "collection" "predicate"} (:c/category data)) path)))))

(t/deftest site-escape-test
  (t/is (empty? (->> @*site*
                     (filter (fn [[key val]]
                               (and (str/ends-with? key ".html")
                                    (re-find #"<lambda>|<classpath>|<filters>|&amp;(?:lt|gt|amp|quot|apos);" val))))
                     (map key)))))

(t/deftest site-links-test
  (t/testing "every link in the sitemap decodes to the path of an exported page"
    (let [site (dissoc @*site* "/sitemap/index.html")
          [_ links] (:body (c.pages.sitemap/sitemap-html site))]
      (t/is (= (->> (keys site)
                    (filter #(str/ends-with? % ".html"))
                    (map stasis/normalize-uri)
                    set)
               (->> links
                    (map (fn [[_li [_a {:keys [href]}]]]
                           (let [uri (URI. href)]
                             (when-not (or (.getRawQuery uri) (.getRawFragment uri))
                               (stasis/normalize-uri (.getRawPath uri))))))
                    set))))))

(t/deftest document-test
  (t/testing "metadata supplies the real var spelling without changing well-known URLs"
    (t/is (= {:path "/ns/clojure/core/[s]/index.html",
              :var-name "/",
              :var-namespace "clojure.core"}
             (-> (c.pages.ns/document ["/clojure/core/[s].yml" "ns: clojure.core\nname: /\n"])
                 (dissoc :page))))
    (t/is (= "/ns/clojure/core/map?/index.html"
             (first (c.pages.ns/page ["/clojure/core/map?.yml" "name: map?\n"])))))
  (t/testing "the last segment can neither navigate up nor collapse into its parent"
    (t/is (= "/ns/clojure/core/[dot-dot]/index.html"
             (first (c.pages.ns/page ["/clojure/core/...yml" "name: ..\n"]))))
    (t/is (= "/ns/clojure/core/[dot]/index.html"
             (first (c.pages.ns/page ["/clojure/core/..yml" "name: .\n"])))))
  (t/testing "optional metadata falls back to the source path"
    (t/is (= {:var-name "fallback", :var-namespace "example.core"}
             (select-keys (c.pages.ns/document ["/example/core/fallback.yml" "name: ' '\n"])
                          [:var-name :var-namespace]))))
  (t/testing "invalid data fails with the source path instead of a low-level map error"
    (doseq [yml ["[one, two]" "name: [unclosed"]]
      (let [error (try
                    (c.pages.ns/document ["/example/broken.yml" yml])
                    nil
                    (catch clojure.lang.ExceptionInfo error error))]
        (t/is (= "/example/broken.yml" (:path (ex-data error))))
        (t/is (some-> error ex-message (str/includes? "/example/broken.yml")))))))

(t/deftest catalog-test
  (let [docs (map c.pages.ns/document [["/clojure/core/z.yml" "name: z\n"]
                                       ["/clojure/core/<.yml" "name: '<'\n"]
                                       ["/clojure/core/[s].yml" "name: /\n"]])
        html (c/render-page (c.pages.index/page docs))]
    (t/is (str/includes? html "<label for=\"catalog-query\">Filter by var name</label>"))
    (t/is (str/includes? html "href=\"/ns/clojure/core/%5Bs%5D/\"><code>/</code>"))
    (t/is (str/includes? html "href=\"/ns/clojure/core/%3C/\"><code>&lt;</code>"))
    (t/is (str/includes? html "data-qualified-name=\"clojure.core/&lt;\""))
    (t/is (= ["/" "&lt;" "z"] (map second (re-seq #"<code>([^<]+)</code>" html))))
    (t/is (str/includes? html "src=\"/assets/catalog.js\""))
    (t/is (str/includes? (c/render-page (c.pages.index/page)) "No vars are available."))))

(t/deftest handler-test
  (let [handler (#'c/serve (constantly @*site*))
        home (handler {:uri "/"})
        css (handler {:uri "/assets/index.css"})
        script (handler {:uri "/assets/catalog.js"})
        dot-dot (handler {:uri "/ns/clojure/core/%5Bdot-dot%5D/"})
        division (handler {:uri "/ns/clojure/core/%5Bs%5D/"})
        predicate (handler {:uri "/ns/clojure/core/coll%3F/"})]
    (t/is (str/includes? (:body (handler {:uri "/function-notation/"})) ":c/fn-notation"))
    (t/is (str/includes? (:body home) "href=\"/sitemap/\""))
    (t/is (str/includes? (:body home) "href=\"/ns/clojure/core/%5Bdot-dot%5D/\""))
    (t/is (every? #(= 200 (:status %)) [home css script dot-dot division predicate]))
    (t/is (= "text/css" (get-in css [:headers "Content-Type"])))
    (t/is (= "text/javascript" (get-in script [:headers "Content-Type"])))
    (t/is (str/includes? (:body dot-dot) ":name .."))
    (t/is (str/includes? (:body division) ":name /"))
    (t/is (str/includes? (:body predicate) ":name coll?"))
    (t/is (= 404 (:status (handler {:uri "/missing/"}))))))

(t/deftest cached-site-test
  (let [inputs (atom {:sources {"/x.yml" "name: x"} :public {} :spectrum {}})
        pages (#'c/cached-site #(deref inputs))
        initial (pages)]
    (t/is (identical? initial (pages)))
    (swap! inputs assoc-in [:sources "/x.yml"] "name: changed")
    (t/is (str/includes? (get (pages) "/ns/x/index.html") ":name changed"))
    (swap! inputs assoc-in [:sources "/x.yml"] "name: [broken")
    (dotimes [_ 2]
      (t/is (thrown-with-msg? clojure.lang.ExceptionInfo #"/x.yml" (pages))))
    (swap! inputs assoc :sources {} :public {"/a.css" "new"})
    (t/is (nil? (get (pages) "/ns/x/index.html")))
    (t/is (= "new" (get (pages) "/a.css")))
    (with-redefs [c/blog-name "Reloaded"]
      (t/is (str/includes? (get (pages) "/index.html") "Reloaded")))
    (t/is (not (str/includes? (get (pages) "/index.html") "Reloaded")))))

(t/deftest duplicate-route-test
  (let [sources {"/a/...yml" "name: dots" "/a/[dot-dot].yml" "name: literal"}
        error (try
                (#'c/render-site {:sources sources :public {} :spectrum {}})
                (catch clojure.lang.ExceptionInfo error error))]
    (t/is (= "/ns/a/[dot-dot]/index.html" (:path (ex-data error))))
    (t/is (= (set (keys sources)) (set (:sources (ex-data error)))))))

(t/deftest validate-before-export-test
  (let [cleared? (atom false)]
    (with-redefs [c/site (fn [] (throw (ex-info "Invalid fixture" {})))
                  stasis/empty-directory! (fn [_] (reset! cleared? true))]
      (t/is (thrown-with-msg? clojure.lang.ExceptionInfo #"Invalid fixture" (c/export))))
    (t/is (false? @cleared?))))
