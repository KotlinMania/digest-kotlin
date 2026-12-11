# Immediate Actions - High-Value Files

Based on AST analysis, here are the concrete next steps.

## Summary

- **Files Present:** 1/14 (7.1%)
- **Function parity:** 15/82 matched (target 19) — 18.3%
- **Class/type parity:** 3/31 matched (target 3) — 9.7%
- **Combined symbol parity:** 18/113 matched (target 22) — 15.9%
- **Average inline-code cosine:** 0.17 (function body across 1 matched files)
- **Average documentation cosine:** 0.99 (doc text across 1 matched files)
- **Cheat-zeroed Files:** 0
- **Critical Issues:** 1 files with <0.60 function similarity
- **Needs Review:** 0 files with 0.60-0.84 function similarity
- **Excellent:** 0 files with >=0.85 function similarity

## Priority 1: Fix Incomplete High-Dependency Files

No incomplete high-dependency files detected.

## Priority 2: Port Missing High-Value Files

Critical missing files (>10 dependencies):

No missing high-value files detected.

## Detailed Work Items

Every matched file is listed below with function and type symbol parity.

### 1. digest

- **Target:** `digest.Digest`
- **Similarity:** 0.17
- **Dependents:** 0
- **Priority Score:** 72508.3
- **Functions:** 15/22 matched (target 19)
- **Missing functions:** `new`, `new_with_prefix`, `digest`, `finalize_reset`, `finalize`, `reset`, `output_size`
- **Types:** 3/3 matched
- **Missing types:** _none_

## Success Criteria

For each file to be considered "complete":
- **Similarity ≥ 0.85** (Excellent threshold)
- All public APIs ported
- All tests ported
- Documentation ported
- port-lint header present

## Reexport / Wiring Modules

These files match `reexport_modules` patterns in `.ast_distance_config.json`. They are filtered out of
normal priority and missing-file ladders because they are wiring
modules, not direct logic ports. Consult them for call-site routing;
do not treat them as the next implementation target by default.

### Missing

| Source | Expected target | Deps | Source path | Expected path |
|--------|-----------------|------|-------------|---------------|
| `lib` | `Lib` | 0 | `lib.rs` | `Lib.kt` |

