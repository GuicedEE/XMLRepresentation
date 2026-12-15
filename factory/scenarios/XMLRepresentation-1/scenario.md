# Scenario for GuicedEE/XMLRepresentation#1

- Issue: https://github.com/GuicedEE/XMLRepresentation/issues/1
- Author: Codex, scenario author
- Base revision: 543d71475f224b32f00fad9691abd318e380a7fb
- Issue body read: 2026-12-15 12:19:10 UTC

All commands below run from the owning repository root in the verifier's checkout. Compare like-for-like analyses and reports: identify their exact revisions, module, report paths, source mapping and analysis dates. The supplied 2026-03-01 baseline is 0.0% overall, unreported new-code coverage and 79 uncovered lines; do not treat it as a current measurement.

| # | Acceptance item (verbatim) | Command or inspection | Success observation | Negative observation |
| --- | --- | --- | --- | --- |
| S1 | Refresh the default-branch analysis and confirm the revision and project key GuicedEE_XMLRepresentation. Report any material change to the baseline or estimate. | Inspect the issue's evidence and the linked SonarCloud analysis at https://sonarcloud.io/dashboard?id=GuicedEE_XMLRepresentation, including analysis revision, date, project key, coverage and uncovered-line counts. | A fresh default-branch analysis identifies the key and exact revision and compares its metrics and any material estimate change with the supplied baseline. | Stale or different revision/key, missing fresh analysis, or no comparison. |
| S2 | Match the Maven test counts and JaCoCo report to the scanned module and revision. Explain any missing metric. | Run `mvn verify` from the repository root; inspect `target/surefire-reports/`, the JaCoCo XML path reported by the build and Sonar scanner logs, and the issue evidence. Compare test totals, revision, module, source paths and imported report with the analysis. | Executed test totals and the XML report match the scanned module and revision; scanner logs show the actual import and source mapping, or any missing metric is specifically explained. | Missing or empty report, zero executed tests, mismatched revision/module/source paths, ignored import, or unexplained missing metric. |
| S3 | Demonstrate the affected branches with assertions and reduce uncovered executable lines where gaps exist. Record the before and after counts. | Inspect `src/test/java/com/guicedee/modules/services/xmlrepresentation/`, the before/after JaCoCo XML line and branch counters for `IXmlRepresentation`, `XmlRenderException` and `XmlContexts`, and the issue evidence; run `mvn verify` from the repository root. | Passing deterministic assertions exercise success, failure and boundary paths, including root and plain XML, failure wrapping and context cache/retry where applicable. Comparable before/after executable uncovered-line counts are recorded and decline where gaps exist; unchanged production behavior and exclusions are evidenced. | Assertions do not exercise claimed branches, tests fail, counts are missing or incomparable, gaps remain without reduction or explanation, or behavior/exclusions changed. |
| S4 | Confirm at least 80% coverage on measurable new code and no overall regression. If no new lines qualify, document the denominator and separately verify the tests locally. | Inspect the SonarCloud analysis and issue evidence for the same revision as S1, including new-code period, lines/conditions to cover, coverage and overall before/after; inspect the local `mvn verify` result. | Measurable new code has at least 80% coverage and overall coverage does not regress against the refreshed comparable baseline; alternatively a zero new-code denominator is documented, tests are verified locally, and overall does not regress. | A nonzero denominator is below 80%, denominator or comparison is absent, overall regresses, or zero-denominator local tests are unverified. |
| S5 | Run the owning module's Maven verify lifecycle and all existing tests. Record exact revisions, commands, results, analysis URL and limitations on this issue. Separate local results from CI evidence and report blocked checks explicitly. | Run `mvn verify` from the repository root; inspect Maven test summaries and the issue evidence, including the CI run and SonarCloud analysis URL. | Verify succeeds with all existing tests executed; evidence records revisions, exact commands, results, URL and limitations, distinguishes local from CI, and identifies any blocked checks. | Verify fails, existing tests are skipped, evidence omits required details, or blocked/CI checks are claimed as successful without evidence. |

## Fixtures

None.

## Result at the base revision

At `543d71475f224b32f00fad9691abd318e380a7fb`, the following read-only inspection ran from the repository root:

```powershell
Test-Path target/site/jacoco/jacoco.xml
Test-Path target/surefire-reports
rg -n 'jacoco|sonar|argLine' pom.xml
rg -n '@Test|assert' src/test/java/com/guicedee/modules/services/xmlrepresentation
```

Both paths returned `False`. The POM search found only the Surefire `argLine` at line 122, and the test search found nine `@Test` declarations with assertions. This is a failure of the report/evidence availability check for S2, not proof that inherited Maven configuration cannot generate a report. Existing assertions found by inspection are only partial S3 evidence; their presence at the base proves no improvement. No before/after coverage, successful test execution or live Sonar analysis was established. S1, S4 and S5 could not be evaluated at the base, and S2 and S3 could not be evaluated fully.

## Gaps

All five acceptance items have rows, but their live analysis, issue evidence and CI checks cannot be run from this supplied issue snapshot. The author was instructed not to call `gh` or post comments and did not inspect a live analysis or issue. Maven verify was not run: this author may create or edit only scenario paths, while a normal verify writes build outputs outside them. Therefore no local test count, JaCoCo counters, import, coverage denominator, before/after comparison or lifecycle result is asserted. The verifier must run the commands and inspect the evidence after implementation. `AGENTS.md`, identified by the controller, is absent at the base revision.
