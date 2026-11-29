(ns visual-document.core-test
  (:require
   [clojure.string :as str]
   [clojure.test :as t]
   [hiccup2.core :as h]
   [stasis.core :as stasis]
   [visual-document.core :as c]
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
    (t/is (= "<ul><li>:arglists ([step &amp; {:keys [vf kf], :or {:vf identity, :initk nil}}])</li></ul>"
             (render-var "arglists:\n- - step\n  - '&'\n  - keys: [vf, kf]\n    or: {vf: identity, initk: null}\n")))
    (t/is (= "<ul><li>:inline-arities (1 2)</li></ul>"
             (render-var "inline-arities: [1, 2]\n")))))

(t/deftest render-page-test
  (t/testing "strings in the title and the body are escaped"
    (let [html (c/render-page {:title "clojure/core/<" :body [:p "<lambda> & \"x\""]})]
      (t/is (string? html))
      (t/is (str/starts-with? html "<!DOCTYPE html>\n<html lang=\"ja\">"))
      (t/is (str/includes? html "<title>clojure/core/&lt; - clojure.core cheatsheet</title>"))
      (t/is (str/includes? html "<p>&lt;lambda&gt; &amp; &quot;x&quot;</p>"))))
  (t/testing "a rendered body is kept as is"
    (t/is (str/includes? (c/render-page {:title "foo" :body (h/html [:p "a & b"])})
                         "<p>a &amp; b</p>"))))

(t/deftest sitemap-test
  (t/is (= [:ul
            [[:li [:a {:href "/"} "/"]]
             [:li [:a {:href "/ns/clojure/core/*print-length*"} "/ns/clojure/core/*print-length*"]]
             [:li [:a {:href "/ns/clojure/core/-%3E"} "/ns/clojure/core/->"]]
             [:li [:a {:href "/ns/clojure/core/a%25b%23c"} "/ns/clojure/core/a%b#c"]]
             [:li [:a {:href "/ns/clojure/core/coll%3F"} "/ns/clojure/core/coll?"]]
             [:li [:a {:href "/ns/clojure/core/map"} "/ns/clojure/core/map"]]]]
           (:body (c.pages.sitemap/sitemap-html {"/index.html" ""
                                                 "/assets/index.css" ""
                                                 "/ns/clojure/core/*print-length*/index.html" ""
                                                 "/ns/clojure/core/->/index.html" ""
                                                 "/ns/clojure/core/a%b#c/index.html" ""
                                                 "/ns/clojure/core/coll?/index.html" ""
                                                 "/ns/clojure/core/map/index.html" ""})))))

(t/deftest site-test
  (t/is (empty? (->> (c/site)
                     (filter (fn [[key val]]
                               (and (str/ends-with? key ".html")
                                    (re-find #"@[0-9a-f]{6,}" val))))
                     (map key)))))

(t/deftest site-escape-test
  (t/is (empty? (->> (c/site)
                     (filter (fn [[key val]]
                               (and (str/ends-with? key ".html")
                                    (re-find #"<lambda>|<classpath>|<filters>|&amp;(?:lt|gt|amp|quot|apos);" val))))
                     (map key)))))

(t/deftest site-links-test
  (t/testing "every link in the sitemap decodes to the path of an exported page"
    (let [site (dissoc (c/site) "/sitemap/index.html")
          [_ links] (:body (c.pages.sitemap/sitemap-html site))]
      (t/is (= (->> (keys site)
                    (filter #(str/ends-with? % ".html"))
                    (map stasis/normalize-uri)
                    set)
               (->> links
                    (map (fn [[_li [_a {:keys [href]}]]]
                           (let [uri (URI. href)]
                             (when-not (or (.getRawQuery uri) (.getRawFragment uri))
                               (stasis/normalize-uri (str (str/replace (.getRawPath uri) #"/$" "") "/"))))))
                    set))))))
