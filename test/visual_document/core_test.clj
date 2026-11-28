(ns visual-document.core-test
  (:require
   [clojure.string :as str]
   [clojure.test :as t]
   [hiccup2.core :as h]
   [visual-document.core :as c]
   [visual-document.pages.ns :as c.pages.ns]
   [visual-document.pages.sitemap :as c.pages.sitemap]))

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

(t/deftest sitemap-test
  (t/is (= [:ul
            [[:li [:a {:href "/"} "/"]]
             [:li [:a {:href "/ns/clojure/core/map"} "/ns/clojure/core/map"]]]]
           (:body (c.pages.sitemap/sitemap-html {"/index.html" ""
                                                 "/assets/index.css" ""
                                                 "/ns/clojure/core/map/index.html" ""})))))

(t/deftest site-test
  (t/is (empty? (->> (c/site)
                     (filter (fn [[key val]]
                               (and (str/ends-with? key ".html")
                                    (re-find #"@[0-9a-f]{6,}" val))))
                     (map key)))))
