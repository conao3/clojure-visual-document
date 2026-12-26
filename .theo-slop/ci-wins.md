# CI execution time

One opportunity in `.github/workflows/ci.yml`. Configure the existing setup-java action with `cache: maven` and `cache-dependency-path` covering deps.edn and deps-lock.json. Verify a second run restores ~/.m2/repository and measure restore and save costs before adoption.

The Cloud VM dependency preparation proxy took 3.749 s cold and 0.110 s populated, a 3.639 s difference for 204 locked files. Ten parallel curl workers fetch absent files from Clojars and Maven Central (repo.maven.apache.org), verify each SHA-256 against deps-lock.json and store it under ~/.m2/repository. A populated run checks existence only. This measures local preparation, excludes queue time and cache transfer, and cannot establish net GitHub runner savings. The lock includes multiple versions. CI resolves only the selected dependencies.

The single job cancels superseded refs and has a 15 minute timeout. No Nix, Cargo, npm install, serialized build flags or source-built tools. The Clojure tests, standalone Node tests and file export check distinct behavior. All four actions use release tags. No workflow or lock edit.
