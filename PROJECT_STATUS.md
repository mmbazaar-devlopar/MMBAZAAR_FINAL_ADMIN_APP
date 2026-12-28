# PROJECT STATUS

Last updated: 2026-12-28

## Repository

- Destination: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`
- Branch: `main`
- Repository was found in the connected GitHub account.
- Initial repository tree query returned GitHub 409: repository is empty. Architecture and handoff documentation are being established as the initial commit sequence.

## Current state

- Master architecture documented.
- Confirmed own-business and supplier-business rules documented.
- Confirmed reseller business model documented:
  - reseller independently collects customer orders;
  - reseller submits orders to MM BAZAAR;
  - MM BAZAAR collects customer payment;
  - MM BAZAAR provides fixed base price;
  - reseller adds their own margin.
- Reseller fulfillment details and settlement timing/deduction rules remain open.
- No application source code has been migrated.
- No Android build, test, APK build or runtime verification has been performed.

## Source project constraints to preserve

- Source Admin App: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, main.
- Work on main; no branch/PR without explicit instruction.
- No APK build unless explicitly requested.
- Preserve existing features and inspect current source before migration.
- Preserve Dashboard acceptance gate and financial safety requirements.
- Exactly one permitted Actions workflow: Admin App Low Device APK Build. Do not add workflows.

## Next approved work

1. Audit current source Admin App main branch and destination repository.
2. Audit User App, Website and backend contracts as required.
3. Map all existing features/modules/routes and dependencies.
4. Build a migration plan that preserves current behavior and project gates.
5. Only then begin controlled migration to this repository.

## Verification

Documentation write only. No build/test/runtime checks were run. No APK was built.


## Newly documented mandatory policies

- Feature-level independence applies to every small logical capability, not only large modules or business sectors.
- Each feature must own its responsibility and relevant UI/state, domain rules, validation, data access, error/loading handling, permissions, tests and documentation.
- Cross-feature communication must use explicit narrow contracts; one feature must not depend on another feature's private implementation or bypass its data ownership.
- Shared technical infrastructure may be reused, but sector-specific business logic, state and financial ownership remain separate.
- All repository work must be performed directly on main. No other branch may be created, switched to, pushed to or used, and no pull request may be created. Only explicit business-owner instruction can change this rule.
- These are documentation/policy updates only. No application implementation or migration was performed.
