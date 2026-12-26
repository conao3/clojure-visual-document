# Stage 2 independent disproof

Audit commit `e356078343ac994538e09b3c214fecd94b2072d8`

Survived 5 | Disproved 3 | Vetoed 2

## 1. Conditional test gap (disproved)

`test/visual_document/core_test.clj:69-85`

An empty directory produced zero checks under plain clojure.test. However, make test selects Kaocha through deps.edn. With stasis/slurp-directory returning {}, the focused production-metadata-test failed with "Test ran without assertions" (kaocha/type/var.clj:39-43). The handler test also requires real var pages. An explicit count would improve diagnostics only.

## 2. Duplicate parsing (survived)

`test/visual_document/core_test.clj:73,81`

Instrumenting yaml/parse-string counted 1358 calls for 679 files. Both loops read immutable data with the same parser options. A test-local reuse probe passed all 2716 assertions with 679 parses. Parse once per entry and preserve both testing contexts and path labels. No global memoization.

## 3. Repeated site construction (survived)

`test/visual_document/core_test.clj:62,88,96,150`

Counted four site builds across site-test, site-escape-test, site-links-test and handler-test. The scans read strings, dissoc returns a new map and handler-test already serves a constant map. A single delayed build passed all 2757 assertions including the independent throwing export stub. Limit sharing to these four tests within one run. Never retain a snapshot across runs.

## 4. Forwarding wrapper (vetoed)

`src/visual_document/pages/sitemap.clj:6-7`

sitemap-html uses routes/page-path->href, which removes index.html. The public sitemap/path->href delegates to routes/path->href and preserves that suffix. The API snapshot lists both namespaces. An absent local caller cannot establish that downstream callers can lose the wrapper.

## 5. Unused public adapter (vetoed)

`src/visual_document/pages/ns.clj:66-69`

The public pages adapter returns a path map, unlike page (one pair) and document (a metadata map). The site uses document and render-var tests page. Neither substitutes for pages in downstream code. Retain the exported var and its arity.

## 6. Duplicate suffix handling (disproved)

`src/visual_document/pages/ns.clj:27,49`

document and private var-path each strip the suffix once from the original path. They do not strip twice in sequence. The title preserves dots while the route escapes them as required by document-test. Sharing an intermediate string has no demonstrated correctness benefit or measured 1.5x gain.

## 7. Route collision (survived)

`src/visual_document/pages/ns.clj:26-32 and src/visual_document/core.clj:45`

All 679 production var paths are distinct. Injecting /a/...yml and /a/[dot-dot].yml with different names into the real site yielded two catalog links to /ns/a/%5Bdot-dot%5D/ and one var page. core.clj:45 collapses keys before Stasis checks across sources. document-test covers dot escaping alone and site-links-test starts after collapse. Reject duplicates with both source paths before export clears target. Preserve existing URLs.

## 8. Published placeholder (survived)

`src/visual_document/pages/function_notation.clj:5-7`

The rendered sitemap links to /function-notation/ and its page contains <h1>hello</h1> as the only page-specific body. README lists the page and core.clj:47 publishes it. Link checks cannot detect placeholder content. Preserve the route and public page function. No replacement text is inferred.

## 9. Redundant docstring (disproved)

`src/visual_document/core.clj:70-73`

The short docstring is generic but accurate for a gen-class -main. It logs args. Makefile invokes export and start-server directly. No broken caller or functional improvement warrants a documentation-only edit.

## 10. Repeated rendering (survived)

`src/visual_document/core.clj:38-49,62-63`

Stasis serve-pages calls get-pages for each servable URI. handler-test replaces site with a constant, masking the cost. Alternating the benchmark order still gave a 3.910x median for unchanged requests. Only the repeated work survives. Changing c/blog-name in memory updated stock HTML but left the prototype stale. Preserve hot reload and avoid process-wide redefinitions.

## Verification

Ran the unchanged suite with Java 21, Clojure 1.12.8 and lock-verified jars via clojure.main. All 11 clojure.test tests passed with 2757 assertions. Both make test-browser tests passed. Probes used in-memory bindings only. Findings 2 and 3 reduce deterministic work counts. No suite wall-time multiplier is claimed.

Protect all 22 API snapshot entries. No timeout or cancellation victim sleeps were found. The CI job timeout stays intact. The separate ci-wins.md Maven cache lead is unproven because local preparation excludes runner cache transfer costs. Keep the workflow and actions.lock unchanged.

Repeated the 10wh.md four-request batch with a 256 MiB heap, three warmup pairs and twelve measured pairs alternating AB and BA. Full maps matched initially and response maps matched with HTTP 200 throughout timing. Ratios below are stock time divided by cached time. No cold export or concurrent server speedup is inferred. Any implementation needs request-safe invalidation for code changes, edited, removed and invalid files, plus memory checks.

3.619x, 4.610x, 4.584x, 3.712x, 3.979x, 4.046x, 3.890x, 3.791x, 3.930x, 3.562x, 4.528x, 3.772x
