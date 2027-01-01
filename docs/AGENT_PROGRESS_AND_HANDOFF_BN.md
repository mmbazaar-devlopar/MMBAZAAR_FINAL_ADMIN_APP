# MM BAZAAR — Agent Progress & Handoff

**Repository:** mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP
**Branch:** main
**Authority:** PROJECT_GUIDE.md এবং docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md
**Purpose:** Agent/session বদলালেও বাস্তব implementation progress ও পরবর্তী কাজের নির্ভুল handoff ধরে রাখা।

## 1. বর্তমান baseline

- **Tracking state:** GOVERNANCE_ALIGNED_RETROFIT_PENDING
- **Implementation status:** এই ফাইলে এখনো কোনো feature completion claim করা হয়নি।
- **Repository context:** main branch-এ বিদ্যমান Kotlin Android/Supabase codebase আছে। এই progress record তৈরির সময় কোনো build, test, lint, audit বা runtime verification করা হয়নি।
- **Business architecture:** Parent Admin App-এর ভিতরে Own Business, Supplier ও Reseller তিনটি সম্পূর্ণ স্বতন্ত্র Business Application।
- **Current phase:** Agent governance ও feature-level independence rules স্থাপিত; পরবর্তী ধাপ হলো Own Business থেকে শুরু করে বিদ্যমান implementation-এর Blueprint retrofit। এটি full repository audit নয়।

## 2. Active work item

- **Epic:** নির্ধারিত হয়নি।
- **Feature/Sub-feature:** নির্ধারিত হয়নি।
- **Status:** IN_PROGRESS
- **Owner/Agent:** পরবর্তী দায়িত্বপ্রাপ্ত coding agent।
- **Blocker:** কোনো business policy অজানা থাকলে সংশ্লিষ্ট অংশ আলাদাভাবে নথিভুক্ত করতে হবে; অনুমান নয়।

## 3. Completed implementation

এই baseline entry-তে কোনো application feature implementation সম্পন্ন হয়েছে বলে দাবি করা হচ্ছে না। আগের commit/code-কে এই file তৈরির কারণে tested বা verified বলা যাবে না। পরবর্তী agent বাস্তব code context দেখে কেবল নিশ্চিতভাবে শনাক্ত করা কাজই এখানে completed হিসেবে যোগ করবে।

## 4. Changed files / commits

| Date | Commit SHA | Files | Actual change | Status |
|---|---|---|---|---|
| Initial documentation setup | এই handoff file তৈরির commit | PROJECT_GUIDE.md, README.md, docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md, docs/AGENT_PROGRESS_AND_HANDOFF_BN.md | Agent documentation structure প্রতিষ্ঠা | Documentation only; app code unchanged |

## 5. Known constraints

1. PROJECT_GUIDE.md-এর CODE ONLY policy কার্যকর: কোনো build/test/check/lint/audit/verification নয়।
2. সব কাজ main branch-এ; branch/PR workflow নয়।
3. Product/business authority একমাত্র docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md।
4. তিনটি business app-এর operational data, dashboard, navigation, permissions, workflows ও financial ledger আলাদা।
5. অজানা business/financial policy অনুমান করা যাবে না।
6. এই progress file ছাড়া অন্য progress/report file তৈরি করা যাবে না।

## 6. Next agent — exact resume instructions

1. PROJECT_GUIDE.md সম্পূর্ণ পড়ো।
2. docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md-এর authority section এবং প্রাসঙ্গিক epic/feature পড়ো।
3. এই progress file পড়ো এবং বর্তমান main-branch code থেকে পরবর্তী অসমাপ্ত P0/P1 item নির্ধারণ করো।
4. শুধু নির্বাচিত item-এর প্রয়োজনীয় Kotlin source, Supabase contract, schema/RLS/RPC/Edge Function পড়ো; full audit নয়।
5. Existing code ও contracts-এর সঙ্গে মিলে একটি coherent implementation batch লেখো।
6. কোনো build/test/check/audit/verification চালাবে না।
7. Batch শেষে এই progress file update করো এবং পরবর্তী agent-এর জন্য নির্দিষ্ট file paths ও next task লিখে দাও।

**পরবর্তী একক task:** Master Blueprint-এর P0/P1 priority অনুসারে বর্তমান codebase-এ সবচেয়ে আগে প্রয়োজনীয়, অসমাপ্ত এবং নিরাপদে implement করা যায় এমন feature নির্ধারণ করে তার implementation শুরু করা।

## 7. Update template

পরবর্তী batch-এ এই অংশ append/replace করে হালনাগাদ করবে:

- **Updated at:** YYYY-MM-DD HH:mm TZ
- **Status:** IN_PROGRESS / CODE_WRITTEN_NOT_TESTED / BLOCKED_BY_BUSINESS_RULE
- **Epic / Feature:**
- **Implemented in this batch:**
- **Changed files:**
- **Commit SHA:**
- **Remaining work:**
- **Blockers / approvals:**
- **Next agent task:**


## 8. UI/UX specification update

- **Update:** Master Blueprint-এর Section 36–37-এ বাধ্যতামূলক dashboard-first, hamburger drawer, full-page feature navigation, screen-by-screen contract, প্রতিটি button/action mapping, feature independence, logical folder architecture, visual foundation tokens, typography, iconography, grid/breakpoints, elevation, motion, accessibility এবং completeness rules যোগ করা হয়েছে।
- **Guide update:** PROJECT_GUIDE.md-তে UI/UX ও feature independence execution rules যোগ হয়েছে।
- **Implementation status:** Documentation/specification only. কোনো Android UI বা business feature code লেখা হয়নি; build/test/check/audit/verification চালানো হয়নি।
- **Next:** Agent প্রথমে বিদ্যমান Android UI framework/navigation structure অনুযায়ী Section 36-এর target map তৈরি করবে, তারপর অনুমোদিত code-only workflow-তে parent shell ও shared design foundation-এর পরবর্তী অসমাপ্ত implementation শুরু করবে। Existing framework না বুঝে নতুন architecture/module migration করবে না।

## 9. Settings & Control Center specification update

- **Update:** Master Blueprint-এর Section 38-এ Parent Admin এবং Own, Supplier, Reseller-এর পৃথক Settings scope, category inventory, navigation, typed setting contract, validation, permission, approval, audit/history, rollback, security, search, screen inventory ও acceptance criteria যোগ হয়েছে।
- **Guide update:** PROJECT_GUIDE.md-তে settings isolation, feature ownership, server-side authorization ও implementation discipline বাধ্যতামূলক করা হয়েছে।
- **Implementation status:** Documentation/specification only. কোনো Settings UI/backend/control code লেখা হয়নি; build/test/check/audit/verification চালানো হয়নি।
- **Next:** বিদ্যমান app shell/navigation, settings/preferences, auth/RLS ও configuration contracts inspect করে চার scope-এর implementation map তৈরি; তারপর code-only workflow-তে পরবর্তী অসমাপ্ত Settings foundation implement। অজানা business policy অনুমান নয়।


## 10. Design foundation correction — initial implementation batch

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** App shell / shared visual foundation / authentication entry
- **Implemented in this batch:**
  - Centralized semantic palette roles for surfaces, borders, text, disabled state, focus, brand action, and app identity accents.
  - Replaced the login page's decorative pastel-circle background, metallic wordmark, layered logo, heavy gradients, and oversized borders with a restrained neutral surface and a single gold primary action.
  - Simplified the shared brand header to one original logo asset and a consistent wordmark, avoiding decorative duplication and metallic effects.
  - Preserved authentication, biometric, session, and permission flow logic; only presentation styling was changed.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/core/design/AdminDesignTokens.kt`
  - `app/src/main/java/com/mmbazaar/admin/Branding.kt`
  - `app/src/main/java/com/mmbazaar/admin/MainActivity.kt`
- **Commit SHA:** `cb10f3f3317104307576011a2bf0dcc8848edbd6`
- **Remaining work:** Apply the same token-driven visual system to the parent launcher, Own/Supplier/Reseller shells, dashboards, and feature screens. Inspect each screen only when its implementation batch is selected.
- **Blockers / approvals:** None for this visual foundation batch.
- **Next agent task:** Refactor the parent business-app launcher and top-level shell to the Blueprint's dashboard-first and per-app hamburger-drawer navigation rules, using the shared semantic design tokens. Do not run build/test/check/audit/verification.


## 11. Parent Launcher realignment — independent business app entry points

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Launcher / business application entry
- **Blueprint alignment:** Section 36.1–36.3
- **Implemented in this batch:**
  - Replaced the former global dashboard-style landing screen and five-item bottom navigation with a focused Parent Launcher.
  - Added three permission-gated, individually identified application entries for Own Business, Supplier Business and Reseller Business.
  - Removed the cross-business catalogue comparison chart and decorative synthetic KPI cards from the launcher; each business app remains responsible for its own operational dashboard and metrics.
  - Applied semantic design tokens to launcher surfaces, typography, borders, business identity accents and primary entry actions.
  - Added a 48dp accessible hamburger-style Parent Admin menu action, retaining only existing permission-gated administrative destinations, profile and sign-out.
  - Preserved existing session and authorization checks and reused current destination Activities; no business repository, Supabase schema, RLS, RPC or Edge Function was modified.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHA:** `d63b22c3b540bee55ab80d7fcfa3f4174775d4bd` (implementation batch; subsequent repository method correction recorded in commits `1dacd18b87e99f998d4d411c23631c7f5bfc1370` and `797164a227c15a006e9eb00abed1e06b4655f75e`)
- **Remaining work:** Refactor each business application's own landing Activity so its first page is its own dashboard and its hamburger drawer exposes only that app's feature routes. Continue applying the semantic design system to feature screens.
- **Blockers / approvals:** No new business policy introduced. Existing permission mapping was preserved as currently implemented; it may need a dedicated authorization-policy task if the product owner changes the entitlement model.
- **Next agent task:** Inspect the current Own Business dashboard/workspace entry and its existing feature destinations, then implement the Own Business dashboard-first shell with app-specific hamburger navigation and full-page route destinations. Do not run build/test/check/audit/verification.

## 12. Own Business app shell and dashboard visual correction

- **Updated at:** 2026-12-31 01:29 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Own Business app shell and dashboard
- **Blueprint alignment:** Section 36 dashboard-first, app-scoped hamburger navigation, full-page feature destinations, semantic visual tokens.
- **Implemented in this batch:**
  - Replaced the Own Business floating PopupMenu navigation with a full-height, app-scoped side drawer.
  - Added grouped navigation entries for Own dashboard, products, inventory, purchases, orders, customers and finance, each guarded by its existing AdminAction permission.
  - Added stable action identifiers to drawer destinations and retained the existing full-page screen methods/controllers.
  - Kept parent app switching and sign-out as explicit drawer actions; no Supplier or Reseller destinations were mixed into Own Business navigation.
  - Removed the Own dashboard's decorative blue/teal gradient hero and aligned its hero/card surfaces with the central semantic surface, border and Own accent tokens.
  - Preserved dashboard data loading, metric formulas, ledger caveats, and all Supabase repositories/contracts.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Own Business drawer: `caa2ed2679af3906e96e51ce88a2809acebbd171`
  - Own dashboard token alignment: `9e4a17ece83b83199fee830d61eb84b13656e321`
  - Progress handoff: pending
- **Remaining work:** Own Business screen-level palette cleanup remains for feature views; Supplier and Reseller still need their own independent dashboard-first shells and drawer navigation. Parent launcher currently routes Supplier to management/orders destinations rather than a dedicated Supplier shell.
- **Blockers / approvals:** No new business or financial policy introduced. No Supabase schema, RLS, RPC, Edge Function, or live project data was changed.
- **Next agent task:** Inspect the Supplier app's current entry Activity and feature destination contracts, then implement its dashboard-first app shell and Supplier-only hamburger drawer. Preserve existing Supplier repositories, permissions and finance/order flows. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification, or runtime operation was run, as required by CODE ONLY policy.

## 13. Supplier Business dashboard-first application shell

- **Updated at:** 2026-12-31 01:46 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Supplier Business app shell and navigation
- **Blueprint alignment:** Sections 3.2, 4, 7, 36 and 36.1–36.20. Supplier dashboard and navigation are independent from Own and Reseller.
- **Implemented in this batch:**
  - Added `SupplierBusinessWorkspaceActivity` as the Supplier Business application landing page.
  - Added a Supplier-only dashboard using existing Supplier profile, catalogue and supplier-order repositories.
  - Dashboard summaries are limited to source-backed counts: supplier profiles, catalogue products, active products, active zero-stock products, supplier order records, acknowledgement-pending records and missing tracking records. No unsupported supplier share, receivable, remittance, delivery-charge or profit amount is fabricated.
  - Added a full-height Supplier-scoped hamburger drawer with stable action IDs and permission-gated full-page destinations for supplier profiles, catalogue, orders and finance.
  - Added explicit parent app switch and sign-out actions.
  - Registered the new Activity in AndroidManifest and routed the Parent Launcher Supplier entry to it.
  - Existing Supplier management/catalogue/order/finance Activities and their repositories remain the destination implementations; no Supplier data contract or backend behavior was replaced.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt` (new)
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Supplier workspace Activity: `f69f283e4a140278a15b6c41d62740cb4615bb31`
  - Manifest registration: `6a797ca297e427be2a04552fedd78ef89268d89a`
  - Parent launcher routing: `d9748ee650f15cab6f62020a15da6e94d365a20e`
  - Progress handoff: pending
- **Remaining work:** Supplier module Activities still contain legacy horizontal action rows and local visual styling; convert their headers/navigation to the shared app-shell contract without changing module workflows. Supplier dashboard currently reports operational source counts only; full Supplier finance KPIs require explicit, source-backed KPI definitions and reconciliation contracts. Reseller Activity already has a dashboard controller/view but still uses a horizontal top-level navigation row; refactor it into the same dashboard-first hamburger pattern and apply the Reseller semantic palette.
- **Blockers / approvals:** Supplier settlement formulas, remittance due/overdue definitions, supplier percentage recognition, delivery cost treatment and other financial policy were not inferred. No Supabase schema, RLS, RPC, Edge Function or live data was changed.
- **Next agent task:** Refactor `ResellerBusinessActivity` top-level horizontal navigation into a Reseller-only hamburger drawer, preserving its existing dashboard controller/view, per-feature controllers, permission gates, payout evidence workflow and Reseller-only repositories. Keep all feature destinations full-page within the current Activity. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification, or runtime operation was run, as required by CODE ONLY policy.

## 14. Reseller Business dashboard-first navigation refactor

- **Updated at:** 2026-12-31 02:02 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Reseller Business app shell and navigation
- **Blueprint alignment:** Sections 3.3, 4, 7, 36 and 36.1–36.20. Reseller dashboard remains the landing page and all Reseller modules are reached through its own hamburger drawer.
- **Implemented in this batch:**
  - Removed the legacy horizontal-scroll, top-level row of navigation buttons from `ResellerBusinessActivity`.
  - Added a Reseller-scoped hamburger action and full-height side drawer with grouped destinations: dashboard, approved catalogue, reseller profiles, product eligibility, policy/settings, reseller orders and finance/settlement.
  - Added stable action IDs to drawer entries; settlement destination remains permission-gated by `MANAGE_FINANCE`.
  - Kept each destination as its existing full-page view hosted by the Reseller Activity; no half-screen feature or global bottom navigation introduced.
  - Added explicit parent app switch and sign-out actions to the drawer.
  - Preserved existing Reseller controllers, state collectors, repositories, order request journal, collection review, payout evidence upload/open/archive/restore, dispute and policy workflows.
  - Preserved Reseller-only repository injection; no Own or Supplier repository was introduced.
  - Drawer colors, typography, border, touch target and selected state consume the central Reseller semantic palette and layout tokens.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Reseller navigation refactor: `f9500d02e4f0d9aadf5bb4101af53fb52e4f2730`
  - Progress handoff: pending
- **Remaining work:** Reseller dashboard and module screens still need a screen-by-screen visual migration from legacy local styles to central semantic tokens; the current batch changes only the app-level navigation shell. Supplier module Activities still need shared header/drawer consistency and screen-level palette cleanup. Own Business feature pages also need the same screen-by-screen palette migration. Existing screens should be refactored incrementally without changing their domain workflows or inventing financial policy.
- **Blockers / approvals:** No business policy was invented. No Supabase schema, RLS, RPC, Edge Function or live data was changed.
- **Next agent task:** Begin a focused visual migration of the Reseller dashboard view and its screen components to the central semantic design tokens. Inspect the existing Reseller dashboard view/controller and token usage first; replace hard-coded, inconsistent colors, gradients, decorative effects and typography with the Blueprint token system while preserving data loading, calculations, states, actions and repository contracts. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification, or runtime operation was run, as required by CODE ONLY policy.

## 15. Reseller Dashboard visual foundation migration

- **Updated at:** 2026-12-31 02:18 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Reseller Business dashboard presentation
- **Blueprint alignment:** Sections 3.3, 36.1, 36.5–36.20. Dashboard remains the Reseller app landing surface and uses central semantic design tokens.
- **Implemented in this batch:**
  - Replaced hard-coded white dashboard cards and message panels with token-backed surface, border, canvas, text and Reseller accent roles.
  - Removed default platform Button styling from the refresh action and replaced it with a token-backed, 48dp-minimum action surface.
  - Reworked metric cards with consistent card radius, border, spacing, elevation and Reseller accent typography.
  - Grouped policy configuration into a clear token-backed summary card without changing configuration values or fail-closed wording.
  - Added a visible retry action in the dashboard error state, retaining the existing reload callback.
  - Preserved the existing six source-backed dashboard metrics, loading/error/content/empty-fallback behavior, controller, repository and data contract. No dashboard formula or business policy was changed.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/dashboard/presentation/ResellerDashboardView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Dashboard visual migration: `a7ecac96e931c39fe247ee13dc8d4a5569e2e308`
  - Progress handoff: pending
- **Remaining work:** Reseller catalogue, profile, eligibility, policy, orders and settlement screens still need individual token migration. This batch only migrates the Reseller dashboard presentation. Supplier feature Activities and Own Business feature pages still have separate legacy visual cleanup work.
- **Blockers / approvals:** None for this visual-only change. No percentage, margin, payout, delivery or settlement rule was introduced. No Supabase schema, RLS, RPC, Edge Function or live data was changed.
- **Next agent task:** Migrate the Reseller Catalogue screen presentation to the central semantic design tokens. Inspect its view and any directly composed local components; replace hard-coded colors, default button styling, gradients and inconsistent spacing with palette/layout tokens while preserving source sync, save/publish actions, pagination, source snapshots, loading/empty/error states and repository contracts. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification, or runtime operation was run, as required by CODE ONLY policy.


## 16. Reseller Catalogue visual migration

- **Updated at:** 2026-12-31 02:35 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Reseller Business catalogue presentation
- **Blueprint alignment:** Sections 3.3, 36.4–36.5 and 36.14–36.20. Reseller catalogue remains owned by the Reseller application and uses the central semantic design system.
- **Implemented in this batch:**
  - Reworked the Reseller Catalogue screen hierarchy with a clear page title, explanatory context, status surface, search, source selection, source snapshot/configuration form and saved-product cards.
  - Replaced hard-coded white/dark-grey styling and default platform Buttons with central light-palette semantic roles, Reseller accent, status colors, border/surface tokens, spacing/radius tokens and custom 48dp-minimum action surfaces.
  - Applied consistent field backgrounds, typography, card surfaces, publication status treatment and empty-search/empty-catalogue messaging.
  - Preserved source business selection, immutable source identity/detail/base-price behavior while editing, markup/delivery override controls, publication toggle, source updated-at and source snapshot payload, save callback, source sync callback, reload callback and client-side search behavior.
  - Added presentation-level action lock while the existing state reports loading or saving; no controller or repository contract was changed.
  - Existing catalogue state/controller/repository currently expose a full loaded product list and client-side search, but no pagination cursor/page contract. Pagination was not fabricated or introduced as part of a visual-only migration.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/catalogue/presentation/ResellerCatalogueView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Catalogue presentation: `b149ce67b7e89653da4498e4985e07ea623d7da2`
  - Progress handoff: pending
- **Remaining work:** Reseller profiles, product eligibility, policy/settings, orders and settlement still require screen-by-screen visual migration. The catalogue screen has no pagination contract in its current controller/repository; pagination needs a separately specified data contract before implementation. Supplier feature screens and Own Business feature screens also retain legacy visual areas.
- **Screen/action traceability:** Search filters the loaded list; source selector selects the source business for a new record and becomes immutable for an existing record; save delegates the current form plus source snapshot to the existing save action; clear resets the form; sync delegates to the existing source-sync action; refresh delegates to reload; each saved-product edit action loads that record into the existing editable fields. Existing controller validation and backend authorization remain authoritative.
- **Blockers / approvals:** No pricing, delivery, margin, payout or publication policy was invented. No Supabase schema, RLS, RPC, Edge Function or live data was changed.
- **Next agent task:** Migrate the Reseller Profiles screen presentation to central semantic design tokens. Preserve profile ownership, permissions, create/update lifecycle, status handling, repository contracts and all existing business rules. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification or runtime operation was run, as required by CODE ONLY policy.


## 17. Reseller Profiles visual migration

- **Updated at:** 2026-12-31 02:52 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Reseller Business profile management presentation
- **Blueprint alignment:** Sections 3.3, 36.2, 36.4–36.5 and 36.14–36.20. Profile management remains within the Reseller Business boundary and follows the central semantic design system.
- **Implemented in this batch:**
  - Rebuilt the profile screen visual hierarchy around page context, profile form, approval status, explicit save/clear/refresh actions, searchable profile list and profile detail cards.
  - Replaced hard-coded colors, white card backgrounds and default platform Buttons with central palette/status/layout tokens, semantic surfaces, border/radius/spacing tokens and custom 48dp-minimum action surfaces.
  - Improved field readability, multi-line address/admin-note inputs, status text hierarchy, empty/search result states and status-history presentation.
  - Replaced the cramped four-button horizontal status-action row with two rows of individually labeled status actions. Every status transition still requires explicit confirmation.
  - Added state-driven action disabling while the existing controller reports loading or saving.
  - Preserved profile search, edit-to-form behavior, create/update save callback, status spinner values, markup and Auth User UUID fields, status history, status-change callback, and existing controller/repository contracts.
  - Kept profile business name and website as read-only displayed profile details because the current save contract does not accept those fields; did not invent write behavior for them.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/profiles/presentation/ResellerProfileView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Profile presentation: `41cf0817d90b857f38528c15dff86f7e49df5a90`
  - Progress handoff: pending
- **Remaining work:** Reseller product eligibility, policy/settings, orders and settlement still need screen-by-screen semantic token migration. Profile create/update contract currently omits business name and website URL, so this visual batch intentionally did not add editable controls for them. Supplier and Own Business feature screens still retain legacy visual areas.
- **Screen/action traceability:** Save delegates all existing editable fields to the existing save action; clear resets the form; refresh reloads profiles; search filters the loaded profiles; tapping a profile loads its existing editable fields; each Approve/Activate/Suspend/Reject action opens a confirmation dialog before invoking the existing status callback. Server-side authorization and controller validation remain authoritative.
- **Blockers / approvals:** No profile approval policy, markup rule, role permission, or account-linking behavior was invented. No Supabase schema, RLS, RPC, Edge Function or live data was changed.
- **Next agent task:** Migrate the Reseller Product Eligibility screen presentation to central semantic design tokens. Preserve eligibility assignment scope, per-reseller product decisions, source references, permissions, save/reconciliation behavior, loading/error/empty states and repository contracts. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification or runtime operation was run, as required by CODE ONLY policy.


## 18. Reseller feature permission boundary correction

- **Updated at:** 2026-12-31 03:18 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Reseller navigation authorization alignment
- **Blueprint alignment:** Sections 36.1, 36.3, 36.5, 36.6 and 36.8. Reseller drawer visibility and destination entry now both consult the existing action-level access policy.
- **Implemented in this batch:**
  - Split Reseller drawer navigation into permission-scoped groups instead of exposing all operational destinations unconditionally.
  - Catalogue and product eligibility entries require the existing `MANAGE_PRODUCTS` action.
  - Reseller profile entry requires the existing `MANAGE_USERS` action.
  - Policy/settings entry requires the existing `MANAGE_SETTINGS` action.
  - Reseller order entry requires the existing `MANAGE_ORDERS` action.
  - Settlement remains gated by `MANAGE_FINANCE`.
  - Added matching destination-entry guards inside the corresponding private screen navigation methods, so hiding a drawer item is not the only client-side boundary.
  - Preserved existing Reseller controllers, repositories, state, workflow callbacks, and financial evidence handling. No role grants or backend authorization policy were changed.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Reseller permission boundary correction: `5cabbc4d47b716e663fe2f076760a3fcc3a8f196`
  - Progress handoff: this commit
- **Remaining work / blockers:**
  - Parent Launcher currently uses `MANAGE_SETTINGS` as a proxy for Reseller app access, while the existing `ACCESS_RESELLER` action is explicitly denied by the current client policy. The backend entitlement/RLS contract for Reseller app entry must be inspected before changing this mapping; no access grant was invented.
  - Parent launcher and Reseller header still need consolidation to the complete Section 36.2 header contract.
  - Central design tokens still lack the complete typography, responsive breakpoint, elevation/layering, density and accessibility token contracts from Sections 36.9–36.15.
  - Own and Supplier feature-level permission mapping and legacy visual migration remain outstanding.
- **Screen/action traceability:** Each Reseller drawer destination now has an existing action-level permission gate; settlement remains finance-gated. Dashboard, app switch and sign-out remain separate shell actions. Server-side authorization remains authoritative.
- **Next agent task:** Inspect the existing backend entitlement/RLS contract relevant to Parent Launcher app access and map each app entry to an existing authoritative permission/entitlement without granting new access. If no explicit Reseller entitlement exists, leave the mapping blocked and document the required policy instead of reusing an unrelated permission. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification or runtime operation was run, as required by CODE ONLY policy.

## 19. Shared design-token contract completion

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Shared visual foundation / semantic design tokens
- **Blueprint alignment:** Sections 36.9–36.15.
- **Implemented in this batch:**
  - Extended the existing central token object with a shared typography scale covering display, headline, title, body, label, caption and numeric/data roles. Font sizes are SP values and system scaling remains authoritative.
  - Added centralized component/shell size tokens for controls, inputs, app bar, compact drawer, content max-width and responsive page gutters.
  - Added semantic shape, border-width and six-level elevation scales.
  - Added disabled/subtle/selected/scrim opacity tokens and logical base/sticky/menu/scrim/modal/toast layer levels.
  - Added the Blueprint's Compact (<600dp), Medium (600–839dp) and Expanded (>=840dp) width boundaries.
  - Added comfortable/compact density identifiers while retaining a 48dp minimum interactive target.
  - Kept the change additive: existing palette, spacing, status, chart, motion values and all current call sites remain unchanged.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/core/design/AdminDesignTokens.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHA:** a5ee1b197d7ab2b366ed0b1191a7bd1f75f7105c
- **Remaining work:**
  - These new tokens are a foundation, not proof that every screen consumes them. Existing screens still contain local typography/dimension/elevation values and require controlled migration.
  - Bangla font asset/licensing and actual glyph rendering remain unresolved at implementation level; no unlicensed font was added.
  - Shared header/drawer and navigation metadata registry are not yet consolidated.
  - Parent Launcher Reseller access remains blocked pending an explicit backend entitlement contract. Existing inspected migrations define Admin/Staff identity and role-based admin operations but no app-specific Reseller entitlement. The client `ACCESS_RESELLER` denial must not be bypassed by reusing `MANAGE_SETTINGS`.
- **Screen/action traceability:** Token foundation only; no feature screen/action contract or runtime behavior changed.
- **Blockers / approvals:** No role grant, entitlement, business policy, Supabase schema, RLS, RPC or Edge Function was changed.
- **Next agent task:** Establish the shared app-shell header and route metadata contract across Parent, Own, Supplier and Reseller using the existing Activity/View architecture, without merging their navigation trees or changing app entitlement. Keep the Reseller Parent Launcher entry fail-closed until a server-authoritative entitlement exists.
- **Validation note:** No build, test, compile, lint, audit, verification or runtime operation was run, as required by CODE ONLY policy.



## 20. Shared App Header, Route Metadata ও Reseller entitlement fail-closed correction

- **Updated at:** 2026-12-31 01:54 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Product foundation / Shared app-shell navigation contract
- **Blueprint alignment:** Sections 3, 4, 36.1–36.3, 36.8–36.15 এবং feature independence requirements।
- **Implemented in this batch:**
  - Added a presentation-only shared business app header component with app identity, current page title, semantic accent, custom drawn hamburger glyph, accessible content description এবং 48dp minimum touch target।
  - Adopted the shared header in Parent Admin Launcher, Own Business, Supplier Business এবং Reseller Business. Each shell retains its own drawer callback and app-specific identity/accent; navigation trees and business state remain independent.
  - Added a typed central route metadata registry with stable route IDs/version, parent group, owning app, feature/screen IDs, title resource key, icon token, ordering, required action permissions, ALL/ANY permission matching, destination type/target, deep-link policy, analytics/audit event IDs, availability and disabled reason.
  - Registered current Own, Supplier and Reseller shell/module routes based on existing Activity destinations and in-Activity full-page destinations. This registry is metadata foundation only; it does not grant permissions or replace existing server-side authorization.
  - Reseller app-entry route is explicitly marked POLICY_BLOCKED and requires ACCESS_RESELLER. Parent Launcher now checks ACCESS_RESELLER rather than reusing MANAGE_SETTINGS, and ResellerBusinessActivity independently applies the same explicit gate. Current client policy denies ACCESS_RESELLER, so Reseller app entry remains unavailable until a server-authoritative entitlement contract is implemented. No permission grant was added.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/core/navigation/BusinessAppHeader.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Shared header component: 83ae66e118294241485189c88ee9b1648bf44d6b
  - Route metadata registry: 67edf4ae7ee5b8121e58d8cf2b8de1036cb5f8e8
  - Own Business shared header: d7635d287c6660806ed1b01a70518e82f8a40293
  - Supplier Business shared header: fd59533bd3d845ff6254548ef8bdf0c24fab3e64
  - Reseller Business shared header: fe12b25f05776ecceaa8200dc709c8ca9959bab0
  - Parent Admin shared header: 2b7a6eded20d39069364f0201cdbb27a0f447536
  - Shared header density-aware border correction: 676686296d70f08370def1be691da220db4092ef
  - Parent Reseller entitlement fail-closed: a2b5e8af19b699adbc7d4919aa1b8ab8d6ae7c3c
  - Reseller Activity explicit entitlement gate: 2d65faa9dc49d219a572f0f38b5901a2039fd03e
  - Progress handoff: pending
- **Remaining work:**
  - Route registry is not yet consumed as the runtime navigation source. Existing drawer entries and Activity navigation remain authoritative until a controlled migration maps every current action to registry metadata.
  - Parent app menu and business headers now share the visual header primitive, but header contextual actions, route-aware title updates, responsive medium/expanded shell behavior, safe-inset handling and focus traversal need follow-up.
  - Parent launcher app access for Own/Supplier still follows the existing inspected action predicates; Supplier app entry uses ANY matching for product/order actions. No backend permission policy was changed.
  - Reseller app entry is intentionally blocked because ACCESS_RESELLER has no approved server entitlement mapping. Required next input is a backend-authoritative entitlement/RLS/RPC contract and matching client principal projection/policy.
  - Existing feature pages still need incremental header/context and central token migration; this batch does not claim all screens comply with Section 36.
- **Screen/action traceability:** Shared header hamburger action delegates to each app's existing drawer method. Parent menu delegates to existing parent admin menu. Route metadata records stable route/action IDs and required permissions, but runtime registry dispatch and analytics/audit emission are not yet wired.
- **Blockers / approvals:** No business or financial policy was invented. No Supabase schema, RLS, RPC, Edge Function, live data, role grant or entitlement grant was changed.
- **Next agent task:** Migrate the existing Parent/Own/Supplier/Reseller drawer item definitions to consume AdminRouteRegistry metadata for stable route identity, ownership, permission and availability, while preserving each app's separate navigation tree and current full-page destinations. Do not wire any blocked Reseller route as available. Do not run build/test/check/audit/verification.
- **Validation note:** No build, test, compile, lint, audit, verification or runtime operation was run, as required by CODE ONLY policy.


## 21. Development Agent পূর্ণ autonomy এবং Reseller app-entry access policy

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E02 Identity & access foundation; Agent governance; Reseller app entry
- **User authorization:** ব্যবহারকারী development agent-দের project roadmap/Blueprint অনুসারে feature, architecture, UI/UX, business/operational policy, permission matrix ও implementation নিজের সিদ্ধান্তে তৈরি/সংশোধনের পূর্ণ অধিকার দিয়েছেন। কোনো স্বাভাবিক development task ব্যবহারকারীর আলাদা approval/confirmation-এর অপেক্ষায় রাখা যাবে না।
- **Implemented in this batch:**
  - PROJECT_GUIDE Section 7 পুনর্লিখে Development Agent-এর full project-level autonomy, policy-design authority এবং no-approval-wait rule যোগ করা হয়েছে।
  - Master Blueprint-এ নতুন Section 39 যোগ করা হয়েছে: agent decision authority, policy creation method, assumption documentation, permission implementation authority, no approval wait এবং runtime AI governance separation।
  - Reseller app-entry-এর client access policy নির্ধারণ করা হয়েছে: authenticated AdminAccount-এর `isBlocked == false` হলে `ACCESS_RESELLER` অনুমোদিত। Blocked/unknown AdminAccount deny হবে। বর্তমান staff role-গুলোর জন্য `ACCESS_RESELLER` deny থাকবে; staff entitlement mapping আলাদা server-backed permission না পাওয়া পর্যন্ত কোনো role grant অনুমান করা হয়নি।
  - AdminRouteRegistry-তে Reseller dashboard route আর POLICY_BLOCKED নয়; route এখন AVAILABLE এবং explicit ACCESS_RESELLER permission gate-এর অধীন।
  - Feature-level Reseller drawer ও destination permission guards অপরিবর্তিত; app-entry permission মানেই সব Reseller feature-এ প্রবেশাধিকার নয়।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/core/security/AdminAccessPolicy.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `PROJECT_GUIDE.md`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Reseller AdminAccount app-entry policy: `00af96aec771e8d5d67a353eddaa2a288d7ddbf0`
  - Reseller route availability: `1f232c15ef00fc9b3939bf62b0cf90006a335db7`
  - Development agent autonomy guide: `8074cce6261a1c264d508a417516f6420aa78185`
  - Master Blueprint autonomy section: `d8a1fd1a2e63d70037a48e991c47582f306c1403`
  - Progress handoff: pending
- **Server authorization boundary:** এই batch-এ Android client policy ও route metadata পরিবর্তিত হয়েছে। Supabase RLS/RPC/Edge Function policy বা live backend permission grant পরিবর্তন করা হয়নি; Android client gate server authorization-এর বিকল্প নয়। Backend policy source/contract এই repository inspection-এ পাওয়া যায়নি, তাই backend grant হয়েছে এমন দাবি করা হচ্ছে না। পরবর্তী implementation-এ উপলব্ধ Supabase backend contract অনুসারে একই AdminAccount entitlement server-side enforce করতে হবে।
- **Screen/action traceability:** Parent Launcher → Reseller app-entry এখন ACCESS_RESELLER action দিয়ে gate হয়। Reseller Activity নিজেও একই policy check করে। Reseller-এর ভেতরে catalogue/eligibility, profiles, policy/settings, orders ও settlement তাদের নিজস্ব feature permission guard বজায় রাখে।
- **Remaining work:**
  - Supabase server-side authorization-এ verified, unblocked AdminAccount-এর Reseller app-entry enforce করা এবং client/backend predicate সামঞ্জস্য করা।
  - Staff-এর Reseller access দরকার হলে explicit sector-scoped entitlement model implement করতে হবে; বর্তমান role-গুলোকে স্বয়ংক্রিয়ভাবে grant করা হয়নি।
  - Parent/Own/Supplier/Reseller drawer item definitions-কে AdminRouteRegistry metadata থেকে চালানো; আলাদা navigation tree অক্ষুণ্ণ রাখতে হবে।
- **Next agent task:** AdminRouteRegistry metadata ব্যবহার করে Parent, Own, Supplier ও Reseller drawer item mapping migrate করা। প্রতিটি drawer route-এর owner, stable route ID, permission ও availability registry থেকে resolve করতে হবে; app-specific navigation ও feature-level guards অক্ষুণ্ণ রাখতে হবে।
- **Validation note:** কোনো build, test, compile, lint, audit, verification বা runtime operation চালানো হয়নি। Status CODE_WRITTEN_NOT_TESTED।


## 22. AdminRouteRegistry-driven Parent ও Business Drawer Navigation

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Design/navigation foundation; E02 Identity & access; Section 36.3 navigation metadata
- **Implemented:**
  - `AdminRouteRegistry` এখন route ID + owning app + availability + ALL/ANY permission metadata মিলিয়ে `canOpen(routeId, owner, principal)` resolve করে। Unknown route, owner mismatch, unavailable route এবং permission mismatch fail-closed।
  - Route metadata-তে Own, Supplier ও Reseller dashboard home এবং প্রতিটি app-এর app-switcher/sign-out action যুক্ত হয়েছে। Utility action deep-link disabled।
  - Parent Launcher-এর Own/Supplier/Reseller app-entry visibility এখন registry route permission metadata থেকে নির্ধারিত; Supplier-এর ANY permission semantics এবং Own-এর ALL permission semantics registry-তেই থাকে।
  - Own Business drawer-এর Dashboard, Products, Inventory, Purchases, Orders, Customers, Finance, App Switcher ও Sign Out stable route ID ব্যবহার করে। Drawer item render হওয়ার সময় owner ও route permission পুনরায় resolve হয়।
  - Supplier Business dashboard module cards ও drawer entries route registry থেকে gate হয়। Supplier profile/catalogue, orders ও finance পৃথক route metadata ব্যবহার করে।
  - Reseller Business drawer-এর dashboard, catalogue, eligibility, profiles, policy/settings, orders, settlement, app switcher ও sign out registry-backed route ID ব্যবহার করে। Existing feature-level destination permission checks অপরিবর্তিত।
  - Three business navigation tree ও business-specific callbacks আলাদা রাখা হয়েছে; shared registry শুধু route metadata/access resolution দেয়, feature state বা repository ownership নেয় না।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Route registry + route resolver: `f54697831366a82f75265c2bb91a650de01670fe`
  - Parent Launcher registry integration: `e7206daa37eeaa18fe7c781e3f427e0f360359c6`
  - Own Business drawer integration: `4b7cd6898b28d424c468172c277419735df4874a`
  - Supplier Business initial integration: `180b15bf57317188323e701983c3702bfdfbcd03`
  - Reseller Business drawer integration: `b7192a81efa3a9525ff8a1b07f9c12e3052edb60`
  - Supplier drawer group gating refinement: `918dd456a17ac615646b5a6cdd2de34505eabee9`
  - Progress handoff: pending
- **Preserved:** Existing Activity destinations, navigation callbacks, per-feature guards, repositories/controllers, dashboard-first app shells, and Own/Supplier/Reseller isolation.
- **Not implemented in this batch:** Runtime route analytics/audit event dispatch, localized title-resource resolution, route deep-link dispatcher, parent admin utility route catalog, and server-side entitlement enforcement. Metadata fields remain declarative until those integrations are implemented.
- **Next task:** Continue Section 36.3/36.4 by consolidating route destination resolution and full-page screen contracts for the current registered routes. Preserve Activity/in-Activity ownership and do not create duplicate navigation stacks. Then continue visual and accessibility migration for remaining legacy feature pages.
- **Validation note:** No build, test, compile, lint, audit, verification, database or runtime operation was run. Status CODE_WRITTEN_NOT_TESTED.


## 23. Authorized Destination Resolution ও Full-page Screen Contract Foundation

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Navigation architecture; Blueprint Sections 36.3–36.4
- **Implemented:**
  - Added separate `AdminScreenContractRegistry`; navigation metadata এবং screen responsibility contract আলাদা রাখা হয়েছে।
  - বর্তমানে নিবন্ধিত Own, Supplier ও Reseller dashboard/module route-এর জন্য 18টি full-page screen contract যুক্ত হয়েছে।
  - প্রতিটি contract-এ stable route/screen/feature identity, owning app, purpose, primary task, entry point, exit/back behavior, header mode, component responsibility, data owner, required UI states, route-entry analytics/audit identity, accessibility ও responsive requirements সংরক্ষিত।
  - Unknown field-level data schema ও feature-specific action details বানিয়ে লেখা হয়নি; সেগুলো সংশ্লিষ্ট feature Activity/controller/repository-এর ownership-এ রাখা হয়েছে।
  - `AdminRouteRegistry.Destination` typed destination result যুক্ত হয়েছে: Activity, in-Activity page, record detail, approved external handoff, app switcher এবং session action।
  - `authorizedDestination(routeId, owner, principal)` route availability, owner ও permission resolve হওয়ার পর typed destination দেয়; unknown/malformed in-Activity destination fail-closed।
  - `screenContract(routeId, owner, principal)` কেবল authorized route-এর contract দেয় এবং owner/feature/screen identity route metadata-র সঙ্গে মিলিয়ে নেয়।
  - Dashboard screen contracts এখন app-owned dashboard route ID-তে যুক্ত; Parent Launcher-এর app-entry route-কে ভুল করে feature page contract হিসেবে দেখানো হয়নি।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt` (new)
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Screen contract registry: `1b76ae67a48f06b83be441f966fbc0b82e88d24a`
  - Authorized destination + contract resolver: `1fd0785a121a5ebb7805a63aafca98ad76da8ab8`
  - Dashboard contract route identity alignment: `18c5ad466c6f3d50311533107aaf767f5494fc2d`
  - Progress handoff: pending
- **Runtime integration boundary:** Typed destination ও screen contract resolver এখন metadata/API foundation। Existing Activities এবং in-Activity callbacks এখনো তাদের বর্তমান navigation dispatch চালায়; এই batch-এ reflection-based Activity launch, duplicate back stack, global dispatcher বা feature-state sharing যোগ করা হয়নি।
- **Remaining work:**
  - Parent Admin utility routes-এর জন্য পৃথক Parent-owned screen contracts এবং route metadata তৈরি করা।
  - Existing destination screens-এ route contract থেকে page title/header context এবং contextual action binding ধাপে ধাপে যুক্ত করা।
  - প্রতিটি feature screen-এর প্রকৃত field validation, pagination/filter/sort, action confirmation/result/error ও data query contract সংশ্লিষ্ট feature source থেকে পূর্ণ করা।
  - Runtime analytics/audit event dispatch এবং approved deep-link handling পরে server authorization ও event contract-এর সঙ্গে সংযুক্ত করা।
  - Compact/Medium/Expanded adaptive layout, safe inset ও keyboard/TalkBack focus behavior feature-by-feature বাস্তবায়ন চলবে।
- **Next agent task:** Parent Admin menu-এর বর্তমান destinations (People & Permissions, Activity & Alerts, Global Overview, Profile, Sign Out) inspect করে কেবল বাস্তবে বিদ্যমান destinations-এর Parent-owned route metadata ও screen contracts যোগ করা। Existing permission checks বজায় রাখতে হবে; অনুমোদনহীন নতুন admin action বা business feature বানানো যাবে না।
- **Validation note:** কোনো build, test, compile, lint, audit, verification, database বা runtime operation চালানো হয়নি। Status CODE_WRITTEN_NOT_TESTED।


## 24. Parent Admin Route Completion ও তিন Business App Contract Enforcement

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Navigation architecture; Parent Admin shell; Blueprint Sections 36.3–36.4
- **Batch scope:** আগের handoff-এর Parent Admin destinations একসঙ্গে সম্পন্ন করা হয়েছে এবং typed destination/screen contract resolver তিনটি Business App shell-এ যুক্ত হয়েছে।
- **Implemented:**
  - Parent Admin-এর জন্য পৃথক PARENT owner-এর 6টি route যুক্ত হয়েছে: Parent Dashboard, People & Permissions, Activity & Alerts, Global Overview, Profile এবং Sign Out।
  - People & Permissions route MANAGE_STAFF, Activity & Alerts VIEW_ACTIVITY, Global Overview MANAGE_STAFF দিয়ে gate হয়। Profile ও Sign Out authenticated principal ছাড়া resolve হয় না।
  - Parent route-এর জন্য 6টি পৃথক screen contract যুক্ত হয়েছে; Parent route-গুলো Own/Supplier/Reseller feature owner-এর সঙ্গে মেশানো হয়নি।
  - Parent hamburger menu এখন hard-coded permission branching-এর বদলে Parent route registry থেকে menu availability resolve করে।
  - Parent destination execution typed resolver-এর মাধ্যমে হয়; Activity destination explicit class mapping দিয়ে launch হয়, profile route Parent Activity-র full-page profile view-তে যায়, sign-out session coordinator ব্যবহার করে।
  - Parent profile page-এর Back behavior profile থেকে Parent launcher-এ ফেরে; Parent launcher-এ Back চাপলে Activity-র স্বাভাবিক Back behavior বজায় থাকে।
  - Own, Supplier ও Reseller-এর routeAllowed() এখন শুধু permission boolean নয়; route lookup, owner-bound authorized destination এবং page route-এর matching screen contract resolve করে। Unknown route/contract mismatch fail-closed।
  - Supplier dashboard-এর Supplier Profile ও Supplier Catalogue card এখন পৃথক permission route দিয়ে gate হয়। আগে যেকোনো একটির permission থাকলে দুইটি card-ই দেখা যেত; সেটি সংশোধন হয়েছে।
  - Three business app-এর drawer navigation tree, feature callbacks, Activity ownership ও feature-level permission guards অপরিবর্তিত রাখা হয়েছে।
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Parent route metadata: 997fc1551b3328948fc7e486e187b8097a5fef21
  - Parent screen contracts: 71af3890c18dd04ca094d7d3a5abf2dd1069aa7f
  - Parent menu typed route integration: 046961b4f0379745025a46f223c14b30f5a730a6
  - Own route + contract enforcement: 2a88e1de3648cd5013431c90c94bbc73e11ff485
  - Supplier route + contract enforcement: ff1b5e5403750af91e28b04a6f727092a1dedba5
  - Reseller route + contract enforcement: 9183def6d0561d04237c34a9e3d566f60d82301b
  - Parent profile Back behavior: bf3dd781be03444a1b6eb955d587a06ddc7a02aa
  - Supplier dashboard per-route card gate: 82299be9609ea36e103ad809dcb83ec875efa65a
  - Progress handoff: pending
- **Contract coverage:** Parent + Own + Supplier + Reseller-এর 25টি বর্তমান primary screen route-এর contract আছে। Utility route (app switcher/sign-out) screen page নয়; সেগুলো action destination হিসেবে থাকে।
- **Remaining work:**
  - Parent global overview, people management ও activity screens-এর internal content/header/action contract source অনুযায়ী পূর্ণ করা।
  - Feature screen-এ route context/title ও action IDs runtime-এ ব্যবহার করা; event dispatch এখনো বাস্তব analytics/audit sink-এ wired নয়।
  - Route destination resolver থেকে navigation dispatch একক করা; existing Activity start এবং in-Activity content callback-গুলো ধাপে ধাপে migrate করতে হবে, duplicate back stack তৈরি করা যাবে না।
  - Parent/Business feature screens-এর visual refresh, accessibility, responsive layouts ও state handling অব্যাহত রাখা।
  - Supabase RLS/RPC/Edge Function authorization আলাদা backend task; Android client route guard server authorization-এর বিকল্প নয়।
- **Next agent task:** Legacy feature screen UI migration-এ বড় coherent batch নাও: প্রথমে Supplier legacy screens (SupplierManagementActivity, SupplierCatalogActivity, SupplierOrdersActivity, SupplierFinanceActivity) এবং Parent People/Activity/Global Overview-এর existing UI inspect করে central design tokens, full-page header, responsive spacing, 48dp controls ও state presentation-এ migrate করো। Existing repository/controller/business logic এবং feature permission guard অক্ষুণ্ণ রাখবে।
- **Validation note:** কোনো build, test, compile, lint, audit, verification, database বা runtime operation চালানো হয়নি। Status CODE_WRITTEN_NOT_TESTED।


## 25. Parent ও Supplier Legacy Screen Shell Migration

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E01 Design system/navigation; Parent Admin + Supplier Business screen shell
- **Implemented:**
  - Supplier feature Activity-গুলোর জন্য shared Supplier-owned navigation component SupplierBusinessNavigation যোগ হয়েছে। এতে Supplier Dashboard, Profiles, Catalogue, Orders, Finance, Parent App Switcher ও Sign Out route metadata এবং current principal permission দিয়ে gate হয়।
  - SupplierManagementActivity, SupplierCatalogActivity, SupplierOrdersActivity ও SupplierFinanceActivity-তে পুরোনো brand strip/title header বাদ দিয়ে shared BusinessAppHeader যুক্ত হয়েছে; header menu থেকে Supplier app-এর route-aware navigation পাওয়া যায়।
  - Supplier Management-এর overview, report/export এবং feature actions নিজস্ব screen-এর মধ্যে রাখা হয়েছে; repository/controller, catalogue sync, order queue, finance ledger ও export workflow পরিবর্তন করা হয়নি।
  - Parent feature Activity-গুলোর জন্য ParentAdminNavigation component যুক্ত হয়েছে। People & Permissions, Activity & Alerts, Global Overview, Profile ও Sign Out route metadata থেকে resolve হয়।
  - BusinessSectorActivity এখন Parent feature screen থেকে Profile route handoff গ্রহণ করতে পারে; CLEAR_TOP/SINGLE_TOP route handoff-এর মাধ্যমে একই Parent Activity profile destination খুলতে পারে।
  - PeopleManagementActivity, AdminActivityActivity ও GlobalOverviewActivity shared Parent Admin header/menu ব্যবহার করছে।
  - GlobalOverviewActivity-এর তিন Business App entry এখন পৃথক Parent app-entry route permission দিয়ে gate হয়। Parent-level MANAGE_STAFF থাকা মানেই Own/Supplier/Reseller app access ধরে নেওয়া হয় না।
  - Parent/Supplier feature screen-এর পুরোনো data repositories, controllers, pagination, filters, export, read-only restrictions এবং feature permission guards অক্ষুণ্ণ রাখা হয়েছে।
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/SupplierBusinessNavigation.kt (new)
  - app/src/main/java/com/mmbazaar/admin/ParentAdminNavigation.kt (new)
  - app/src/main/java/com/mmbazaar/admin/SupplierManagementActivity.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierCatalogActivity.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierOrdersActivity.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierFinanceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/PeopleManagementActivity.kt
  - app/src/main/java/com/mmbazaar/admin/AdminActivityActivity.kt
  - app/src/main/java/com/mmbazaar/admin/GlobalOverviewActivity.kt
  - app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Supplier navigation component: 95d02e2f7959cf869c01b1242d81fda70fa55d51
  - Supplier Management header migration: 8e46362d2bec089da591fa3fb48beb278c77f5b6
  - Supplier Catalogue header migration: dc29952918bc13d74cbca39e24978bd81abca751
  - Supplier Orders header migration: 5fae532daec547fb96870abe09745d4dce52c0e5
  - Supplier Finance header migration: 82bc78b2b7faacd3149c419724887744b78ad65c
  - Parent navigation component: fb78f8c600000d49230139fe1ef17c82bb40de02
  - Parent route handoff: 2558c49745624f2a6fa5fe17fdf82e846746646e
  - People Management header migration: c48d41b4409e73f59eeb8c8c21d4f6d2ded67218
  - Activity header migration: 33badaae05f0fabc32fc30582903451bbdd82ac9
  - Global Overview header migration: 0990e4de863e2da092660f96dde88a06fe890260
  - Global Overview app-entry permission fix: fd0a11d01860320bfd5e05bb415e91dcd206e813
  - Progress handoff: pending
- **Remaining work:**
  - Supplier feature pages-এর content controls, form fields, filter groups, card/list density, empty/loading/error state এবং responsive behavior central tokens অনুযায়ী পূর্ণ migration বাকি।
  - Parent People/Activity/Global Overview content controls ও adaptive layouts-এর migration বাকি; এই batch-এ shell header/navigation একীভূত হয়েছে।
  - Own Business-এর legacy feature screens এবং Reseller-এর remaining feature content একই design/accessibility standard-এ migrate করতে হবে।
  - Runtime analytics/audit sink, server-side authorization ও route deep-link dispatch এখনো আলাদা implementation task।
- **Next agent task:** Own Business legacy operational feature pages এক coherent batch-এ migrate করো। Products, Inventory, Purchases, Orders, Customers ও Finance screen source দেখে central tokens/header/navigation, responsive list/filter layout এবং explicit loading/empty/error states-এ আনো। Existing Own repositories, financial calculations, business rules ও permission gates না বদলে শুধু প্রয়োজনীয় UI/navigation integration করো।
- **Validation note:** কোনো build, test, compile, lint, audit, verification, database বা runtime operation চালানো হয়নি। Status CODE_WRITTEN_NOT_TESTED।

## 26. Full Project Completion Directive ও পরবর্তী Agent-এর Master Handoff

- **Updated at:** 2026-12-31
- **Status:** IN_PROGRESS
- **Purpose:** শুধু আগের UI shell migration চালিয়ে যাওয়া নয়; Master Blueprint-এর সম্পূর্ণ product scope নতুন feature, নতুন backend এবং end-to-end workflow হিসেবে দ্রুত সম্পন্ন করা।
- **Authority:** এই handoff-এর execution rules PROJECT_GUIDE.md Section 14-এ বাধ্যতামূলক করা হয়েছে। Product requirement-এর একমাত্র source docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md; এই section Blueprint-এর scope কমায় না বা বদলায় না।

### 26.1 পরবর্তী এজেন্টের কাজের পদ্ধতি
1. প্রথমে Master Blueprint-এর feature/epic inventory ও সংশ্লিষ্ট backend/security/business contract পড়বে। Progress-এর আগের sections শুধু বর্তমান implementation context ও completed-code evidence বোঝার জন্য পড়বে।
2. পুরোনো source code নিয়ে অপ্রয়োজনীয় ঘাঁটাঘাঁটি করবে না। নির্দিষ্ট feature implement করতে যতটুকু দরকার, শুধু সেই Activity/UI entry point, repository/domain contract, schema/migration, RLS/RPC/Edge Function এবং permission path পড়বে।
3. পুরোনো code-এর UI/design/architecture-কে Blueprint-এর উপর কর্তৃত্ব দিতে পারবে না। Blueprint-compliant ও reusable code থাকলে ব্যবহার করবে; অনুপস্থিত feature/backend নতুন করে Blueprint অনুযায়ী তৈরি করবে; conflict থাকলে targeted replacement করবে।
4. broad legacy refactor, unrelated cleanup, পুরোনো color/layout preserve, cosmetic header/card polish এবং metadata-only work-এ সময় নষ্ট করবে না।
5. ছোট ছোট বিচ্ছিন্ন edit নয়। একই epic-এর schema + RLS + RPC/Edge Function + Android repository/use case + complete screen/actions + states + audit/event একত্রে একটি বড় coherent feature batch হিসেবে implement করবে, যতটুকু dependency ও tool limit বাস্তবে অনুমতি দেয়।
6. এক batch-এ অপ্রাসঙ্গিক business domain মেশাবে না। Own/Supplier/Reseller-এর data, ledger, workflow ও permission পৃথক রাখবে।
7. Placeholder, TODO, mock-only screen, dead button বা UI shell-কে completed feature হিসেবে report করবে না।
8. প্রতি meaningful batch শেষে code ও এই progress file update করে commit করবে; no build/test/check/audit/verification।

### 26.2 Full-project implementation scope
পরবর্তী এজেন্টকে Master Blueprint-এর সব section/feature শেষ করতে হবে, কেবল নিচের পরিচিত scope-এ সীমাবদ্ধ নয়:
- Parent Admin: staff/role/permission, activity/audit, alerts, global overview, parent settings, profile/session/security।
- Own Business: products/catalogue, category, inventory, purchase/procurement, orders, customers, delivery/collection, payments, ledger/finance, reports, business settings।
- Supplier Business: supplier profiles/onboarding, catalogue API/manual sync, supplier pricing/markup, order forwarding, delivery and collection handoff, supplier receivable/payable/settlement, reports, settings।
- Reseller Business: reseller profiles/onboarding, approved catalogue/feed, source provenance, own product/markup, eligibility/policy, orders, MM BAZAAR delivery/collection integration, reseller margin/settlement, reports, settings।
- Shared platform: auth/session, design tokens and adaptive UI, route dispatch/deep links, server-side authorization, Supabase schema/migrations/RLS/RPC/Edge Functions, Storage/Realtime/queues/schedules as required, audit/event/notification plumbing, localization/accessibility, resilient error/offline handling।
Blueprint-এ থাকা অন্য feature-ও বাধ্যতামূলক।

### 26.3 Backend-first / end-to-end requirement
- Android client permission check-কে server authorization হিসেবে ধরা যাবে না।
- প্রতিটি sensitive business mutation server-side enforce করতে হবে; RLS, transactional RPC বা Edge Function-এ owner/scope/permission validation, idempotency, concurrency এবং audit বিবেচনা করতে হবে।
- Money, stock, pricing snapshot, order lifecycle, supplier receivable/payable এবং reseller payable আলাদা transactional contract-এ বাস্তবায়ন করতে হবে।
- Provider credentials না থাকলে secure provider adapter/configuration contract তৈরি করবে; fake successful integration বা hard-coded secret নয়।
- নতুন backend object তৈরি করার আগে শুধু সংশ্লিষ্ট existing schema/API contract পড়বে যাতে duplicate table/RPC না হয়; এটি full legacy audit-এর অনুমতি নয়।

### 26.4 বর্তমান কাজের বাস্তব অবস্থান
- Section 25 পর্যন্ত documented work: foundation, central design/navigation metadata, Parent/Own/Supplier/Reseller app shells এবং কিছু screen header/navigation migration।
- এটি পূর্ণ feature completion নয়। Own operational screens, Supplier/Parent screen content, Reseller remaining features, full settings, backend authorization, transactional workflows, analytics/audit sink, deep-link dispatcher এবং Blueprint-এর অন্যান্য feature এখনো অসম্পূর্ণ বা আংশিক।
- আগের progress sections-এ কোনো feature UI shell/route contract হিসেবে লেখা থাকলে সেটিকে end-to-end complete ধরে নেওয়া যাবে না।
- বর্তমান execution restriction: কোনো build, test, compile, lint, static analysis, audit, verification, database/runtime check বা deployment verification চালানো যাবে না। Report status হবে CODE_WRITTEN_NOT_TESTED।

### 26.5 পরবর্তী agent-এর প্রথম execution batch
**প্রথমে Blueprint Gap-to-Implementation Matrix তৈরি করে একই session-এ প্রথম বড় backend/domain batch implement করবে।** শুধু matrix লিখে থামবে না।
- Blueprint-এর সব epic/feature-কে NOT_STARTED, PARTIAL, CODE_WRITTEN_NOT_TESTED, BLOCKED_EXTERNAL হিসেবে trace করবে।
- আগের progress report-এ PARTIAL বা শুধু shell/metadata হিসেবে থাকা feature-গুলোকে end-to-end gap হিসেবে ধরবে।
- প্রথম implementation batch হিসেবে core business transaction backend-এর অনুপস্থিত contractগুলোকে অগ্রাধিকার দেবে: Own order/stock/payment/ledger, Supplier order handoff/receivable-payable/settlement, Reseller order/margin/payable/settlement। Existing schema অনুযায়ী domain boundary আলাদা রাখবে; একসঙ্গে সবকিছু একটি generic ledger/order model-এ মিশাবে না।
- একই batch-এ যতগুলো পরস্পর-নির্ভর backend component বাস্তবসম্মতভাবে সম্পন্ন করা যায়, versioned migration + RLS + transactional RPC/Edge Function + typed Android data/domain integration + সংশ্লিষ্ট UI action contract পর্যন্ত নিয়ে যাবে। কোনো একটি স্তর না থাকলে partial status লিখবে।
- Backend transaction foundation-এর পরে বাকি feature-গুলো domain-wise বড় batch-এ শেষ করবে; পুরোনো screen cosmetic migration কেবল feature delivery-র প্রয়োজন হলে করবে।

### 26.6 Completion reporting
প্রতিটি batch-এ changed files, exact commit SHA, implemented contracts, unresolved assumptions/blockers এবং পরবর্তী batch লিখবে। Project শেষের রিপোর্টে Blueprint feature inventory অনুযায়ী implemented-but-not-tested, partial, not implemented এবং external blocker আলাদা থাকবে। No-test policy বহাল থাকায় code completion-কে tested release বা production readiness বলা যাবে না।

**Next task:** Blueprint-এর full gap-to-implementation matrix তৈরি করে প্রথম বড় backend/domain transaction batch শুরু করা। পুরোনো কোডের broad exploration নয়; প্রয়োজনীয় contract-focused inspection, Blueprint-first implementation, বড় coherent batch।


## 27. Own Business OMS stock reservation backend foundation

- **Updated at:** 2026-12-31 02:35 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E05 Warehouse & Inventory + E06 Independent Order Management; Own Business stock reservation lifecycle
- **Blueprint alignment:** OMS 8.10 (stock reservation/expiry/oversell control), 8.21 (order-stock traceability), inventory ledger and stock-changing acceptance criteria. Scope is Own Business only.
- **Implemented in this batch:**
  - Added an Own-scoped reservation ledger with one reservation row per canonical order item, expiry timestamp, actor attribution and constrained lifecycle states: active, released, consumed, expired.
  - Added append-only reservation event records for reserved/released/expired/consumed lifecycle transitions.
  - Added transactional reservation RPC with bounded TTL (5 minutes–24 hours), canonical Own order/item ownership checks, positive item-quantity checks, stable product-row locking and available-stock calculation that subtracts other active reservations before allocation.
  - Repeated reservation requests for an order with an active reservation return the existing reservation snapshot rather than allocating stock twice.
  - Added explicit release RPC with required reason and actor attribution.
  - Added consume RPC requiring both order and product management permissions. It locks Own product rows, deducts reserved quantities from Own on-hand stock and writes corresponding negative entries to the existing Own inventory adjustment ledger in the same transaction.
  - Exposed only authenticated PostgREST wrappers; private implementation functions are revoked from PUBLIC/anon/authenticated and grant is restricted to authenticated callers. Table RLS is enabled and direct client table access revoked.
  - Added no Supplier/Reseller references, shared stock table, pricing rule, payment rule or financial ledger mutation.
- **Changed files:**
  - `supabase/migrations/20261231010000_own_order_stock_reservation_lifecycle.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Migration: `4b314a57cbd1f3563a4462d7e7e32ff5f6ebce04`
  - SQL local-variable correction: `8ea93acd53f02ce85d513f86b0e60c9df0de872e`
  - Progress handoff: pending
- **Initial gap-to-implementation classification (based on current handoff and task-specific contracts, not a full repository audit):**
  - Parent identity/session and route shell: PARTIAL; route/shell work exists, server authorization and governance breadth remain.
  - Own Business catalogue, purchase and inventory ledger: PARTIAL; canonical Own products and purchase/adjustment ledger exist; reservation client workflow and broader warehouse functions remain.
  - Own Business OMS: PARTIAL; read-only canonical order projection exists; intake, reservation client actions, guarded lifecycle transitions, picking/packing, shipment/returns remain.
  - Own Business payment/COD/reconciliation and finance: PARTIAL; customer collection/expense/delivery ledger slices exist; payment allocation, reversal, COD and closing remain.
  - Supplier catalogue/order/finance: PARTIAL; profiles/catalogue/order/finance and commercial snapshots exist; full forwarding/collection/remittance lifecycle and policy-backed reconciliation remain.
  - Reseller catalogue/order/settlement: PARTIAL; isolated feeds, intake, collection verification, settlement/dispute and payout evidence slices exist; complete fulfilment integration and remaining policy-driven workflow remain.
  - Parent + three app Settings, notifications/tasks, integration governance, reports/analytics, CRM/support, returns/refunds, HR/workforce, marketing, documents, offline/resilience and Business Digital Twin: NOT_ASSESSED in this focused batch; require feature-scoped continuation before any completion claim.
- **Remaining work:**
  - Android Own Orders repository/controller/detail actions do not yet call the three new RPCs; no UI reservation action is wired in this batch.
  - Reservation status/read projection and operational queue visibility need a typed Own-only read contract.
  - The OMS still needs approved order intake, status state machine, pick/pack/dispatch, shipment tracking and cancellation/recovery contracts.
  - Reservation consumption is a distinct inventory mutation; it does not itself change order status or assert delivery/fulfilment completion.
  - No migration execution, build, test, compile, lint, audit, verification or runtime operation was performed.
- **Assumptions explicitly recorded:** Reservation TTL defaults to 30 minutes and can be supplied between 5 and 1440 minutes. Active reservations reduce available stock but do not change on-hand stock. Stock is consumed only by the explicit consume RPC. This batch deliberately does not infer order status transitions, refund eligibility, payment state, partial fulfilment or delivery policy.
- **Blockers / approvals:** None for the implemented reservation contract. Status-transition policy and partial/split fulfilment rules remain separate OMS work and must not be inferred from reservation status.
- **Next agent task:** Implement the Own Orders Android end-to-end reservation actions and reservation read projection: add typed reservation state/result contracts, authenticated RPC adapter methods, controller action/loading/error states, and full-page order detail actions for reserve, release and consume. Keep consume behind the existing product+order permission checks; preserve current order list read semantics and all three-business isolation. Do not run build/test/check/audit/verification.


## 28. Own Business OMS reservation Android integration

- **Updated at:** 2026-12-31 02:35 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Independent Order Management + E05 Inventory; Own Orders stock reservation actions
- **Implemented in this batch:**
  - Added typed Own order stock operation contracts and backward-compatible repository methods for reserve, release and consume.
  - Connected the authenticated Android repository to the three Own-only PostgREST RPC endpoints. Request payloads are explicit and response status/count/message are mapped into a typed result.
  - Added controller operation serialization, per-order busy state, success message and error state. Coroutine cancellation is propagated rather than converted into a normal failure.
  - Added full-page order-card actions to reserve stock, release a reservation with a required operator reason, and consume reserved stock with a destructive-action confirmation.
  - Consumption action is only exposed when the current Own workspace principal also has MANAGE_PRODUCTS; server RPC independently enforces both MANAGE_ORDERS and MANAGE_PRODUCTS.
  - Existing read-only order list, pagination, search, order snapshot display and source ownership filter remain intact.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Domain contract: `e2c2de790aaf693bcca7a57d2ecd904d3dce74b1`
  - Supabase adapter: `7d1921d11f2715a846f1ecd4aa2fd05379cc1f43`
  - Controller: `6d0e6fc268e53015752bb59355f0ae4b3fe5e9b4`
  - Order view: `4c6d671de9917e15ac2fa52ebe9ecfd4b8b56899`
  - Workspace wiring: `e02462c19a18fddf64913bf73a7730711a866a10`
  - Progress handoff: pending
- **Remaining work:**
  - Order detail still needs a dedicated reservation timeline/read projection and reservation expiry visibility; this UI batch exposes mutation results but does not claim a persisted reservation-state display.
  - Order lifecycle status transitions, confirmation/contact attempts, pick-pack-QC, shipments, cancellation/recovery and partial fulfilment remain separate OMS features.
  - The current canonical order projection remains read-only; this batch does not add customer/admin order intake.
  - No build, test, compile, lint, audit, verification, migration execution or runtime operation was performed.
- **Blockers / approvals:** No new business policy added beyond the explicitly configurable reservation TTL default (30 minutes) and the separation of reserve/release/consume operations. Status transition and partial fulfilment policy remain unresolved implementation tasks, not blockers to this stock reservation slice.
- **Next agent task:** Implement the Own-only reservation read model and order-detail timeline, including reservation status, expiry, actor-safe event history and available/reserved stock projection. Keep all reads behind order/product permissions and do not expose raw auth or customer secrets. Then continue with guarded Own order status transitions as a separate transactional contract. Do not run build/test/check/audit/verification.


## 29. Own Business reservation timeline and availability read model

- **Updated at:** 2026-12-31 02:35 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E05 Inventory + E06 OMS; Own reservation visibility and traceability
- **Implemented in this batch:**
  - Added a permission-gated read-only Postgres projection for a single Own order's reservation rows, lifecycle events and per-product on-hand/reserved/available quantities.
  - Reservation status is presented as expired when its active expiry timestamp has elapsed, without mutating the ledger during a read.
  - Added an authenticated public RPC wrapper; private implementation execution is restricted to authenticated callers and the function checks Own order-management permission.
  - Added typed Android models for reservation entries, events, stock availability and the combined snapshot.
  - Added repository JSON mapping for reservation history and availability; the UI does not query Own/Supplier/Reseller base tables directly.
  - Added controller loading, per-order snapshot cache and isolated error state.
  - Added an inline reservation timeline and available-stock projection to each Own order card, including event type, quantity, timestamp, reason and a shortened actor reference.
- **Changed files:**
  - `supabase/migrations/20261231011000_own_order_stock_reservation_read_model.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Read model migration: `a5402e10d6917e1ad8096b8546614603dee70639`
  - Domain models: `9d9f8f9daec99724e6fc3bf2a55bd617a9587706`
  - Repository mapping: `37992a1aa995b1662c65fed78bf5c4b29f327b7d`
  - Controller: `69f20e721eb6c17e838e0650645bf95242cd4f26`
  - Order timeline UI: `4ed5865b7150206d363ae252a967ee2c51593ce9`
  - Workspace wiring: `88e8740efa035b33cd19276def79f09257a779dc`
  - Progress handoff: pending
- **Remaining work:** The order status field is still a legacy source snapshot and is not changed by reservation actions. The OMS state machine, order intake, confirmation, pick/pack/QC, dispatch/shipment, cancellation/reversal, return/refund and partial fulfilment remain unimplemented or partial.
- **Blockers / approvals:** None for the read-only reservation timeline. No lifecycle or refund policy was inferred.
- **Next agent task:** Implement the Own Business order lifecycle state machine as a separately permission-gated transactional contract: persist append-only transition events, enforce explicit allowed transitions and expected-current-status concurrency, and expose a transition preview/read projection. Do not couple status transitions to stock consumption, payment collection or delivery completion unless an explicit workflow contract does so. Do not run build/test/check/audit/verification.


## 30. Own Business order lifecycle state machine

- **Updated at:** 2026-12-31 02:35 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Independent Order Management; Own Business canonical status transitions
- **Implemented in this batch:**
  - Added Own-only canonical order lifecycle state and append-only lifecycle event tables, with versioned status, actor attribution, required reason and event timestamps.
  - Added a server-side transition RPC with order-row locking, expected-status + expected-version optimistic concurrency, fail-closed legacy status mapping and an explicit transition graph.
  - Initial state is mapped only from a finite list of known legacy labels; unknown legacy status does not get guessed and requires manual lifecycle mapping.
  - Implemented conservative transition graph: pending → confirmed/cancelled; confirmed → processing/cancelled; processing → packed/cancelled; packed → dispatched/cancelled; dispatched → delivered. Terminal states have no outgoing transition in this contract.
  - Lifecycle transition changes only canonical Own order status and its event history. It does not implicitly reserve/consume stock, collect payment, dispatch courier, refund, or settle a ledger.
  - Added a permission-gated read RPC for current lifecycle status, version and event history.
  - Added typed Android lifecycle/event contracts, authenticated repository read/write methods, controller loading/action/error state, and order-card UI for timeline and permitted next-state actions with mandatory reason entry.
  - After a successful transition the Own order list is refreshed so the displayed order snapshot can reflect the canonical status.
- **Changed files:**
  - `supabase/migrations/20261231012000_own_order_lifecycle_state_machine.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - State machine migration: `d193e95686f32d4367773aa409fbab00888112b0`
  - Initial lifecycle concurrency handling: `c53ab0d6f5588f544e850555542ee6bb5d4d781e`
  - Domain contracts: `f5dcd502e7da734549258241ddb40ec1a3a4360a`
  - Repository: `54c65b19403deef982743df5250c15c3c317e7b2`
  - Controller: `d7e32994bb8d3d1f386efc17ea050fa7eafc0323`
  - Order lifecycle UI: `3c9ce8d22220b56ac0a66074073ae56960510d55`
  - Workspace wiring: `cbf23909c3aaaabd8b9ad6c14c954c0f87814717`
  - Progress handoff: pending
- **Policy rationale / assumptions:** A finite, conservative transition graph is used to prevent arbitrary status mutation. Cancellation is available only before dispatch. Post-dispatch failure/return-to-origin, returns, replacements and refunds require their own delivery/returns workflow and are intentionally not represented as delivered or cancelled here.
- **Remaining work:** The lifecycle graph is a first guarded slice, not the complete OMS. Confirmation/contact logs, assignment/SLA, order intake/idempotency, line-level edits/versioning, pick/pack/QC, dispatch/shipment, POD, COD reconciliation, cancellation stock-release coordination, return/refund and partial shipment remain.
- **Blockers / approvals:** Unknown legacy status values are intentionally rejected by transition RPC until explicitly mapped. No external/legal dependency is introduced.
- **Next agent task:** Build the Own order intake foundation (admin/manual channel) with immutable item snapshots, duplicate/idempotency protection, product ownership checks and transactional stock/price snapshot capture. Keep it independent from Supplier and Reseller intake; do not invent tax, discount, delivery or payment formulas. Do not run build/test/check/audit/verification.

## 31. Premium-grade UI/UX quality mandate

- **Updated at:** 2026-12-31 02:45 +06:00
- **Status:** DOCUMENTATION_UPDATED
- **Scope:** সব Parent Admin, Own Business, Supplier Business, Reseller Business এবং shared platform-এর প্রতিটি page, subpage, form, field, button, icon, menu, dialog, table, card, chart, navigation action ও UI state।
- **নতুন বাধ্যতামূলক নির্দেশ:** কোনো সাধারণ/default/template UI-কে complete বলা যাবে না। প্রতিটি surface-এ modern, polished, premium-grade visual craft ও task-focused UX থাকতে হবে। Page-level composition-এর পাশাপাশি প্রতিটি form/control/action-এর state, validation, feedback, permission, responsive behavior, Bangla/English typography, accessibility এবং error/recovery design সম্পূর্ণ করতে হবে।
- **Updated documents:**
  - `PROJECT_GUIDE.md` — Section 15: সর্বোচ্চ মানের Premium UI/UX বাধ্যতামূলক।
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md` — Section 40: Premium-grade UI/UX Quality Standard।
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md` — Section 31: এই mandate ও handoff।
- **Completion interpretation:** UI shell, functional-but-generic screen, placeholder form, dead/no-op control অথবা অসম্পূর্ণ state থাকলে সংশ্লিষ্ট feature Partial। UI implementation আর visual verification এক বিষয় নয়; কোনো screenshot/runtime verification হয়নি এমন দাবি করা যাবে না।
- **Execution impact:** Blueprint gap inventory ও backend-first end-to-end priority বহাল থাকবে। প্রতিটি coherent feature batch-এ সংশ্লিষ্ট backend/domain slice-এর সঙ্গে full page + every form/control refinement করতে হবে। একেকটি button আলাদা করে polish করে batch থামানো যাবে না।
- **Next agent task:** বর্তমান Own Business order-intake foundation চালিয়ে যাওয়ার সময় order intake, order detail ও সংশ্লিষ্ট forms/actions-এর complete premium UI/UX contract এবং implementation একই feature batch-এ অন্তর্ভুক্ত করো। Existing screen inventory থেকে প্রতিটি field/button/state trace করো; generic form/control অবশিষ্ট রেখো না। তারপর একই quality gate Supplier ও Reseller order workflows এবং বাকি সব module-এ প্রয়োগ করো।
- **Restrictions:** No build, test, compile, lint, static analysis, audit, verification, screenshot capture, runtime check, database check বা deployment check। Documentation update মাত্র; কোনো UI code এই batch-এ লেখা হয়নি।


## 32. Own Business admin/manual order intake foundation

- **Updated at:** 2026-12-31 02:55 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Own Business OMS; manual/admin order intake
- **UI/UX status:** PARTIAL_UI_UX — a dedicated full-page form and core control states were implemented; responsive medium/expanded composition, richer field-level error binding, and visual verification remain outstanding.
- **Implemented in this batch:**
  - Added an Own-only idempotent Postgres intake RPC and actor-scoped idempotency registry. Reusing the same key and same request returns the original order; reusing it with different order data is rejected.
  - The server ignores client-supplied price and reads canonical Own product ID/title/current selling price under stable product-row locks. Only active own_business.products rows with Own ownership are eligible.
  - Added immutable normalized own_business.order_items snapshots containing product ID, title, quantity and unit price/line total. UPDATE/DELETE of item snapshots is blocked; future corrections must use a versioned amendment workflow.
  - Created a canonical Own order with admin_manual source attribution, customer snapshot, pending status, server-calculated subtotal/total and initial lifecycle event.
  - Explicitly kept discount, tax and delivery charge at zero for this intake path because no approved calculation policy was available; no price markup or hidden fee is introduced.
  - Order creation does not deduct stock, reserve stock, record customer collection, or claim payment receipt. Those remain separately permission-gated workflows.
  - Added an Own-only active product directory RPC, protected by both order and product permissions.
  - Added typed Kotlin request/result/line contracts, authenticated PostgREST repository mapping, controller state and retry behavior using the same idempotency key for an unchanged uncertain request.
  - Added a dedicated full-page manual intake form with customer fields, active Own product selection, quantity/cart controls, subtotal preview, payment-method note, validation/error/result states and a return-to-orders action.
  - Registered a stable Own order-create route and added permission-aware entry points in the Own drawer and order list. Both MANAGE_ORDERS and MANAGE_PRODUCTS are required.
- **Changed files:**
  - supabase/migrations/20261231013000_own_manual_order_intake.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderIntakeController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderIntakeView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Intake backend migration: d75a757f291a91630cb39dccd4c843a2822cd5d9
  - Domain contracts: 6e5a9e3c9456a4a28d1d27489bb1ef7a6f082774
  - Repository RPC integration: c9f707a282e6cc2ffd5fd3eb34a04b12f97d17c6
  - Intake controller: 3ab5801e04c498bd5651548f831944211ce12d3a
  - Idempotency draft handling: 546a2899d67976b6ead6089baeb5ab72105e3ed9
  - Orders entry action: e46de30a71531aee8ef252b27e82ed6c1ad2fa56
  - Product retry action: 13130aed94fc04c439052180c1fedfbf7f524432
  - Route registration: 72a3d65f2aa58be2cd7df182ae2b01f6d188bf90
  - Activity wiring: 9be05f19c191f7b7493ef45d5188bdf8c66b9a24
  - Intake page and copy/accessibility refinements: 3e75f177e03f06dacb2b5811e560d0904efea91e; ca1e90a4e8d66896e78083243ebf8e577721b389
  - Progress handoff: pending
- **Policy rationale / assumptions:** Manual intake uses canonical Own selling price as the order-time price snapshot. No discount/tax/delivery calculation is inferred. The payment method field records the intended method only; it does not record a payment. Stock reservation/consumption is a separate explicit operation. Duplicate product IDs are rejected and the operator must combine quantities into one line.
- **Remaining work:** Dedicated full-page order detail is still missing; the existing detail action remains a legacy dialog. Intake form needs field-specific inline validation binding and responsive medium/expanded layout. No build, test, compile, lint, audit, verification, screenshot, migration execution or runtime operation was performed.
- **Next agent task:** Implement a dedicated Own order detail page from canonical orders + immutable order_items + lifecycle and reservation projections. Include customer/order snapshot, line-level price snapshot, lifecycle/reservation timelines, role-aware actions and safe recovery states. Replace the current dialog entry with the full-page detail route while preserving order list search/filter/pagination and all existing reservation/lifecycle actions. Then continue pick/pack/QC and shipment contracts as separate workflow slices. Do not run build/test/check/audit/verification.


## 33. Own Business canonical full-page order detail

- **Updated at:** 2026-12-31 03:05 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Own Business OMS; order detail and operational traceability
- **UI/UX status:** PARTIAL_UI_UX — a dedicated full-page detail surface and primary actions are implemented; adaptive medium/expanded layout, fine-grained inline conflict/error states and visual verification remain.
- **Implemented in this batch:**
  - Added a single permission-gated Own order detail RPC returning the canonical Own order header, normalized immutable line snapshots, lifecycle projection and reservation/stock projection.
  - Kept the detail payload scoped to required operational fields; it does not expose the customer auth user ID or payment transaction secret/reference fields.
  - Added typed OwnOrderDetail and OwnOrderDetailLine domain contracts and authenticated repository mapping for all snapshot values and nested timelines.
  - Added controller loading/cache/error state for order detail. Successful detail loads hydrate the existing lifecycle and reservation snapshots so the same guarded operations remain available from the detail surface.
  - Added a dedicated full-page order detail screen with customer/contact/address snapshot, source/status, immutable product title/quantity/unit-price/line-total snapshots, order amount summary, payment method note, lifecycle event timeline, stock availability, reservation history and operation controls.
  - Added role-aware stock consumption visibility, required-reason release/status transitions, reservation and consume confirmations, refresh and return-to-list actions.
  - Replaced the order-card legacy detail dialog entry with full-page detail navigation and registered a stable Own detail route. Existing list filtering/search/pagination and order-level operations remain wired.
- **Changed files:**
  - supabase/migrations/20261231014000_own_order_detail_read_model.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Detail read model migration: c7031151802c3e761b61036486025c8d644beac8
  - Domain detail contracts: 63832964dbfff46147a626a5223572f0682a6e48
  - Repository detail mapping: d0bcacd67e6e8d897015c6f2f06cbbf4fb1c11e9
  - Controller detail state: 52d974fd3faad1c2d5b1345ddaf8c4586547d5e0
  - Detail page: 42a64749b086a966891913fe934326babfdc6804
  - List full-page navigation: 3e27c9c532f2d2382393976d0b8cfc187b55adc0
  - Activity wiring: 058cdc084fbc285539c50b8193581f6adb9e142b
  - Detail route: ccea48bf6daa5d3dc872fd2b8b53b129262639e3
  - Progress handoff: pending
- **Remaining work:** Pick/pack/QC has no independent task/event model yet. Shipment/courier assignment, dispatch evidence, proof of delivery, failed-delivery recovery, cancellation-to-reservation coordination, returns/refunds and partial fulfilment are not represented by this detail page.
- **Blockers / approvals:** No new financial or fulfilment calculation was introduced. The detail page reports stored amounts as snapshots and does not equate order total with collection/revenue.
- **Next agent task:** Implement an Own-only pick/pack/QC operational workflow with line-level picked quantity, pack checklist, QC pass/fail, actor/reason/timestamp audit and explicit guarded transition to packed only after required checks. Keep it independent from stock consumption, payment collection and courier dispatch; enforce permissions and optimistic concurrency server-side. Do not run build/test/check/audit/verification.


## 34. Own Business pick/pack/QC guarded fulfilment workflow

- **Updated at:** 2026-12-31 03:15 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Own Business OMS; pick, pack checklist and quality control
- **UI/UX status:** PARTIAL_UI_UX — detail-page controls and operational states are implemented; responsive tablet/expanded layout, finer field-level error association and visual verification remain.
- **Implemented in this batch:**
  - Added Own-only fulfilment session, per-order-line picked quantity/QC state, required pack checklist and append-only actor/reason event history.
  - Added permission-gated read, start-picking, picked-quantity update, pack-check update, QC pass/fail and packing-completion RPCs.
  - Added optimistic concurrency using the fulfilment session version for every mutation, plus order/lifecycle row locking to serialize operational updates against cancellation/status changes.
  - Picking can start only for a processing Own order with complete Own-owned order lines and positive snapshotted quantities.
  - Pack checklist is initialized with four required checks: item identity, quantity match, package integrity and shipping label.
  - QC pass requires every canonical order line to be fully picked and every required pack check to be checked. QC failure requires a reason and remains recoverable through picking/check updates and a later QC decision.
  - Added a database trigger guard on the canonical Own lifecycle row: no transition to packed is possible unless a QC-passed session exists, every canonical line is represented and fully picked/QC-passed, and all required pack checks are complete. This also protects transitions through other server paths.
  - Packing completion atomically transitions processing → packed through the existing guarded lifecycle contract, increments fulfilment version and appends a packing-completed event.
  - The workflow does not consume stock, collect payment, assign courier or mark dispatch/delivery. Those remain separate operational contracts.
  - Added typed Kotlin fulfilment models, repository RPC methods/mappers, controller optimistic-version action state and full-page order detail controls for picking, checklist, QC, packing completion and event history.
  - UI disables fulfilment edits when the order is no longer in processing and refreshes the canonical detail/order list after successful actions.
- **Changed files:**
  - supabase/migrations/20261231015000_own_order_pick_pack_qc_workflow.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Fulfilment schema/RPC migration: b3556b58c10e77230955c03cfefd0673ea42086f
  - Concurrency and complete-line guard refinement: 4bccd99029dff1a792bb1737fe771a0e77b7dd1d; 4d4e11b6d619dc17deb4040c64dc975cb9fc16e6
  - Domain contracts: 82c4b80d27ca67de5515ccd1baa49fa42cfa5aca
  - Repository RPC integration: 9fa60241f2017d69b74e8f9f141a312fc87d416e
  - Controller: a98be6695af7fb471ee62cac0ffba55609350982
  - Detail UI: dbaf4011a48a78a17cc2a3e98d07ea95aceae54d
  - Activity wiring: 2b7736a9aa6033a8b8fa2618cf981655e4245c5a
  - Lifecycle-aware UI gate: 8070057bac1ae3e6b55a7756bcdbdd0e5f3b8562
  - Progress handoff: pending
- **Remaining work:** Courier/shipment assignment, dispatch evidence, proof of delivery, failed-delivery recovery, cancellation/reservation release coordination, returns/refunds and partial fulfilment are not implemented. Current picked-quantity workflow deliberately requires full quantity; shortage/partial fulfilment needs a separate policy and line-level order amendment/exception contract.
- **Blockers / approvals:** No external courier provider contract was assumed. No financial or stock deduction policy was added.
- **Next agent task:** Implement Own Business shipment/dispatch tracking as a separate transactional workflow: shipment record, courier/manual carrier assignment, tracking reference, dispatch actor/time/evidence metadata, append-only shipment events and guarded transition packed → dispatched. Keep courier integration as an optional adapter; never fabricate tracking status or proof of delivery. Do not run build/test/check/audit/verification.


## 35. Own Business shipment assignment and dispatch tracking

- **Updated at:** 2026-12-31 03:25 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Own Business OMS; shipment preparation and dispatch
- **UI/UX status:** PARTIAL_UI_UX — shipment assignment/editor and dispatch controls are available in the full-page order detail; responsive adaptive layout, secure evidence upload integration and visual verification remain.
- **Implemented in this batch:**
  - Added Own-only shipment and append-only shipment event tables. Shipment metadata is scoped to a single canonical Own order; no Supplier or Reseller shipment records are shared.
  - Added permission-gated shipment read, preparation/update and dispatch RPCs with optimistic lifecycle/shipment versions and order/lifecycle/shipment row locking.
  - Supports explicit manual carrier or courier-type metadata, carrier name/contact, optional tracking reference, HTTP(S) tracking URL and dispatch note. No external courier provider API or tracking status is fabricated.
  - Shipment assignment is only allowed after the order reaches Packed. Dispatch requires a prepared shipment, required reason and current versions.
  - Dispatch transaction updates shipment actor/time/evidence metadata and transitions canonical order Packed → Dispatched through the existing lifecycle state machine in the same transaction.
  - Added a database lifecycle trigger guard so an order cannot enter Dispatched without a shipment record in dispatched state and server-recorded dispatch time. Direct lifecycle RPC calls cannot bypass the shipment contract.
  - Added a second lifecycle guard preventing Delivered until a future delivery-proof workflow records delivered state, proof reference and timestamp.
  - Added typed shipment/event/draft models, authenticated repository read/write RPC mapping, controller action state and shipment assignment/dispatch UI in the full-page Own order detail.
  - Existing pick/pack/QC, stock reservation and lifecycle history remain separate contracts; shipment dispatch does not consume additional stock or record customer payment.
- **Changed files:**
  - supabase/migrations/20261231016000_own_order_shipment_dispatch.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Shipment/dispatch migration: 1a1471c789b4852e0b01d743341014a816bc98d3
  - Shipment domain contracts: 466f933eae22e7bcf4569d5285c6c0d47c80e90c
  - Repository RPC integration: 981794961b666b0194aea55dcfef22d90038f61a
  - Controller: 6b7c8c3c06ba5126360db4447fbae517ad4393bd
  - Shipment UI: cc6cc86d3ffef75f422438937b155de88ecd2e92
  - Activity wiring: 8f925bd08cf3303f7e39634d24cf5a7c24cb97db
  - UI refinement: c8331b5011f5f1155009373fbf64b3a691b1f67c
  - Progress handoff: pending
- **Remaining work:** Proof of delivery (POD), recipient/evidence reference, delivery confirmation, failed delivery attempts and recovery, return-to-origin, cancellation/return coordination and partial shipments remain. Current Delivered transition is intentionally blocked by the shipment lifecycle trigger until POD exists.
- **Blockers / approvals:** No courier vendor, API credentials, tracking status or external service capability was assumed. Evidence is stored as a reference string only; upload/storage integration is not implemented.
- **Next agent task:** Implement Own Business proof-of-delivery and delivery-attempt recording: immutable delivery attempts, recipient/receiver and evidence reference, explicit delivery-confirmation RPC, actor/time audit, and guarded Dispatched → Delivered transition. Keep failed attempts and return-to-origin distinct from Delivered. Do not run build/test/check/audit/verification.


## 36. Own Business proof-of-delivery and delivery-attempt ledger

- **Updated at:** 2026-12-31 03:35 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Own Business OMS; delivery attempts, POD and delivered-state guard
- **UI/UX status:** PARTIAL_UI_UX — delivery-attempt dialog, attempt history and delivery outcome states are wired into the full-page detail; evidence upload integration, adaptive layout and visual verification remain.
- **Implemented in this batch:**
  - Added an immutable Own-only delivery-attempt table with attempt number, outcome, recipient, receiver contact, evidence reference, note, required reason, actor and attempted timestamp.
  - Added append-only shipment event outcomes for failed delivery attempts, delivery confirmation and return-to-origin.
  - Extended shipment state with returned_to_origin while preserving Delivered as a separate state. Failed/recipient unavailable/address issue/refused outcomes do not mark the order delivered.
  - Added a server-side delivery-attempt RPC with order/lifecycle/shipment row locks and expected lifecycle + shipment versions.
  - Delivered outcome requires receiver name and evidence reference; the transaction writes delivery proof metadata, records the attempt, and transitions Dispatched → Delivered through the canonical lifecycle state machine.
  - Return-to-origin records its own shipment status, actor/time and event without falsely changing the order lifecycle to Delivered.
  - Added immutable UPDATE/DELETE protection to delivery attempts and extended the lifecycle trigger so Delivered remains impossible without shipment delivered state, server timestamp and proof reference.
  - Expanded the shipment read projection to include delivery attempts and receiver/evidence details; added typed Kotlin delivery-attempt models and repository/controller integration.
  - Added a full-page order-detail action to record delivered, failed, recipient unavailable, address issue, refused or return-to-origin outcomes and render the attempt history with actor, reason, receiver and evidence reference.
  - Evidence is currently stored as an authorized storage reference string only; no file upload or external courier proof verification is claimed.
- **Changed files:**
  - supabase/migrations/20261231017000_own_order_delivery_proof_attempts.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - POD and attempt migration: 8839df51b0170d281b1aaed799905d4a4d4e961f
  - Domain contracts: 909adc667f65a772962c9585a8714cde2d247b83
  - Repository integration: ee91bb7f4d5b223bb5cfa59d3ea8b0f1414f76fb
  - Controller: b51711d3bb28b9cdad08679dfcd067c83ba59f08
  - Delivery attempt UI: 1a78ded6d685459100096529a474477cc27af5d5
  - Activity wiring: 97519c15e7a1ad964e8990b587359a815c6985b1
  - Progress handoff: pending
- **Remaining work:** Evidence upload/storage authorization and retention, external courier callbacks, return/refund and return-to-origin processing, cancellation recovery, partial shipments, COD collection reconciliation and financial settlement remain separate features.
- **Blockers / approvals:** No external courier API or proof authenticity service was assumed. A storage reference is not equivalent to verified evidence.
- **Next agent task:** Implement Own Business cancellation and pre-dispatch reservation recovery as one transactional workflow. It must guard eligible lifecycle states, release active reservations with actor/reason events in the same transaction, prevent cancellation after dispatch (which requires delivery/return workflows), and expose cancellation history/recovery state in the full-page detail. Do not run build/test/check/audit/verification.


## 37. Own Business cancellation and reservation recovery

- **Updated at:** 2026-12-31 03:45 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Own Business OMS; pre-dispatch cancellation and stock reservation recovery
- **UI/UX status:** PARTIAL_UI_UX — reason-required destructive cancellation action and persistent recovery history are wired into full-page detail; adaptive layout and visual verification remain.
- **Implemented in this batch:**
  - Added immutable Own order cancellation event storage with original status, reason, released/expired reservation counts, actor and timestamp.
  - Added an atomic cancellation RPC with order locking, optimistic lifecycle status/version enforcement and idempotent replay for an already-cancelled order.
  - Cancellation is limited to pending, confirmed, processing and packed states. Dispatched, delivered and return-to-origin shipments cannot use this pre-dispatch cancellation path.
  - The same transaction marks elapsed active reservations expired, releases unexpired active reservations with actor/reason events, records the cancellation event and transitions the canonical Own lifecycle to cancelled.
  - Added lifecycle trigger guard so generic status-transition RPCs cannot bypass the cancellation workflow and no active reservation can remain when status becomes cancelled.
  - Picking/packing session is moved to cancelled and receives an append-only order-cancelled event when one exists.
  - Added a fail-closed rule: if reservation stock was already consumed, cancellation is blocked until a separate inventory recovery/return workflow exists. The system does not silently add stock back without a physical recovery decision.
  - Added an Own-only trigger preventing active stock reservation creation outside pending/confirmed/processing/packed lifecycle states.
  - Added typed cancellation snapshot, repository read/write RPC integration, controller state and a destructive confirmation + required-reason action in the full-page order detail. Detail displays released/expired counts, original status, actor and timestamp.
- **Changed files:**
  - supabase/migrations/20261231018000_own_order_cancellation_reservation_recovery.sql
  - supabase/migrations/20261231019000_own_order_reservation_terminal_guard.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Cancellation and recovery migration: 92688b364dbebc8f377c7b5bc9aec4e33d1f0800
  - Consumed-stock and active-reservation guard migration: 977aa17effaf462936cc8ad1dc8c2473cf3db126
  - Reservation trigger refinement: ef009b8a52cc01222f6b0169ef2009c799c1c577
  - Domain contracts: f66064e821745fb3189e740149815027094f6567
  - Repository: e3125e28ef4430b13cd8aafa6df869f94db009f7
  - Controller: 5e05935b44ccff1ce2bc082a2477b0943f570287
  - Detail UI: eef7e5ec66ac37477d298082c8eef7acfdca6731
  - Activity wiring: 98c8e1c9c38e294c6333cb385dfb1a0d9b4a8b4e
  - UI reservation lifecycle gate: 321c8bef861a792b14c7b177faf8901e8636019d
  - Progress handoff: pending
- **Remaining work:** Consumed stock recovery, customer returns/refunds, return-to-origin receiving/QC, partial fulfilment and financial reversal remain separate workflows. Cancellation intentionally fails closed for orders whose stock was already consumed.
- **Blockers / approvals:** No automatic stock restock policy was assumed after physical pick/pack/consumption. Inventory recovery must record actual returned quantity and condition before a compensating ledger entry.
- **Next agent task:** Implement Own Business return-to-origin receiving and consumed-stock recovery with a physical receiving/QC record, accepted/rejected quantities, reason/evidence, and an inventory adjustment ledger compensation linked to the original reservation/consumption event. Do not mark stock available until receiving QC accepts it. Keep customer refunds/financial reversals separate. Do not run build/test/check/audit/verification.


## 38. Own Business return receiving and consumed-stock recovery

- **Updated at:** 2026-12-31 04:05 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E05 Own Inventory + E06 OMS; return-to-origin receiving and pre-dispatch consumed-stock recovery
- **UI/UX status:** PARTIAL_UI_UX — order-detail recovery history and per-line receiving/QC form are wired; responsive long-list composition, richer validation association, evidence upload and visual verification remain.
- **Implemented in this batch:**
  - Added explicit Own reservation-to-inventory-adjustment consumption links. A trigger captures new order stock-consumption adjustments before reservation rows are marked consumed; a backfill maps legacy consumed reservations to their matching Own inventory adjustment.
  - Added immutable recovery receipt, line-level QC and event tables with actor, reason, source, timestamp, accepted/rejected quantity, condition and adjustment linkage.
  - Added a permission-gated recovery projection showing consumed, already recovered and outstanding quantities plus receipt/QC/adjustment history.
  - Added an idempotent receiving RPC. Each request is actor-scoped and fingerprinted; same request retry returns the prior recovery projection rather than adding stock twice.
  - Recovery source is restricted to pre-dispatch recovery for eligible pending/confirmed/processing/packed orders, or return-to-origin recovery only when the shipment is explicitly returned_to_origin and order lifecycle remains dispatched.
  - The RPC locks the Own order, consumption link and product rows, validates received/accepted quantities against outstanding consumed quantity, and writes positive Own inventory adjustments only for explicitly QC-accepted quantity.
  - Rejected, damaged, missing or unreceived quantity never increases stock. Accepted quantity uses the original consumption unit-cost snapshot and links the compensating inventory adjustment to the recovery line.
  - Added a lifecycle/source trigger so recovery receipts cannot bypass pre-dispatch versus return-to-origin eligibility.
  - Updated pre-dispatch cancellation: consumed stock no longer blocks cancellation after all consumed quantities have been physically received and QC-accepted; any outstanding consumed quantity still blocks cancellation.
  - Added typed Kotlin recovery models, authenticated repository projection/receiving RPC integration, controller idempotent retry state and full-page order-detail UI for consumed-stock history, receipt history and per-line receiving/QC input.
  - The UI defaults accepted quantity to zero. Operators must explicitly enter QC-accepted quantity; the server remains the only authority that increases Own on-hand stock.
- **Changed files:**
  - supabase/migrations/20261231020000_own_order_return_receiving_stock_recovery.sql
  - supabase/migrations/20261231021000_own_stock_recovery_source_guard.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Return receiving/recovery migration: 8c4a9b2e1606948f3358252c98ce747a3680aa2f
  - Recovery source guard: b9b299f62f5f8ffb7626d64fe14073d0d2ab935f
  - Domain contracts: 292dd72ef497c700e9383695008766944f70b6de
  - Repository: 9a6d71640576ef2d646ec54aaaf78a8657f07d12
  - Controller: bcad52f8303e533a517f4b1a80efe7c49b74fea2
  - Recovery UI: c3e2b7436847fab4ea1ea37d7980f4f85fd6b135; ee4d0bfa7e5855d0992afc38afdf93bffd33398d
  - Activity wiring: edb4647316c6f60674ec26c77921c0c461bdf028
  - Progress handoff: pending
- **Remaining work:** Customer returns/refunds and financial reversals, COD collection reconciliation, partial shipment/line-level amendments, failed-delivery retry routing, courier callbacks and evidence file upload/retention remain separate workflows. Historical consumed rows without a matching adjustment link fail closed and cannot be restocked through this path.
- **Blockers / approvals:** No external storage upload or proof authenticity integration was assumed. Evidence references are metadata only. Only physically received and explicitly QC-accepted units are restocked.
- **Next agent task:** Implement Own Business customer return/refund intake and financial reversal as a separate workflow linked to delivered orders and POD, with immutable return lines, returned/accepted/rejected quantities, reason/evidence, refund eligibility state, finance permission and append-only Own ledger reversal. Do not infer refund amount or payment-provider execution from order total; use explicit collected-payment records and recorded amounts. Do not run build/test/check/audit/verification.


## 39. Own Business customer returns, QC and actual refund ledger

- **Updated at:** 2026-12-31 04:25 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E06 Own OMS + E07 Own Finance; customer return intake, return QC, stock recovery and actual refund record
- **UI/UX status:** PARTIAL_UI_UX — return intake, per-line QC, refund eligibility and actual refund record dialogs are integrated into full-page detail; tablet/expanded layout, inline validation refinement, evidence upload and visual verification remain.
- **Implemented in this batch:**
  - Added immutable Own customer return headers and return item snapshots linked to canonical delivered Own orders and their POD-backed shipment.
  - Return intake validates that every item belongs to the order, duplicate lines are rejected, and cumulative returned quantity cannot exceed the original order-line quantity.
  - Added immutable per-line return QC decisions with accepted/rejected quantities summing exactly to returned quantity, condition, reason, actor and timestamp. Exact replay of an already committed QC batch is safe; conflicting or partial duplicate decisions fail closed.
  - Added append-only customer return events for intake, QC and refund recording.
  - Added finance-only refund eligibility projection based solely on actual Own customer collection rows. It reports collected amount, previously refunded amount and remaining refundable balance per collection; order total is not used as a cash proxy.
  - Added an append-only actual refund ledger linked to a specific return and a specific recorded customer collection. Finance permission, delivered/POD state, completed return QC, positive amount, method, actual transaction reference and reason are required.
  - Refund amount is locked against the actual collection row and cannot exceed its unrefunded balance. Reusing a refund request ID with identical payload returns the existing ledger projection; mismatched reuse is rejected.
  - The refund RPC records a refund that has already been executed outside the app. It does not call a payment provider, initiate a transfer or infer refund amount.
  - Added customer-return inventory recovery source. Only physically received quantities covered by return intake and explicitly QC-accepted quantities can be added back to Own stock; positive Own inventory adjustments use the original consumed unit-cost snapshot and remain linked to the consumption/recovery ledger.
  - Added server-side caps across all returns/recovery receipts for each order line so cumulative received quantity cannot exceed return intake and cumulative accepted restock cannot exceed return QC accepted quantity.
  - Added typed Kotlin return/QC/refund models, repository RPC mapping, controller retry/action states, role-aware finance visibility and full-page detail UI for return intake, per-line QC, actual collection/refund eligibility, actual refund recording and recovery history.
  - Return intake form shows remaining returnable quantity per order line. The return QC form requires accepted + rejected quantities to equal returned quantity; accepted units must be marked Good.
- **Changed files:**
  - supabase/migrations/20261231022000_own_customer_returns_and_refunds.sql
  - supabase/migrations/20261231023000_own_customer_return_qc_retry_safety.sql
  - supabase/migrations/20261231024000_own_customer_return_inventory_restock.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Customer return/QC/refund migration: cbaf50ad690adbbe2ecaece45a0325ccb96b8887
  - Immutable QC retry safety: 508d572ed15eaec572f31cf8e2fc2a4686673072
  - Customer return stock recovery: 9d97fd0a8c6cc46af2266a23da748f5037717d59
  - Recovery quantity cap: 3b084ef7da9da2c4432e925cff2a56e04b03b352
  - Domain contracts: e251de3831c822f0c002844bfb977b5a03fddcab
  - Repository integration: 7fd5a7e943bb252494399553df63d5c2bef2d966
  - Controller: 443ae77625b8c579d78ebfa3b1a10c509201949c
  - Return/refund UI: 9f1665fb6273a9f82c07fa4c2d371f3efc1b4cc5
  - Activity wiring: 72f38f7b6174251ca52e4c4f4350840bf44a153e
  - Return quantity validation: 257193c179cc565fc386a52f2ec1b28a920cc0dc
  - Refund precision guard: e9064fee4981bd988cc7b2ce3789591ecc8873f4
  - Remaining returnable quantity UI: abaee4af3b897704e432b1f2bf3ade4577be8ae2
  - Progress handoff: pending
- **Remaining work:** COD/customer collection reconciliation, return-to-origin customer settlement, refund approval policy if required, payment-provider integration, evidence upload/storage authorization and retention, partial shipment/order amendment and cross-ledger reporting remain separate workstreams. Actual refunds are manual ledger records only.
- **Blockers / approvals:** No payment provider, auto-refund formula, return shipping fee or refund-on-order-total rule was inferred. The finance operator records the actual amount and real transaction reference after money is returned.
- **Next agent task:** Implement Own Business collection reconciliation and order-level outstanding balance from actual recorded collection rows and actual refund rows. Add partial collection/reconciliation projection, prevent over-collection against explicit payable amount only where approved policy allows, and show collection/refund ledger alongside order detail. Do not mark orders paid or revenue recognized solely from order total or status. Do not run build/test/check/audit/verification.


## 40. Own Business actual collection entry and order-level financial reconciliation

- **Updated at:** 2026-12-31 04:45 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; actual customer collection, refund-aware cash reconciliation
- **UI/UX status:** PARTIAL_UI_UX — finance-only order-detail collection entry and reconciliation summary are wired; daily cash close, unmatched queue, evidence upload, responsive refinement and visual verification remain.
- **Implemented in this batch:**
  - Added finance-only actual customer collection entry directly from the Own order detail. Amount, method, optional actual transaction reference and note are operator-entered; payable/total is not used to prefill or imply a receipt.
  - Reused the existing request-level idempotency contract and added an Own-order controller retry key scoped to the order and exact collection payload. Unknown write outcomes retain the same request ID for safe retry.
  - Added canonical collection RPC replacement so collection recording resolves and validates the canonical Own order, item and product tables. This supports manual Own orders that exist only in the canonical Own store and prevents accidental dependence on the legacy public order store.
  - Added order-detail finance reconciliation based on actual Own collection rows and actual refund rows: total actual collected, total actual refunds, net recorded cash retained, per-collection refundable balance and refund transaction references.
  - Stored order payable snapshot is shown separately and explicitly labelled as not a receipt. Outstanding due is not calculated because the blueprint does not provide an approved collection/settlement formula for this workflow.
  - Existing refund recording remains finance-only and linked to a specific actual collection. The reconciliation refreshes after collection/refund writes.
  - No order is marked paid, no revenue is recognized, and no payment provider is called by collection entry.
- **Changed files:**
  - supabase/migrations/20261231025000_own_collection_canonical_order_scope.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Canonical Own collection RPC: e139768a0492671d59fab0ba7c9adb7d62936016
  - Collection request contract: 71c980ab11004e6f5c1e1ce8f91a71f9cd2d243f
  - Collection repository/controller: implementation commits recorded in the main branch history
  - Collection detail UI: 7880a311f86758174ae3c2d14e053e163a600dae
  - Activity wiring: 5dadbf9cfe4c3b90cecf849db3a27e0a01866223
  - Progress handoff: pending
- **Remaining work:** Daily cash register/opening/closing, COD reconciliation, cash variance, unmatched collection queue, collection reversal/dispute states, payment provider callbacks, evidence storage, partial collection ageing and formal accounting journal integration remain. No outstanding due or over-collection rule has been introduced.
- **Blockers / approvals:** No approved payment allocation, payable cap, COD closing, fee, tax or revenue-recognition policy was found for this collection workflow. Those calculations remain intentionally absent rather than guessed.
- **Next agent task:** Implement Own Business daily cash/COD close and collection reconciliation from immutable actual collection/refund records, with cash drawer opening/closing, counted amount, variance reason, actor/approver and append-only close events. Keep bank/mobile collections distinct from physical cash and do not infer cash balance from all payment methods combined. Do not run build/test/check/audit/verification.


## 41. Own Business physical cash drawer and daily close reconciliation

- **Updated at:** 2026-12-31 05:10 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; channel-aware collections/refunds and physical cash drawer opening/closing
- **UI/UX status:** PARTIAL_UI_UX — finance workspace includes cash drawer open/close, expected/count/variance, unclassified receipt warnings and recent session history; drawer movement controls, multi-drawer attribution, responsive refinement and visual verification remain.
- **Implemented in this batch:**
  - Added explicit payment-channel classification to Own customer collections and refunds: cash, COD cash, bank, mobile wallet, card and other. Legacy rows with null channel remain unclassified and are not silently treated as cash.
  - Added channel-aware idempotent Own collection/refund RPC variants. Physical cash and COD-cash writes are rejected unless a cash drawer is open; bank/mobile/card/other channels do not require a cash drawer.
  - Updated the canonical Own collection entry in both order detail and finance workspace to require an explicit payment channel. Actual amount and method remain operator-entered; no order total is auto-received.
  - Added finance-only Own cash drawer session and append-only event tables. The current implementation deliberately allows one physical drawer session open globally until per-drawer collection attribution exists.
  - Added opening float, explicit business date, opening actor/time, session state, cash collection/refund totals, expected cash, counted cash, variance, variance reason, unclassified collection count/amount and recent close history.
  - Expected physical cash is calculated only from opening float + cash/COD-cash collections − cash/COD-cash refunds + manual cash movement events. Bank, mobile wallet, card and other channels are excluded.
  - Added variance-reason enforcement for non-zero close variance. Cash drawer open and close operations are idempotent for identical retries after uncertain network outcomes.
  - Added finance-only cash drawer overview RPC with active session and recent closed sessions. Legacy unclassified refunds are surfaced separately from unclassified collections and excluded from expected cash.
  - Added typed cash drawer domain models, authenticated repository open/close/overview integration, controller state and finance workspace UI for open/close/count/variance review.
  - Updated Own collection list projection and CSV export to include payment channel. Order detail reconciliation now displays channel on each collection/refund.
  - Refreshes cash drawer projection after finance workspace collection recording.
- **Changed files:**
  - supabase/migrations/20261231026000_own_cash_drawer_reconciliation.sql
  - supabase/migrations/20261231027000_own_cash_drawer_single_session_guard.sql
  - supabase/migrations/20261231028000_own_cash_drawer_overview.sql
  - supabase/migrations/20261231029000_own_cash_drawer_retry_safety.sql
  - supabase/migrations/20261231030000_own_refund_channel_projection.sql
  - supabase/migrations/20261231031000_own_customer_collection_channel_projection.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Cash drawer/channel migration: 09c1d21b9525d3621a4a77d3a29982e5201aa417
  - Single open drawer guard: 9a8cb69428c53ef80701208d69c76518c1c38067
  - Cash drawer overview: 57caacb5babf8533db4e72e23e6ec9402a070106
  - Cash drawer retry safety: d2b3f9b206a47d86d9462f84d62ef590a113f9e6
  - Refund channel projection: 991facddd819d89c14bf4c8f365663d2dd27a6d0
  - Collection channel projection: dc000e08da00522d6f1dca93a763ae5b7ee72fd6
  - Finance domain: d71d248bbcf385f059303a298a2171d4eb8e684f
  - Finance repository: 9052b73f4a3fc6c670b5ac5bf0607858403a8735
  - Finance controller: 684545177efb35672d9ec68ec2268026af5ba4d2
  - Finance UI: 48d11e81a3e50a22902ea9442700e76f0092b0ac
  - Orders domain: a6118fac4f3036da44b871063c8d3e503214c190
  - Orders repository: 225b523381ffc615db0791bf0b5bcdbad2870ef2
  - Orders controller: 49e55bb4b735a8c118e8e4a71e5a923f1119fe2d
  - Order detail UI: cf683b65bdc613f8e97ba843bd8aef083b5a733e
  - Activity wiring: b7a58631a22857b3cd3ff520851dbfb79846371c
  - Progress handoff: pending
- **Remaining work:** Cash drawer manual movement UI, drawer assignment when multiple drawers exist, cash variance approval policy, bank/mobile settlement reconciliation, COD courier remittance, cash session export, unclassified legacy transaction review and formal accounting journal integration remain.
- **Blockers / approvals:** No multi-drawer attribution, COD remittance fee, bank settlement timing, cash variance approval hierarchy or payable/over-collection policy was invented. One active physical cash drawer is enforced until drawer attribution is implemented. Legacy unclassified records are excluded from physical cash expected balance and shown separately.
- **Next agent task:** Implement cash movement idempotency and finance UI for cash-in/cash-out, then implement COD courier remittance and bank/mobile settlement reconciliation as separate non-cash ledgers. Add an explicit legacy payment-channel classification event path instead of mutating old immutable collection/refund rows. Do not run build/test/check/audit/verification.


## 42. Own cash drawer cash-in/cash-out idempotency

- **Updated at:** 2026-12-31 05:25 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; manual cash movement and cash close accuracy
- **UI/UX status:** PARTIAL_UI_UX — finance workspace exposes cash-in/cash-out controls with reason, active-session expected cash and append-only event history; responsive refinement and visual verification remain.
- **Implemented in this batch:**
  - Added request ID support and a unique partial index to Own cash drawer events.
  - Added finance-only cash movement v2 RPC with session row locking, open-session enforcement, required positive amount/reason, actor attribution and exact-payload idempotent replay.
  - Reused the existing immutable cash drawer event table; manual cash-in and cash-out events are included in expected physical cash calculation.
  - Added a typed repository request contract and authenticated RPC mapping.
  - Added controller retry fingerprint/request ID state so an uncertain cash movement retry with identical session/type/amount/reason does not create a duplicate movement.
  - Added cash-in and cash-out dialogs in the Own Finance workspace; these are explicitly separate from customer collections/refunds.
- **Changed files:**
  - supabase/migrations/20261231032000_own_cash_movement_idempotency.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Cash movement idempotency migration: 8a14d12be0213de66ae7aeec73540758172650c6
  - Finance domain: 653dfba66dd02afd0ac1f7d69be1c6f030b4ea02
  - Repository: 26e2ce37de94a083f797e927f37b757ff4e98705
  - Controller: 8c34d686de01474b8800403736267408694a91f4
  - Finance UI: f998012f26bb0586ec7d6f946c7339e422383237
  - Activity wiring: 57d554fb6f439b23d72da57d27737297063279ea
  - Progress handoff: pending
- **Remaining work:** COD courier remittance and bank/mobile settlement remain separate non-cash ledgers. Multi-drawer attribution and variance approval remain unresolved. Legacy collection/refund rows with null channel need an immutable classification-event workflow.
- **Blockers / approvals:** Cash movement reason is mandatory. No cash variance approval hierarchy or external settlement API was inferred.
- **Next agent task:** Implement COD courier remittance and bank/mobile wallet settlement reconciliation as separate ledgers. Each settlement must reference actual collection rows, provider/batch reference, amount received, fees only where explicitly recorded, variance reason and actor. Never treat COD order totals or bank transfer screenshots as settled funds without an explicit actual settlement record. Do not run build/test/check/audit/verification.


## 43. Own Business COD courier and bank/mobile settlement reconciliation

- **Updated at:** 2026-12-31 05:45 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; non-cash collection settlement batches
- **UI/UX status:** PARTIAL_UI_UX — Own Finance workspace now lists unsettled allocations and recorded batches, and provides a batch entry dialog with explicit channel, provider, batch reference, fee, actual received amount and per-collection allocations; responsive refinement and visual verification remain.
- **Implemented in this batch:**
  - Added the explicit cod_courier collection/refund channel. It is separate from cod_cash and is never included in physical cash drawer expected balance.
  - Added immutable Own collection settlement batch, settlement item allocation and settlement event tables.
  - Added finance-only settlement recording RPC for COD courier, bank and mobile-wallet channels. Each allocation must reference an actual Own collection row whose channel matches the selected settlement type.
  - Settlement allocation is capped at each collection's unsettled balance under collection-row locks. Partial allocation across multiple batches is supported.
  - Gross allocated amount is derived only from the submitted actual collection allocations. Fee amount is manually recorded, expected net is gross minus the recorded fee, and variance is actual received minus expected net. No fee percentage or settlement amount is inferred.
  - Added request fingerprinting and idempotent replay for settlement batches; reusing a request ID with changed allocations or batch details is rejected.
  - Added finance-only read projection for unsettled collection balances and immutable settlement batch history with per-collection allocations.
  - Settlement dialog validates each allocation against the collection's remaining balance and selected channel before submission; fee defaults to an explicit zero value, never a calculated percentage.
  - Added Kotlin settlement domain models, repository RPC mapping, controller state/retry request, and Finance workspace batch form/history.
  - Extended channel constraints and channel-aware collection/refund RPCs to accept COD courier receivables while preserving the cash drawer separation.
- **Changed files:**
  - supabase/migrations/20261231033000_own_collection_settlement_batches.sql
  - supabase/migrations/20261231034000_own_cod_courier_collection_channel.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Settlement batch migration: d696d4d49c02172da6e695c8656d2340f641c241
  - Settlement idempotency fingerprint/regex correction: d35f870708509a42f09afc559c94192c1e2d6fa1
  - COD courier channel migration: 53789b12be72fa7e291b2ff793df25b6acb0f0c6
  - Settlement domain: f5462ff4c79e50a2a734cd9d7e11b7c38373dec3
  - Settlement repository: 4b9311cc29148b0be5caf1366f15cb6224139d0e
  - Settlement controller: 27ff91fc40558fab01174af3cbb8ccd5b6fea974
  - Settlement UI: 034f5c1bd273780fae9b507668f38231f73abeae; validation refinement: 273c6f700543ad2b698355d1ea87c9bad4cc1543
  - Activity wiring: 2f8f6717962d56cb5f19dd1d328e0503a414ad0e
  - Channel choices/repository updates: 70c2bc3e1497e1a22cec5268db0913cd71f250c5; 2e5dfdb8feef8023fe00222760d94e228c5800cc; 3dc388497e8bc8a51e132d5797a32840463f0a23; e2798b33f8cc4fe728670b8612b0b5f241c8cbb5; 36d94075f438c74a5cafcec8f07ce38033ebfb18
  - Progress handoff: pending
- **Remaining work:** Bank/mobile provider callback ingestion, statement import, automated matching, settlement disputes, chargebacks, provider fee evidence, multi-currency support and formal general-ledger posting remain separate workflows.
- **Blockers / approvals:** No provider settlement API, fee schedule, COD courier commission, bank transfer timing or chargeback policy was assumed. Finance manually records actual received amounts and explicit fees.
- **Next agent task:** Implement bank/mobile statement import and settlement matching with immutable source-file metadata, row-level matching to actual Own collection IDs, duplicate statement row prevention, unmatched/matched/variance states and finance actor history. Keep raw bank statement records separate from customer collection rows; never auto-mark an unmatched collection as settled. Do not run build/test/check/audit/verification.


## 44. Own Business bank/mobile statement import and reconciliation candidates

- **Updated at:** 2026-12-31 03:46 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; statement import metadata, immutable statement rows and collection matching candidates
- **UI/UX status:** NOT_IMPLEMENTED — এই batch backend contract ও database layer-এ সীমিত; import screen, CSV parser, file picker, statement review list এবং explicit settlement-confirmation UI পরবর্তী কাজ।
- **Implemented in this batch:**
  - Added Own-scoped statement import metadata with request idempotency, provider/account scope, source filename/MIME, SHA-256 source fingerprint, imported row count and actor/time attribution.
  - Added immutable source statement rows with original row number, stable row fingerprint, external transaction reference, posting timestamp, description and actual statement amount.
  - Added finance-authorized import RPC with bounded payload size, strict row/amount/reference validation, duplicate row prevention, request fingerprint protection and duplicate source-file protection within provider/account scope.
  - Added conservative exact-reference matching against actual Own customer collection records of the same payment channel. A row is classified as unmatched, ambiguous, amount_variance or matched_candidate; it is never treated as settled.
  - Matching candidates preserve the candidate collection ID and remaining unsettled balance. A statement amount exceeding the remaining balance is surfaced as amount variance rather than silently allocated.
  - Added finance-authorized import-detail retrieval RPC for source metadata and row-level match review.
  - Source imports and rows are append-only; no customer collection, settlement allocation or settlement batch is mutated by statement ingestion.
- **Changed files:**
  - supabase/migrations/20261231035000_own_collection_statement_import_matching.sql
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHA:** `5cc186ddb2cfad751ea7da607595aa487f4a993a` (migration); progress update commit recorded after this entry.
- **Remaining work:** Native CSV/XLSX statement parsing and source-file upload/storage, import/review UI, list/history projection, row-level match review, explicit allocation confirmation through the existing settlement RPC, partial allocation handling, duplicate transaction detection across distinct files, and reversal/dispute workflow remain. The current backend only stores caller-supplied source hash/metadata and parsed rows; raw file bytes are not uploaded or retained by this batch.
- **Blockers / approvals:** No bank/mobile provider file format, fee, settlement schedule, automatic payment allocation, or settlement recognition policy was inferred. Exact transaction reference produces a review candidate only; finance must explicitly confirm the actual received amount and allocation using the existing settlement workflow.
- **Next agent task:** Implement the Own Finance statement import client contract and file-to-row parser for an explicitly supported CSV format, then add a full-page finance-only import/review surface wired to the new RPC. Preserve original source metadata/hash and never mark any collection settled until an operator records an explicit actual settlement batch. Do not run build/test/check/audit/verification.


## 45. Own Finance statement CSV parser and import client/controller

- **Updated at:** 2026-12-31 06:20 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; bounded CSV ingestion and statement import review data contract
- **UI/UX status:** NOT_IMPLEMENTED — parser, repository and controller contract are now present; file picker, import form, full-page history/review UI and explicit allocation confirmation remain.
- **Implemented in this batch:**
  - Added a dependency-free UTF-8 CSV parser for the supported normalized header contract: required `external_reference`, `amount`; optional `posted_at`, `description`.
  - Added RFC4180-style quoted cell, escaped quote, CRLF and BOM handling. Parser bounds source file to 5 MB, rows to 5,000, columns to 20 and individual field size to 8,192 characters.
  - Added positive decimal validation with at most two fractional digits, bounded reference/description validation and ISO-8601 offset timestamp parsing.
  - Added SHA-256 source file fingerprint and stable per-row MD5 fingerprint including source row number. The row fingerprint is a deduplication key, not a security credential.
  - Added Own domain contracts for parsed CSV rows, statement import requests, immutable import metadata and row-level matching projection.
  - Added authenticated Supabase adapter methods for statement import and import-detail retrieval. Import response is followed by detail retrieval so both first-write and idempotent replay return the same client projection.
  - Added Own Finance controller import flow with validation, request UUID, CSV parse, import progress/error/notice state and import-detail refresh. It does not auto-settle any collection.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/OwnStatementCsvParser.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Statement import domain contract: f675eae751ffc32107ea554d08d77692f87fcbc5
  - Domain CSV row ownership correction: e2de3b77d1ffccf018ad95dc82b5ba6d3f33e05d
  - CSV parser: d85ed301568892cf888c1641c4245336d6b355b8
  - Repository RPC adapter: 8c1329300ec2ef633d0ff7a904fda984064f3543
  - Controller import flow: 72e4c7d74ff08b8f7d820e34d456627e43374f9c
  - Progress handoff: pending
- **Remaining work:** Full-page finance-only statement import and review screen, Android document picker/content resolver integration, import history pagination, row-level candidate/variance display, explicit selection/allocation confirmation using the existing settlement batch RPC, retry-safe import request persistence across process death, and duplicate transaction reference detection across distinct source files remain.
- **Blockers / approvals:** CSV provider-specific headers are not inferred. The current parser accepts only the normalized documented contract. No raw file bytes are uploaded or retained; only caller-supplied filename/MIME, SHA-256 and parsed rows are stored. No match candidate is treated as a settlement.
- **Next agent task:** Implement the full-page Own Finance Statement Import & Review UI with Android document picker, provider/channel/account metadata, parsed row preview and matching state display. Wire its callbacks to the new controller methods; preserve the existing Own Finance page and use the existing explicit settlement workflow for actual allocations. Do not run build/test/check/audit/verification.


## 46. Own Finance full-page statement import and review UI

- **Updated at:** 2026-12-31 06:55 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; Android CSV selection and statement review surface
- **UI/UX status:** PARTIAL_UI_UX — dedicated full-page Own Finance statement screen, file selection, import metadata, history lookup and row-level review projection implemented. Explicit review-to-settlement allocation selection, history pagination and final visual refinement remain.
- **Implemented in this batch:**
  - Added a dedicated full-page `OwnStatementImportView` with Finance back navigation, settlement channel selection, provider/account metadata, CSV file selection, import action, existing import ID lookup and row-level result cards.
  - Added row status summaries for matched candidates, ambiguous references, amount variances and unmatched rows. Candidate collection ID and remaining unsettled amount are visible where available.
  - Added a clear safety boundary in the UI: import/matching does not post a payment, allocate a collection or mark any collection settled.
  - Added Own Finance entry point to the full-page statement import screen without changing the existing expense, collection, cash drawer or settlement views.
  - Wired screen callbacks to the statement import controller and live state rendering.
  - Added Android document picker integration with CSV-oriented MIME hints, content resolver filename retrieval and bounded stream reading (5 MB maximum) before passing bytes to the parser.
  - Rechecked permission at file-result handling and at statement page entry using the existing Own Finance permission action.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Full-page statement import UI: e2ee2c421a3269dc77423ae3dd94e87c23566551
  - Own Finance navigation entry: c3680cfe79753e99353fa83cf934be4ff1ed19fc
  - Activity state wiring: f7f3b58f6415814f93463a02168482aaf8239aaf
  - Full-page navigation and bounded file reader: 0b7cd78daf0923fc5581076dfcba396f593e6a39
  - Document picker result handling: 66cf4de31e61205088a54974eafc20ffb7dab750
  - UI wording refinement: recorded after this handoff entry
  - Progress handoff: pending
- **Remaining work:** Review candidate rows and explicitly select allocations to the existing settlement batch form; preserve import request IDs across process death; add import history pagination/search; detect duplicate transaction references across separate statement files and surface cross-import collision states; add statement dispute/chargeback workflow and evidence attachments. Current review screen is intentionally read-only after import.
- **Blockers / approvals:** Provider-specific CSV schemas, statement fee recognition and settlement policy remain unspecified; only normalized CSV headers are supported. No raw statement file is uploaded to storage. No bank/mobile provider API or automatic settlement recognition was added.
- **Next agent task:** Implement row-level explicit collection allocation selection from an imported statement, with channel and remaining-balance validation, then pass only operator-confirmed allocations into the existing `admin_record_own_collection_settlement` workflow. Preserve actual received amount, fee, variance reason and actor attribution. Never auto-settle from a match candidate. Do not run build/test/check/audit/verification.


## 47. Own statement candidate-to-settlement explicit allocation workflow

- **Updated at:** 2026-12-31 07:25 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; statement row review and operator-confirmed settlement allocation
- **UI/UX status:** PARTIAL_UI_UX — imported statement rows now expose candidate selection and allocation amounts, and the explicit settlement batch form is connected to the existing Own settlement controller/RPC. History pagination, post-settlement row projection, dispute/evidence handling and visual refinement remain.
- **Implemented in this batch:**
  - Added a follow-up database projection migration exposing the persisted statement settlement channel in import detail, so a reviewed import cannot be settled against a different channel.
  - Added the settlement channel to the Own statement import domain model and repository mapping.
  - Added per-row selection controls only for exact-reference `matched_candidate` rows with a known candidate collection and remaining balance. Unmatched, ambiguous and amount-variance rows cannot be selected.
  - Added operator-editable allocation amount per selected row. Client validation requires positive amounts with at most two decimals and prevents an allocation from exceeding the candidate remaining balance.
  - Added duplicate candidate collection selection prevention within one imported statement review.
  - Added batch reference, actual recorded fee, actual received amount and settlement reason inputs. Fee remains operator-entered; no rate or value is inferred.
  - Connected selected allocations to the existing `recordCollectionSettlement` flow. The existing server-side settlement RPC remains the authority for channel matching, locked remaining-balance checks, idempotency, actual received amount, fee, variance and actor attribution.
  - Preserved row selection UI during settlement state changes and surfaced settlement saving/error/success status on the review page.
  - Statement import itself remains append-only and does not mutate collection/settlement state. Only explicit operator submission creates a settlement batch.
- **Changed files:**
  - supabase/migrations/20261231036000_own_statement_import_channel_projection.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Channel projection migration: e6a5564a7911bbc3c127c3281f314b7a56ae33d7
  - Domain channel: 0fe09ff6be0d04a32f2071e5d72e514159e211f3
  - Repository channel mapping: d1a38cbad6857f4ed8809684561355ab0ff75e7f
  - Explicit allocation UI: 907ccf34b4726527efbd5640f8c9dbf683bb2238
  - Activity settlement callback: 92bdf24632968041e57d159fa3c648c2af7eab79
  - Selection preservation/status: 781c9508a830b7b5d7f76b6bb0701feae3a1ca47
  - Progress handoff: pending
- **Remaining work:** Cross-import duplicate transaction reference detection and collision states, persisted idempotency retry request ID after process death, import history list/search/pagination, post-settlement allocation status projection, dispute/chargeback evidence and reversal flow remain.
- **Blockers / approvals:** No bank/mobile fee schedule or automatic recognition policy is assumed. Actual settlement is recorded only through existing explicit finance batch workflow. The current candidate match is exact-reference-only and requires manual operator review.
- **Next agent task:** Add cross-import transaction-reference collision detection without mutating imported source rows, expose collision status in import review and prevent ambiguous duplicate statement transactions from being allocated twice. Keep the underlying customer collection and settlement ledger immutable except through the existing settlement/reversal contracts. Do not run build/test/check/audit/verification.


## 48. Own statement cross-import duplicate reference collision protection

- **Updated at:** 2026-12-31 08:05 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; duplicate transaction reference prevention across imported statement sources
- **UI/UX status:** PARTIAL_UI_UX — row-level collision status and summary count are surfaced; dedicated collision-group drill-down, history search and operator resolution workflow remain.
- **Implemented in this batch:**
  - Added Own-scoped append-only collision history table keyed by normalized channel/provider/account/reference group and statement row.
  - Added an after-insert detector on immutable statement source rows. A repeated transaction reference in the same or another import under the same channel/provider/account scope creates collision history for every involved row without updating or deleting source records.
  - Added immutable collision history trigger and restricted direct table access.
  - Updated the finance-authorized import detail projection to dynamically override a colliding source row's review status to `duplicate_reference_collision` and return an explanatory manual-review note.
  - Existing UI selection remains limited to `matched_candidate`, so a collision row cannot be selected for settlement even when an exact collection candidate was initially found.
  - Added duplicate collision count and row-level collision label to the statement review UI.
- **Changed files:**
  - supabase/migrations/20261231037000_own_statement_cross_import_reference_collisions.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Cross-import collision migration: f65d4c1cf15767339e0f3c84a6b96fd7051ea744
  - Collision review UI: d60c90c48824a6e7122545ddffd61ec295648d4d
  - Progress handoff: pending
- **Remaining work:** Collision group drill-down across multiple import IDs, import history list/search/pagination, safe operator resolution/reclassification workflow, process-death-safe import idempotency and evidence/dispute/reversal workflow remain.
- **Blockers / approvals:** A repeated reference in the same provider/account/channel scope is conservatively treated as a collision, even if the provider legitimately reuses references. No collision is automatically resolved and no source row is modified. Finance must resolve the ambiguity before any settlement allocation.
- **Next agent task:** Implement an Own Finance statement import history query with pagination/search and a collision-group drill-down that shows all involved import/row metadata. Keep the collision/source tables immutable and require a separate auditable operator decision before any candidate becomes eligible for settlement. Do not run build/test/check/audit/verification.


## 49. Own statement import history pagination and collision-group drill-down

- **Updated at:** 2026-12-31 08:45 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; statement history and duplicate-reference investigation
- **UI/UX status:** PARTIAL_UI_UX — paginated history search, import detail navigation and cross-import collision group drill-down are wired into the full-page review screen; collision decision/audit workflow and final visual refinement remain.
- **Implemented in this batch:**
  - Added finance-only paginated statement history RPC with provider, account, file name, SHA-256 and channel search, stable imported-at/ID ordering, bounded page size and collision row counts.
  - Added finance-only collision group RPC that returns all colliding statement rows across imports, including source file, import ID, provider/account/channel scope, row number, external reference, amount, candidate and detection/import timestamps.
  - Added typed Own Finance history summary/page and collision group domain models.
  - Added authenticated repository mapping for history pages and collision group detail.
  - Added controller state and pagination for history search/load-more, plus collision-group retrieval with loading/error state.
  - Added history search and paginated import cards to the statement review page. Each import can be opened for row-level review.
  - Added a row-level collision drill-down action that displays all rows/imports sharing the normalized provider/account/channel/reference collision group. The operator can navigate to each source import.
  - History and collision queries remain read-only. Imported source and collision records remain immutable.
- **Changed files:**
  - supabase/migrations/20261231038000_own_statement_history_and_collision_group_queries.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - History and collision RPC migration: 302d78f5c4735ecfc0e626ffa0bdc731237118f3
  - Domain history/collision models: 94bab2ff851152fce3dd7ed84182a714d7c3159a
  - Repository history/collision adapter: 518ffa606095c22b1a700442c981676af2e74caf
  - Controller history/collision state: b737c8f400b1e0b41bdbd156d3a0886f7f936fa8
  - Review history/collision UI: 2f8633158d4b251685f302458d3b436f68911432
  - Activity wiring: 9e67a6c23aa81207fb8b3248a2403bc12efc9340
  - Progress handoff: pending
- **Remaining work:** Collision resolution/approval and audit event, process-death-safe import idempotency request persistence, raw statement evidence storage, dispute/chargeback/reversal, and provider-specific parser formats remain.
- **Blockers / approvals:** Collision rows are never auto-resolved. A repeated transaction reference remains blocked from settlement selection until an explicit governed resolution workflow exists. Provider-specific CSV formats are not inferred.
- **Next agent task:** Implement a finance-authorized, auditable collision resolution workflow that records operator decision and evidence/reason without modifying original statement rows. A collision may be cleared from settlement eligibility only after a deliberate resolution record and re-evaluation of the exact candidate. Do not run build/test/check/audit/verification.


## 50. Own statement collision resolution and reversal governance

- **Updated at:** 2026-12-31 09:25 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; auditable duplicate-reference collision decision and settlement eligibility
- **UI/UX status:** PARTIAL_UI_UX — collision group detail now exposes canonical selection, decision reason, evidence reference, immutable event history and resolution reversal controls. Final visual refinement and broader audit timeline remain.
- **Implemented in this batch:**
  - Added append-only Own collision resolution event ledger with idempotent request IDs, request fingerprints, collision group fingerprint, event type, canonical statement row, reason, evidence reference, actor and timestamp.
  - Added finance-only resolve RPC. It requires a collision-group member, a valid exact-reference matched candidate, non-empty reason and evidence reference. A single row is selected as canonical; source rows remain immutable.
  - Added finance-only reverse-resolution RPC. Reversal is a new immutable event with reason/evidence, not an update/delete of the original decision.
  - Added database trigger serialization using transaction-scoped advisory locks to prevent concurrent resolve/reverse transitions from creating conflicting active decisions.
  - Updated import detail projection so an explicitly selected canonical row can return to its original `matched_candidate` status. Other rows remain `duplicate_reference_collision`; reversing a resolution makes the group unresolved again.
  - Updated collision group projection with active resolution state, canonical row ID and complete immutable decision event history.
  - Added typed resolution event/domain contracts, repository RPC adapters and controller methods with request fingerprint/request ID reuse for same-payload retry.
  - Added UI controls to select a valid canonical row, require decision reason and evidence reference, view resolution/reversal events and reverse an active decision. Only the canonical candidate can become selectable for the existing settlement batch form.
- **Changed files:**
  - supabase/migrations/20261231039000_own_statement_collision_resolution_events.sql
  - supabase/migrations/20261231040000_own_statement_resolved_candidate_projection.sql
  - supabase/migrations/20261231041000_own_statement_collision_resolution_concurrency_guard.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Collision resolution/reversal migration: db49dc12d7c5474bf795df043982ab2f0796805a
  - Resolved candidate projection: b1da2e1c0e91ea7214076bbce0a61a8a6ac07b2e
  - Domain event contract: 68943f530d9a51cb9de2ab29596a4b3645de85f4
  - Repository decision RPCs: 29b05ae047eaa8d7eea97d2c74db27f310fb9519
  - Controller decision/retry flow: 6864bc253f3b0e40cf742c8c832d4351e827abcf
  - Resolution UI: 69a684234f9612d3cb8b90bd139b563eaadac29a
  - Activity wiring: 5a10bac534556180f057ffe8cd1e5cf32226b913
  - Active import projection refresh: 431c5ed38b35ed2aa1e67e94e878c360b6b0905e
  - Concurrency guard: 2df5f97d91340d168574d26ea046b2d681ea20be
  - Progress handoff: pending
- **Remaining work:** Persist statement import request ID and payload fingerprint across process death; import retry reconciliation; raw statement evidence storage; statement disputes/chargebacks and accounting reversal; collision resolution approver hierarchy if required by finance governance.
- **Blockers / approvals:** Resolution requires an evidence reference and a reason, but the referenced evidence file itself is not uploaded or retained by this batch. No bank/provider-specific reference reuse policy is inferred. A reversal reopens the collision group and blocks all rows again.
- **Next agent task:** Implement process-death-safe statement import retry identity/payload retention and duplicate-source replay handling. Preserve the same request ID for identical retries, prevent changed payload reuse, and safely reconcile a previously committed import by source fingerprint without creating duplicate source rows. Do not run build/test/check/audit/verification.


## 51. Own statement import retry reconciliation across Android process recreation

- **Updated at:** 2026-12-31 10:10 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; statement import idempotency and duplicate source replay
- **UI/UX status:** PARTIAL_UI_UX — import history refreshes after successful import/replay; explicit unknown-outcome retry guidance and process restoration messaging remain.
- **Implemented in this batch:**
  - Updated the finance-only statement import RPC to reconcile a retry by exact provider/account/source SHA-256 when a new request UUID is generated after app process recreation.
  - The RPC locks the existing import row and compares normalized row count plus ordered row number, row fingerprint, external reference, description and numeric amount before returning the existing import detail.
  - Reusing a source hash with a different settlement channel or changed parsed rows is rejected. A changed request payload cannot silently reuse an existing import.
  - Added an `ON CONFLICT DO NOTHING` race-safe insert path and a post-conflict payload comparison so concurrent identical imports converge on one immutable import record.
  - Existing same-request-ID fingerprint protection remains intact. The client does not need to persist raw statement bytes or sensitive parsed rows locally to recover a lost response.
  - Controller refreshes paginated import history after a new import or exact-source replay.
- **Changed files:**
  - supabase/migrations/20261231042000_own_statement_source_fingerprint_retry_reconciliation.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Source fingerprint retry migration: eba830437b692a860e4abfe7130769190a1343c3
  - Controller history refresh: c487f3a57769fde97c46a0546dac529fa79e8568
  - Progress handoff: pending
- **Remaining work:** User-visible uncertain-outcome retry message and explicit same-file retry button, raw source file evidence storage with retention controls, provider-specific CSV formats, dispute/chargeback/reversal workflow, and process restoration of unsent draft metadata remain.
- **Blockers / approvals:** Retry recovery requires the operator to reselect the same source file and use the same provider, account reference and settlement channel. The server source hash is caller-supplied; the native client computes SHA-256 from selected file bytes. No raw statement content is stored on device or uploaded to storage by this batch.
- **Next agent task:** Add statement evidence attachment upload/storage with private Own-scoped access, SHA-256 verification and retention metadata, then link the evidence object to import and collision decision audit records. Keep evidence private and never expose public object URLs. Do not run build/test/check/audit/verification.


## 52. Own statement private evidence storage and SHA-256 verification

- **Updated at:** 2026-12-31 11:35 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; private statement source evidence, collision decision proof and evidence retrieval
- **UI/UX status:** PARTIAL_UI_UX — full-page evidence picker/upload, verification status, evidence listing, temporary private open action and collision-evidence ID selection are implemented. Evidence archive/retention workflow and final visual refinement remain.
- **Implemented in this batch:**
  - Added a private Supabase Storage bucket scoped to Own statement evidence, with a 10 MB cap and allowlisted PDF/JPEG/PNG/WebP/CSV/text MIME types.
  - Added Storage RLS insert/select policies that require Own Finance permission and a real Own statement import in the object path. Added delete policy only for unregistered orphan objects; registered evidence objects cannot be deleted through the user session.
  - Added immutable Own statement evidence metadata table with import/collision group scope, evidence type, filename/MIME/size, SHA-256, private object path, description, verified timestamp, actor and creation time.
  - Added a service-role-only registration RPC. Only the server-side verification function can register evidence metadata; authenticated clients cannot call the privileged registration endpoint directly.
  - Added Edge Function `own-statement-evidence-verify`. It validates the caller JWT and finance access via the protected import RPC, downloads the uploaded object under the caller's Storage RLS, recomputes SHA-256 from the stored bytes, compares the expected digest and only then registers metadata through the service-role-only RPC.
  - Added deterministic evidence request IDs and deterministic content-addressed object paths. Retrying the same file after an uncertain upload/registration response reconciles the existing object and replays the same metadata request.
  - Added authenticated Android repository upload, verification invocation, evidence listing and 120-second signed URL generation. Public bucket access and public URLs are not used.
  - Added typed evidence domain model and controller upload/list state.
  - Added evidence picker and bounded 10 MB content reader to the Own statement review page. The UI shows MIME, size, SHA-256 and server verification timestamp; file open uses a short-lived private signed URL.
  - Added collision-support evidence selection. Collision resolve/reverse RPCs now require a verified `collision_support` evidence ID belonging to the same collision group; resolve additionally requires the evidence to belong to the selected canonical row's import.
  - Corrected the authenticated request declaration so its existing binary body support is represented as a normal data-class member and can carry Storage upload bytes through the shared authenticated transport.
- **Changed files:**
  - supabase/migrations/20261231043000_own_statement_private_evidence_storage.sql
  - supabase/migrations/20261231044000_own_statement_evidence_storage_scope_policy.sql
  - supabase/migrations/20261231045000_own_statement_collision_evidence_reference_guard.sql
  - supabase/functions/own-statement-evidence-verify/index.ts
  - app/src/main/java/com/mmbazaar/admin/core/auth/AuthenticatedSupabaseRestGateway.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** Evidence review/archive/restore and retention policy, explicit collision resolution event evidence linkage as a typed FK rather than reference text, multi-file evidence browsing/search, statement dispute/chargeback and settlement reversal workflows remain.
- **Blockers / approvals:** No legal retention duration or automatic deletion policy was invented. Evidence is private and immutable; only unregistered orphan objects can be deleted. Storage verification function requires the existing Supabase Edge Function runtime secrets `SUPABASE_URL`, `SUPABASE_ANON_KEY` and `SUPABASE_SERVICE_ROLE_KEY`; no secrets are embedded in source.
- **Next agent task:** Add evidence review/archive lifecycle with append-only events, explicit reason/actor attribution, restore path, and a policy-controlled retention configuration without automatically deleting evidence. Do not run build/test/check/audit/verification.


## 53. Own statement evidence review, archive and retention lifecycle

- **Updated at:** 2026-12-31 12:40 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; evidence governance and retention metadata
- **UI/UX status:** PARTIAL_UI_UX — evidence accept/reject, archive/restore, immutable event history and configurable retention metadata are available on the statement review page. Final interaction polish and broader audit reporting remain.
- **Implemented in this batch:**
  - Added append-only evidence review event ledger with request idempotency, prior/new status, decision note, actor and timestamp.
  - Added finance-only review transitions: submitted → accepted/rejected; accepted/rejected → archived; archived → prior accepted/rejected status through a separate restore event.
  - Added row locking and expected-status checks so stale or concurrent review actions cannot silently overwrite newer decisions.
  - Added a configurable Own statement evidence minimum-retention policy with an immutable policy change event ledger, actor attribution and mandatory reason. No default legal retention duration was invented.
  - Retention policy reports `automatic_deletion_enabled=false`; the setting records a minimum retention requirement only. No storage object is automatically deleted.
  - Updated evidence detail RPC to return current status, active archive timestamp and immutable event history. Restore clears the active archive marker in the projection while preserving the archive event in history.
  - Added typed evidence event and retention policy domain models, repository RPC methods and controller actions with deterministic request IDs for same-payload retry.
  - Added UI controls for evidence accept/reject, archive/restore, decision reasons, event history, policy configuration, policy event history and explicit no-auto-delete notice.
- **Changed files:**
  - supabase/migrations/20261231046000_own_statement_evidence_review_archive_retention.sql
  - supabase/migrations/20261231047000_own_statement_evidence_archive_projection_fix.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** Typed FK from collision decision events to evidence records, collision evidence review gating (currently a verified upload is required but the evidence review status is not yet required), evidence policy enforcement in any future purge workflow, statement disputes/chargebacks, settlement reversals and final visual refinement remain.
- **Blockers / approvals:** Retention is a configurable minimum hold period only. No deletion or purge workflow is enabled. Finance review status does not change the evidence file bytes or any collection/settlement balance.
- **Next agent task:** Link collision decision events to evidence using a typed foreign key and require evidence to be accepted before collision resolution/reversal. Add evidence scope and status checks server-side; preserve the immutable evidence reference and event trail. Do not run build/test/check/audit/verification.


## 54. Typed and accepted evidence enforcement for collision decisions

- **Updated at:** 2026-12-31 13:20 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; collision decision evidence integrity
- **UI/UX status:** PARTIAL_UI_UX — collision resolution/reversal now accepts only an approved private evidence record; evidence cards expose the ID only after evidence review acceptance.
- **Implemented in this batch:**
  - Added a typed nullable `evidence_id` foreign key to immutable collision resolution events. Existing historical text references remain preserved; new decisions store both the FK and the reference ID.
  - Updated collision resolve/reverse RPCs to parse a UUID evidence ID and require a `collision_support` evidence row with the exact collision group scope.
  - Resolve additionally requires the evidence import to match the selected canonical statement row's import.
  - Both resolve and reverse now require the evidence record's latest review status to be `accepted`. Submitted, rejected or archived evidence cannot authorize a collision decision.
  - Updated collision group projection to return typed evidence IDs in the immutable decision event history.
  - Added evidence ID to the collision resolution domain/event mapping.
  - Updated UI so only accepted collision-support evidence can be selected as the decision evidence ID; collision event history displays the typed evidence ID.
- **Changed files:**
  - supabase/migrations/20261231048000_own_statement_collision_accepted_evidence_fk.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** Evidence review role separation/second-person approval, evidence export package, dispute/chargeback and settlement reversal workflows, and final visual refinement remain.
- **Blockers / approvals:** Current acceptance uses the existing finance permission gate; no separate approver hierarchy or two-person policy was invented. Collision resolution is still an append-only decision and reversal event; the underlying statement source rows remain immutable.
- **Next agent task:** Implement Own statement dispute/chargeback case management and controlled settlement reversal integration, using immutable case/event records and evidence links. Never directly edit or delete collection allocations; use approved reversal contracts only. Do not run build/test/check/audit/verification.


## 55. Own statement dispute and chargeback case management

- **Updated at:** 2026-12-31 14:10 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E07 Own Finance; statement discrepancy, duplicate-reference, fee variance and chargeback cases
- **UI/UX status:** PARTIAL_UI_UX — dispute intake, case status workflow, event history and private evidence linking are integrated into statement import review. Search/queue pagination, case assignment and final visual refinement remain.
- **Implemented in this batch:**
  - Added immutable Own statement dispute case records linked to the source import and exact statement row, with optional candidate collection reference.
  - Added supported case categories: duplicate reference, amount mismatch, missing collection, unrecognized transaction, fee variance, chargeback and other.
  - Added append-only case event ledger with opened, under-review, resolved and rejected transitions, request idempotency, expected-status checks, actor and reason.
  - Allowed only explicit status transitions: open → under_review/resolved/rejected; under_review → resolved/rejected. No silent reopen or financial action is available.
  - Added immutable dispute-evidence links. Evidence must belong to the same Own statement import and cannot be archived when linked.
  - Added finance-authorized create, update, evidence-link and case-detail RPCs, plus repository/domain/controller integration.
  - Added row-level dispute/chargeback intake from statement review cards, case list/status controls, event history and selected-case evidence attachment controls.
  - Added explicit UI notice and backend separation: dispute status never reverses settlement batches, changes collection balances or mutates payment records.
- **Changed files:**
  - supabase/migrations/20261231049000_own_statement_dispute_cases.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** Dispute queue search/pagination, case assignment/escalation, evidence export bundle, settlement reversal/chargeback posting, refund-to-settlement reconciliation and final UI refinement remain.
- **Blockers / approvals:** Existing Own settlement batches and allocations are immutable. The repository contains customer return/refund recording, but no approved settlement-batch reversal/chargeback accounting contract. No reversal RPC, ledger offset, negative allocation or automatic refund/chargeback posting was invented. Cases are operational/audit records only until an explicit financial reversal policy is approved.
- **Next agent task:** Continue the remaining Own/Supplier/Reseller feature-completeness work from the Master Blueprint and current handoff. Prioritize settings/security and independent ledger completeness; do not implement settlement reversal without an approved business rule. Do not run build/test/check/audit/verification.


## 56. Central Settings & Admin Control Center foundation

- **Updated at:** 2026-12-31 15:05 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** E15 Platform reliability/security foundation; Master Blueprint Section 38 settings control center
- **UI/UX status:** FOUNDATION_IMPLEMENTED — Parent, Own, Supplier ও Reseller scope-এর পৃথক Settings root, category search, full-page category detail, typed setting metadata এবং capability status UI যুক্ত হয়েছে। Actual settings persistence/edit/approval/history এখনো feature-owned contracts ছাড়া সক্রিয় নয়।
- **Implemented in this batch:**
  - Added versioned route metadata and full-page screen contracts for Parent Settings and each of the three independent Business Settings scopes.
  - Added a scope-owned `SettingsCategoryRegistry` with stable category/setting IDs, owning feature, value type, permission, sensitivity, validation summary and explicit availability state.
  - Parent Settings categories include account/profile, people/roles, activity/audit, global overview, security/session/device, integration registry, data governance/privacy, locale/appearance, maintenance/release and AI governance.
  - Own, Supplier and Reseller each have separate category inventories. Supplier/Own commercial and finance settings that need approved policy are explicitly marked `NEEDS_POLICY`; unsupported settings are `NOT_IMPLEMENTED`.
  - Added full-page Settings Control Center Activity with scope label, capability summary, category search, category detail pages, typed setting-contract metadata and explicit read-only/unavailable states.
  - Added Parent Settings menu entry and separate Settings entries in Own, Supplier and Reseller business drawers.
  - Added parent-to-business scope shortcuts that open only the selected business's own Settings root.
  - Added linked navigation from Parent Settings to existing Profile, People & Permissions, Activity & Alerts and Global Overview features.
  - Added linked navigation from Reseller Settings to its existing profile, approved catalogue, policy, orders and settlement feature pages.
  - Added manifest registration and pending-route support for linked Reseller feature pages.
  - No generic global key/value settings table or cross-business policy store was introduced. No fake Save, Reset, Test Connection or approval controls are exposed.
  - Recently changed and pending approval panels explicitly state that a Settings-specific event/approval store is not yet configured; operational activity is not misrepresented as settings history.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt
  - app/src/main/AndroidManifest.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** Feature-owned typed setting persistence and validation, settings change events/history, approval lifecycle, conflict/rollback handling, actual locale/theme preference persistence, MFA/session/device management, integration registry/secret references, security incident register and policy-approved business settings remain.
- **Blockers / approvals:** Tax, fees, pricing, discount, supplier markup, reseller margin, delivery allocation, payout, refund and approval rules remain `NEEDS_POLICY` until an approved business rule exists. No settings values were invented or written to a shared store.
- **Next agent task:** Continue P0 identity/security and audit foundation from the Master Blueprint: inspect the current auth/session coordinator and backend schema, then implement only missing server-enforced session/device inventory, revocation and access-event capabilities without changing existing sign-in behavior. Do not run build/test/check/audit/verification.


## 57. Parent session security: current session metadata and revoke-other-sessions

- **Updated at:** 2026-12-31 16:20 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** P0 Identity & Security; Parent Settings → Security, Sessions & Devices
- **UI/UX status:** PARTIAL_IMPLEMENTED — current authenticated session metadata, assurance/auth-method display, refresh and revoke-other-sessions action are available. Per-device inventory, MFA enrollment/recovery and per-device revoke remain unavailable.
- **Implemented in this batch:**
  - Added an auth-domain session metadata contract exposing only the current JWT's session ID, issue/expiry timestamps, AAL and AMR method names. Access/refresh tokens are never returned to Presentation.
  - Implemented session metadata extraction inside `SupabaseAuthClient` from the already encrypted token store. JWT payload is used for display only; it is not used as a substitute for server authorization.
  - Added serialized coordinator operations for current session metadata and revoking other sessions.
  - Added Supabase Auth `scope=others` request with normal token refresh/retry behavior. It revokes other sessions while preserving the current device session.
  - Changed ordinary app sign-out to explicitly use `scope=local`, preventing a normal sign-out action from accidentally terminating every device session.
  - Updated Parent Settings security category with current-session metadata and revoke-other-sessions capability; per-device inventory and MFA administration remain explicitly unavailable.
  - Added confirmation UI, session ID masking, issue/expiry, assurance level, authentication methods, action result and provider behavior notice.
  - Explicitly documents that revoked access JWTs may remain valid until their expiry; refresh-token revocation does not retroactively invalidate already issued JWTs.
  - Does not fabricate device names, IP addresses, locations or per-device records. The supported Supabase Auth client API does not provide a per-device session listing surface; the app uses the documented `others` revocation scope only.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/core/auth/AdminAuthContracts.kt
  - app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionCoordinator.kt
  - app/src/main/java/com/mmbazaar/admin/core/auth/SupabaseAuthClient.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** MFA enrollment/challenge/recovery, per-device session inventory through a supported provider surface, session lifetime/inactivity policy visibility, account recovery controls, app-side security incident log and role-separated security administration remain.
- **Blockers / approvals:** Supabase Auth access JWTs remain valid until expiry after refresh-session revocation; immediate per-request JWT invalidation would require explicit session_id validation on every sensitive server operation or a provider-supported mechanism. No such global policy was added in this batch. Supabase project-level session timebox/inactivity values are not exposed as an app-editable setting and were not guessed.
- **Next agent task:** Inspect current MFA provider configuration and Auth factor API support. Implement MFA factor status/enrollment/challenge only where project configuration and recovery policy are explicit; otherwise expose readiness/availability without fake controls. Preserve existing sign-in and token refresh behavior. Do not run build/test/check/audit/verification.


## 58. MFA factor readiness visibility (read-only)

- **Updated at:** 2026-12-31 17:05 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** P0 Identity & Security; Parent Settings → Security, Sessions & Devices
- **UI/UX status:** READ_ONLY_IMPLEMENTED — current AAL and verified/unverified factor metadata are displayed. Enrollment, challenge/verify, unenroll and mandatory enforcement are intentionally not exposed.
- **Implemented in this batch:**
  - Added auth-domain MFA factor/status models with factor ID, type, verified state, friendly name, creation time and current assurance level. No TOTP secret, QR secret or recovery material is returned to Presentation.
  - Added authenticated Supabase Auth factor-list retrieval via the user's session and token refresh boundary.
  - Added coordinator exposure for MFA status.
  - Updated Parent Settings security registry to distinguish available factor-status visibility from policy-gated enrollment/recovery.
  - Added MFA status panel with current AAL, verified/unverified counts and per-factor metadata.
  - Added refresh action and explicit warning that current sign-in flow does not yet pause at AAL1 for a TOTP challenge.
  - No factor enrollment, deletion, recovery code, lockout, mandatory MFA or account-recovery behavior was invented.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/core/auth/AdminAuthContracts.kt
  - app/src/main/java/com/mmbazaar/admin/core/auth/SupabaseAuthClient.kt
  - app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionCoordinator.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** AAL1 → AAL2 sign-in challenge gate, TOTP enrollment/verification, factor removal after AAL2 reauthentication, recovery/backup factor policy, account lockout/recovery support, role-specific MFA enforcement and server-side AAL restrictive policies remain.
- **Blockers / approvals:** Supabase supports TOTP factor enrollment and challenge/verify, but recovery codes are not supported by its MFA API. The project has no approved recovery-factor, lockout, mandatory-enforcement or account-recovery policy. Therefore this batch only reports status and does not enroll, remove or enforce factors.
- **Next agent task:** Implement the complete MFA sign-in gate only after defining an approved recovery path. Until that approval exists, continue P0 security hardening that does not alter sign-in semantics, including auth audit visibility and session/security event correlation. Do not run build/test/check/audit/verification.


## 59. Parent security action audit and session correlation

- **Updated at:** 2026-12-31 18:00 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** P0 Identity & Security; Parent Settings → Security audit
- **UI/UX status:** PARTIAL_IMPLEMENTED — immutable audit events for successful revoke-other-sessions actions are visible with actor, masked session correlation, timestamp and action detail.
- **Implemented in this batch:**
  - Added a private-schema security event ledger with immutable rows, request idempotency, actor attribution, session ID correlation and timestamps.
  - Added Parent Admin-only RPCs to append and read security events. Direct table access is revoked; write permission is enforced with the server-side `private.can_manage_staff()` predicate.
  - Restricted the event vocabulary to the action currently supported by the app: `other_sessions_revoked`. No unimplemented MFA/device action is recorded.
  - After Supabase Auth confirms `scope=others` revocation, the authenticated client records the event using the still-active current session. If audit persistence fails, the client reports that sessions were revoked but the audit event could not be saved.
  - Added authenticated read of the latest 50 security events and typed domain mapping.
  - Added Security Settings audit history panel with event type, actor, masked session ID, detail and refresh action.
  - Added security audit history to the typed Settings capability registry.
  - No direct reads from Supabase internal `auth.sessions` or `auth.audit_log_entries` tables were introduced. The app-owned event ledger records only actions performed by this application.
- **Changed files:**
  - supabase/migrations/20261231050000_admin_security_event_ledger.sql
  - app/src/main/java/com/mmbazaar/admin/core/auth/AdminAuthContracts.kt
  - app/src/main/java/com/mmbazaar/admin/core/auth/SupabaseAuthClient.kt
  - app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionCoordinator.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit references:** See the main-branch Git history for the changed paths below; unverified commit hashes are intentionally omitted.
- **Remaining work:** Broader app security event vocabulary, failed-login visibility from a supported provider API, security incident response workflow, event export and pagination remain.
- **Blockers / approvals:** Supabase provider audit logs and internal session tables are not queried directly by this application. This ledger is explicitly app-owned and covers only the revocation action invoked here; it is not a complete Supabase Auth audit-log replacement.
- **Next agent task:** Continue feature completeness in the remaining business scopes and Parent settings. Prioritize Supplier Business finance/fulfilment gaps and independent settings/data boundaries; preserve the existing Supplier and Reseller ledger separation. Do not run build/test/check/audit/verification.


## 60. Supplier Business actual delivery expense recording

- **Updated at:** 2026-12-31 19:10 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Supplier Business → Finance → Actual Delivery Expense Ledger
- **UI/UX status:** IMPLEMENTED — Supplier Finance page now has a dedicated actual delivery expense entry flow with supplier/order attribution, payment metadata, confirmation and refreshed ledger view.
- **Implemented in this batch:**
  - Added Supplier Finance domain action for recording actual delivery expense.
  - Added idempotent repository implementation using a deterministic request UUID derived from the exact supplier/order/amount/payment method/reference/note payload.
  - Added `admin_record_supplier_delivery_expense_v2` RPC with finance authorization, exact order-time supplier attribution validation, bounded field lengths, request fingerprint protection and safe concurrent retry behavior.
  - Added request ID/fingerprint columns to existing Supplier delivery expense records and backfilled legacy records without altering their amounts or attribution.
  - Made Supplier delivery expense rows append-only; direct update/delete is rejected. No correction/offset workflow is invented.
  - Revoked the legacy non-idempotent write RPC entry point; new writes must use v2.
  - Added Supplier Finance UI dialog with supplier selection, order ID, actual amount, optional payment method/reference/note, explicit confirmation and ledger refresh.
  - UI explains that this is the Supplier's real fulfilment expense, not customer delivery charge, COD collection or supplier commission.
- **Changed files:**
  - supabase/migrations/20261231051000_supplier_delivery_expense_idempotency.sql
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierFinance.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierFinanceRepository.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierFinanceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Verified commit SHAs:**
  - Migration: dad4cdb9a69fdee2fb2388fae1d98116b0104df4
  - Domain: df4e5382f64e22e5ee350a4af129201bde059233
  - Repository: c0f9a42a7e9c3e84f7a5f1af7fdcf9b32896081e
  - UI: cb8d7aa087fb311b6ef3b7bece610efa31a2b8f4
  - Progress update: 91f90b55f413fc7234fb834bd11d90159d58f7e3
- **Remaining work:** Supplier order acknowledgement/lifecycle, partial fulfilment/GRN, quality/return workflow, remittance dispute, delivery expense correction/offset and Supplier settings persistence remain.
- **Blockers / approvals:** Supplier order lifecycle transitions remain disabled by the existing tracking migration until a transition policy is approved. This batch does not change supplier_order_status, customer order status, commission, payable, receivable or settlement amounts.
- **Next agent task:** Continue Supplier fulfilment only with approved status/receiving policy. Inspect existing supplier order snapshot and receipt/return schemas; implement read-only fulfilment visibility and evidence capture before any lifecycle transition or stock posting. Do not run build/test/check/audit/verification.


## 61. Supplier fulfilment private evidence capture

- **Updated at:** 2026-12-31 20:10 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Supplier Business → Orders & Fulfilment → Shipment/Delivery Evidence
- **UI/UX status:** IMPLEMENTED — each supplier-order row exposes a private evidence list, document upload, verified metadata and temporary private preview action.
- **Implemented in this batch:**
  - Added Supplier-only private Storage bucket and immutable `supplier_fulfillment_evidence` metadata table. No Own or Reseller evidence table/bucket is shared.
  - Added Storage insert/select policies scoped to exact order-time supplier attribution. Orphan-object delete is permitted only before metadata registration; registered evidence cannot be deleted through the authenticated app.
  - Added order/supplier scope access RPC using `private.can_manage_orders()` and the immutable order-time supplierId snapshot.
  - Added service-role-only evidence registration RPC with request idempotency, file/MIME/size/hash/path validation and verified object existence check.
  - Added `supplier-fulfillment-evidence-verify` Edge Function. It authenticates the user, checks the order/supplier scope, downloads through user Storage RLS, recomputes SHA-256 from stored bytes and only then registers metadata through service role.
  - Added typed Supplier fulfilment evidence domain model, authenticated upload/list/signed URL repository methods and deterministic request identity.
  - Added a 10 MB bounded document picker and upload UI for packing list, supplier invoice, dispatch proof, courier receipt, delivery proof, return proof and other evidence.
  - Added evidence metadata list showing file type, MIME, size, SHA-256 and server verification time. Preview uses a 120-second signed private URL.
  - Evidence capture is read-only with respect to order lifecycle. No supplier status, customer order status, inventory, GRN, payable or settlement balance is changed.
- **Changed files:**
  - supabase/migrations/20261231052000_supplier_fulfillment_private_evidence.sql
  - supabase/functions/supplier-fulfillment-evidence-verify/index.ts
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierOrder.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierOrdersActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Verified commit SHAs:**
  - Private storage and evidence schema/RPC: aa1a1655c2e7865ff0c2e715a91ad17d278724cd
  - Edge verification function: 44ec1ad428517bd726af7e77558c7022967dd077
  - Domain model/actions: 1dfb90448276dddc8aaa6d1d92aefed5d5588430
  - Repository upload/list/signed URL: 7438c4a2e59e4cde9f8d168372047c7dc70b6b08
  - Request-scoped object path correction: 2403f06b05bd40b768642c3c2450bc14c6967c91
  - Supplier order evidence UI: 28cefac289db405ad20c27f039c3ad33f498ac49
  - Optional filename handling: 7e859ee39621aa9d7f1b4854c74643288bd02a4b
  - Progress handoff: pending
- **Remaining work:** Supplier evidence review/accept/reject/archive, GRN and partial receipt, quality inspection, supplier return/dispute and evidence-linked lifecycle events remain.
- **Blockers / approvals:** Supplier lifecycle status transitions and stock posting remain disabled by the existing project policy. This batch does not infer received quantities, stock effects, quality pass/fail or payable recognition from uploaded documents.
- **Next agent task:** Continue Supplier-side read-only fulfilment and finance reconciliation visibility. Implement receipt/quality/return only after the business transition and stock-accounting policy is approved. Do not run build/test/check/audit/verification.


## 62. Supplier remittance idempotency and private payment proof

- **Updated at:** 2026-12-31 21:05 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Supplier Business → Finance → Actual Remittance & Evidence
- **UI/UX status:** IMPLEMENTED — remittance entry keeps one request identity across retries; each remittance exposes private proof listing, upload and temporary preview.
- **Implemented in this batch:**
  - Added request ID and payload fingerprint to Supplier remittance records, backfilled existing rows without changing amounts or allocations.
  - Added idempotent `admin_record_supplier_remittance_v2` RPC with finance permission, supplier validation, supported method validation, bounded reference/note fields and concurrent retry protection.
  - Revoked the legacy non-idempotent remittance write entry point. Android now uses v2.
  - Updated remittance entry UI to generate one request ID per confirmation dialog and retain it while retrying after uncertain failures.
  - Made Supplier remittance and remittance allocation rows append-only. No update/delete or negative allocation correction was invented.
  - Added a separate private `supplier-remittance-evidence` bucket and immutable evidence metadata table, independent from Supplier fulfilment evidence and all Own/Reseller evidence.
  - Added finance-scoped Storage RLS, service-role-only evidence registration, user-JWT access check and orphan-only object deletion.
  - Added `supplier-remittance-evidence-verify` Edge Function to authenticate, check remittance scope, download under caller RLS, recompute SHA-256 and register only verified bytes.
  - Added repository methods for remittance proof list/upload/signed URL and typed evidence model.
  - Added remittance-card payment proof UI with receipt/bank statement/cash receipt/other categories, 10 MB file bound, SHA-256, server verification timestamp and 120-second private signed preview.
  - Evidence attachment does not alter remittance amount, supplier receivable, allocation or cash received.
- **Changed files:**
  - supabase/migrations/20261231053000_supplier_remittance_idempotency_and_evidence.sql
  - supabase/functions/supplier-remittance-evidence-verify/index.ts
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierFinance.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierFinanceRepository.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierFinanceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Verified commit SHAs:**
  - Remittance idempotency and evidence migration: 18c2829656d970520693c6ced01efc2dbb6a3db2
  - Evidence verification Edge Function: 3522a4092fc5852531e5b843c2e9c4ef1ad0ebda
  - Domain contract: 0aed904c902b88ef4cde954f77e6ca61670d4da7
  - Repository remittance/evidence implementation: 136caccee50d188766b273abd3478bc4bef7d8fb
  - Remittance evidence UI entry: bd9f98e36cb841388cdf3cac8cc30df71a67d02e
  - Retry-safe remittance submission: 0eb7cdca9a816194d01ea10abc19b29d9cd67360
  - Evidence picker/list/upload UI: 1d14b3a6eba1859e2fc4279207caf3c9099253f5
  - Picker request code: a7b72d8019f63e291ff8d81e44b8df5711bb0653
  - Amount scale validation: aa32eeaf9551b207e9f8c66deadd0af63d339ac3
  - Progress handoff: pending
- **Remaining work:** Supplier remittance evidence review/accept/reject, remittance dispute workflow, settlement reversal/offset and evidence export package remain.
- **Blockers / approvals:** Evidence records and remittance/allocation rows are immutable. No reversal, negative allocation, chargeback accounting or remittance correction rule was introduced because no approved Supplier finance reversal policy is present.
- **Next agent task:** Continue Reseller independent settings, order and settlement completeness. Inspect current Reseller settlement/commission/chargeback contracts before implementing any financial reversal; prioritize read-only reconciliation and evidence capture without changing balances. Do not run build/test/check/audit/verification.


## 63. Reseller actual payout recording and manual payable allocation

- **Updated at:** 2026-12-31 22:15 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Reseller Business → Finance → Actual Payout & Confirmed Payable Allocation
- **UI/UX status:** IMPLEMENTED — Reseller settlement workspace now supports actual payout entry per Reseller and explicit allocation of payout funds to eligible confirmed payable rows.
- **Implemented in this batch:**
  - Added request ID and request fingerprint to existing Reseller payout and payout allocation rows; legacy rows are backfilled without changing amounts or relationships.
  - Added immutable update/delete guards for Reseller payout and allocation records.
  - Added idempotent `admin_record_reseller_payout_v2` RPC. It records only operator-entered actual payout amount, method, optional reference and note. It does not confirm payable or allocate funds.
  - Added idempotent `admin_allocate_reseller_payout_v2` RPC with payout/payable row locks, same-Reseller ownership check, confirmed-payable requirement, positive two-decimal amount validation and remaining-payout/remaining-payable caps.
  - Removed the old unique payout/payable pair constraint to support multiple explicit partial allocation events. Request UUID is now the allocation idempotency boundary.
  - Added repository and controller actions for payout recording and manual allocation.
  - Added per-Reseller actual payout entry UI and per-payout allocation picker limited to the same Reseller's explicitly confirmed payables with positive remaining amount.
  - Dialog request UUID is retained while the dialog remains open after an uncertain failure; the user can retry the exact same action without generating a second payout/allocation.
  - Allocation is always operator-entered. No automatic allocation, payable confirmation, commission formula, payout schedule or overpayment offset rule was added.
  - Existing read-only statement, payout evidence, dispute and evidence review workflows remain intact.
- **Changed files:**
  - supabase/migrations/20261231054000_reseller_payout_recording_and_allocation.sql
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/settlement/data/SupabaseResellerSettlementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/settlement/presentation/ResellerSettlementController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/settlement/presentation/ResellerSettlementView.kt
  - app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Verified commit SHAs:**
  - Payout/allocation backend migration: c0ca3922a052d68cec1bb8fe20d2f341ab9c10a1
  - Repository actions: 030cad32f6c03949d7b3e4de0e6fdb63f724d72f
  - Controller actions: c69461b3ca2b3c6b5425971253dab747f14d840b
  - Settlement view UI: 0c0bee4a257433d612e1cdcaf75702e493fe3fa4
  - Activity action wiring: e2c1a5148ffc08649b796e3602d225347c8547bb
  - Loading-state mutation guard: 4dc187053c81b2589ecf103d6eb232a91bf69e01
  - View loading-state guard: 2e7a7e2bb7ed7a62fc473e17183508d227ca2f5a
  - Progress handoff: pending
- **Remaining work:** Explicit payable confirmation workflow remains policy-gated; payout correction/reversal/chargeback, allocation reversal and overpayment offset remain unavailable.
- **Blockers / approvals:** Only already-confirmed payable rows may receive allocation. The system still has no approved process for confirming a margin snapshot as payable or reversing a payout/allocation. No commission or payout formula was invented.
- **Next agent task:** Continue Reseller order fulfilment/return and customer collection reconciliation only where current policy and immutable source snapshots define the allowed action. Do not change payable confirmation or payout reversal behavior without approved rules. Do not run build/test/check/audit/verification.


## 64. Reseller customer collection private proof evidence

- **Updated at:** 2026-12-31 23:20 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Reseller Business → Orders → Customer Collection Reconciliation Evidence
- **UI/UX status:** IMPLEMENTED — order details expose evidence per collection event, with private upload, verified metadata and short-lived preview before/after a review decision.
- **Implemented in this batch:**
  - Added a Reseller-only private Storage bucket and `reseller_business.customer_collection_evidence` metadata table. No Supplier, Own or other business evidence bucket/table is reused.
  - Added immutable evidence rows with request idempotency, collection-event/order/reseller attribution, file metadata, byte size, SHA-256, note, verified time and uploader.
  - Added RLS-scoped object insert/select and orphan-only deletion policies using the existing Parent Admin authorization boundary.
  - Added service-role-only evidence registration RPC and authenticated access/list RPCs. The registration RPC verifies the immutable Reseller collection event, its order/reseller ownership and the private Storage object.
  - Added `reseller-collection-evidence-verify` Edge Function to authenticate the caller, verify collection-event scope, download through user RLS, recompute SHA-256 and register only verified bytes.
  - Added typed domain model and authenticated repository upload/list/signed-URL actions with deterministic request identity.
  - Added collection evidence buttons to each order's customer collection records, a proof list, payment receipt/bank statement/mobile wallet/cash receipt categories, 10 MB file bound, server verification metadata and 120-second private preview.
  - Collection proof attachment does not change collection amount, review status, reconciled total, order status or payout. Reconciled/rejected decisions remain controlled by the existing explicit review workflow.
- **Changed files:**
  - supabase/migrations/20261231055000_reseller_customer_collection_private_evidence.sql
  - supabase/functions/reseller-collection-evidence-verify/index.ts
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/domain/ResellerOrder.kt
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/data/SupabaseResellerOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrdersView.kt
  - app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Verified commit SHAs:**
  - Private evidence schema/storage/RPC: 0dd1d54599bbb9b428a54764111364a920b3120c
  - SHA-256 verification Edge Function: ee1200830448c5a5b85461eec87032de868521bc
  - Domain evidence model: d2103bb6e082d2667129ba7b8d06e073fb46226a
  - Repository upload/list/signed URL: cd83ede5de544b53763169f82114927402f9979c
  - Collection evidence UI: 53166a76da653a1f9dc4d518e2812286dee4ca4a
  - Activity upload/preview wiring: 6db2fefe7e6b0ce20bc35718fac0dcb6b42b7a48
  - Domain import correction: bdcde93ea41e3f261fbbb15ba4cc27e18a03b295
  - Progress handoff: pending
- **Remaining work:** Reseller order fulfilment/dispatch evidence, return/refund workflow, collection dispute appeal, evidence review/archive lifecycle and collection event export remain.
- **Blockers / approvals:** Collection evidence is proof only. It does not automatically reconcile a collection or authorize a refund/return. No order status, return eligibility, refund amount, stock movement or payable adjustment policy was inferred.
- **Next agent task:** Continue Reseller order fulfilment/return read-only visibility. Inspect existing Reseller order snapshot, delivery charge snapshot and status schema; add evidence-only shipment/dispatch attachments where the immutable order scope permits. Do not add return/refund status or stock/payout effects without approved policy. Do not run build/test/check/audit/verification.


## 65. Reseller order fulfilment evidence capture

- **Updated at:** 2026-12-31 11:20 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Reseller Business → Orders & Fulfilment → Private Shipment/Delivery Evidence
- **UI/UX status:** IMPLEMENTED — Reseller order detail now exposes an independent shipment/delivery evidence workspace with private upload, verified metadata and short-lived preview.
- **Implemented in this batch:**
  - Added a Reseller-only private Storage bucket and immutable `reseller_business.order_fulfillment_evidence` metadata table, separate from collection and payout evidence and all other business apps.
  - Added order/reseller-scoped Storage insert/select policies and orphan-only object deletion. Registered evidence cannot be updated or deleted through the authenticated app.
  - Added authenticated order-scope access RPC, service-role-only registration RPC, payload fingerprint/idempotency and private object existence checks.
  - Added `reseller-fulfillment-evidence-verify` Edge Function. It authenticates the user, validates exact order/reseller scope, downloads through user RLS, recomputes SHA-256 and registers only verified bytes.
  - Added typed Android evidence model and repository actions for list, upload, SHA-256 verification handoff and 120-second signed private preview.
  - Added order detail evidence workspace for packing, dispatch, courier receipt, delivery, failed-delivery and return proof categories.
  - Added bounded document picker and upload flow with 10 MB limit and supported MIME allowlist.
  - Evidence remains proof-only: no order status, delivery completion, stock, collection reconciliation, refund, return eligibility or reseller payable is changed.
- **Changed files:**
  - supabase/migrations/20261231056000_reseller_order_fulfillment_private_evidence.sql
  - supabase/functions/reseller-fulfillment-evidence-verify/index.ts
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/domain/ResellerOrder.kt
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/data/SupabaseResellerOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrdersView.kt
  - app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Backend migration: 3e40379f50de586d27609527335a187f247b9723
  - Evidence verification Edge Function: 235a821102ee6106981b90fe909d899642677589
  - Domain model: 6408ef4daa45b8f91592659c128874f743a2489e
  - Repository implementation/import: 349f34d3c3e96a3a6072dc3cef69b27c0f2c4bcf; b1257f7c443a28c8440f133e40854baeddaddb04
  - Evidence workspace UI: 80f6df1e79e460719681846903e36419fa61340e
  - Activity integration: 337570bc916c9b210079bd2247d3f5761bc34971
  - Progress handoff: pending
- **Remaining work:** Reseller order lifecycle transitions, partial fulfilment, return/refund decision workflow, collection dispute appeal, evidence review/archive/export and delivery reconciliation remain. These require explicit business transition and accounting policy before changing state or balances.
- **Blockers / approvals:** Evidence capture intentionally does not authorize return/refund, stock movement, failed-delivery accounting or payable adjustments. No such policy was inferred in this batch.
- **Next agent task:** Continue Parent Admin and three business app independent Settings persistence and permission/control coverage, starting from the existing Settings registry and Supabase settings contracts. Do not run build/test/check/audit/verification.


## 66. Parent / Own / Supplier / Reseller scoped Settings persistence foundation

- **Updated at:** 2026-12-31 23:55 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Admin & three independent Business Apps → Settings & Control Center → Scope-owned App Preferences
- **UI/UX status:** IMPLEMENTED — each Settings scope now exposes its own language, display timezone and appearance preference controls, saved-value/version state and immutable change history panel.
- **Implemented in this batch:**
  - Added private Supabase admin_scoped_settings records keyed by exact app scope and setting ID. Parent, Own, Supplier and Reseller rows cannot overwrite one another.
  - Added immutable admin_scoped_setting_events audit history with actor, old/new values, old/new versions, request ID and timestamp.
  - Added authenticated RPCs for scope-specific settings read and version-checked upsert. Server authorization uses the existing Parent Admin staff-management predicate; direct table access is revoked.
  - Added strict server allowlists: language bn/en, display timezone Asia/Dhaka/UTC, appearance system/light/dark. No pricing, tax, stock, order, payment, finance, supplier commission or reseller markup settings are exposed by this generic preference store.
  - Added per-setting optimistic version checks, request idempotency and transaction-scoped advisory locking for concurrent updates.
  - Added typed Kotlin settings snapshot/history/save contracts and a dedicated Supabase repository.
  - Wired the repository through the application composition root.
  - Added independent preference categories to all four Settings scopes and added scoped preference editor/history UI with explicit MANAGE_SETTINGS permission gate.
  - UI explicitly distinguishes saved preference values from runtime-wide locale/theme application; applying preferences across every screen remains a separate implementation task.
- **Changed files:**
  - supabase/migrations/20261231057000_scoped_settings_preferences_and_audit.sql
  - app/src/main/java/com/mmbazaar/admin/feature/settings/data/SupabaseScopedSettingsRepository.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Initial scoped settings schema/RPC: 3e3951f59f27a3e3c985be918bb02f3238750960
  - Settings repository: 582056ee1674df3dd9ee4a7b62f7d2f6c2f162de
  - Application wiring: e3588ce1a2599575ef5c7208fba5e6599a757e40
  - Settings registry scopes: bf37f82b1c518bff4fe2be54ee83a9170dcb02e0
  - Settings UI controls/history: 161d827efc1e250dbc117efe81331f2473b3e1e8
  - Concurrency/idempotency hardening: 51d50b60452c61fa79ada2fc449b4239c082fb92
  - Settings entry load: 97470a4429ac695067b24e4f1f937dbf99b65fd4
  - Progress handoff: pending
- **Remaining work:** Apply persisted locale/timezone/theme preferences at app-scope presentation boundaries; build feature-owned settings contracts for Own/Supplier/Reseller profile, catalogue, inventory, pricing, routing, notification and finance only with their owning repositories and explicit business rules. Settings approval/rollback workflow is not implemented.
- **Blockers / approvals:** The new preference store is deliberately restricted to display preferences and does not authorize changes to operational or financial policy. The backend currently relies on the existing Parent Admin staff-management authorization predicate for these settings RPCs; no staff role outside existing MANAGE_SETTINGS policy is granted access.
- **Next agent task:** Implement runtime application of saved preferences independently in Parent, Own, Supplier and Reseller presentation shells without sharing mutable settings state. Start by inspecting each app entry activity/theme/locale boundary; preserve app-specific navigation and avoid changing business calculations. Do not run build/test/check/audit/verification.


## 67. Runtime application of independently persisted app preferences

- **Updated at:** 2026-12-31 23:59 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Admin / Own Business / Supplier Business / Reseller Business → Settings & Control Center → Runtime Locale, Timezone & Appearance
- **UI/UX status:** PARTIAL_UI_UX — scoped locale context, theme selection, shell palette and system-bar contrast are wired; full resource-based translation and all feature-view dark palette migration remain incomplete.
- **Implemented in this batch:**
  - Added a shared Activity presentation boundary that reads and applies one exact preference scope per Activity: `parent`, `own`, `supplier` or `reseller`.
  - Added scope-keyed local preference cache for language, display timezone and appearance. Cache keys are independent; no mutable preference object or locale/timezone state is shared across the three business apps.
  - Applied language through an Activity-local Android `Configuration` context and layout-direction configuration. The implementation deliberately does not mutate process-global `Locale` or `TimeZone`.
  - Added light and dark native Activity themes. The `system` option follows the current Android night-mode configuration.
  - Added scope-aware semantic palette selection to Parent, Own, Supplier and Reseller shells, Parent admin destination Activities and Supplier feature destination Activities. System-bar icon contrast follows the selected palette.
  - Added remote preference refresh on Activity resume. A remote language/theme change refreshes the Activity presentation; network failure retains the last scope-local cache.
  - Settings save updates the local scope cache and recreates the affected Settings Activity for language/theme changes. Settings launched for a business scope resolves that scope's locale before Activity creation rather than inheriting Parent locale.
  - Added a scope-aware date/time formatter and applied the configured timezone to Settings session/history timestamps.
  - Corrected escaped Kotlin interpolation in scoped preference IDs so the Settings editor submits the actual scope-owned setting identifiers.
  - Repaired literal escaped line-break sequences in `AdminApplication.kt` around scoped Settings repository composition wiring.
  - Marked Parent language/timezone/appearance settings available now that persistence and Activity-level runtime application are wired.
  - Preserved all business repositories, dashboard calculations, financial ledgers, route ownership and authorization rules.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/ScopedPreferencesActivity.kt` (new)
  - `app/src/main/res/values/styles.xml` (new)
  - `app/src/main/java/com/mmbazaar/admin/core/design/AdminDesignTokens.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierManagementActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierCatalogActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierOrdersActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierFinanceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/GlobalOverviewActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/PeopleManagementActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminActivityActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Scoped runtime preference Activity/store: b400ad2b2bd181a5e829141a233194eddd7dab30
  - Native light/dark theme resources: 3e56493d3145693582d58033f2deda77d32af862
  - Own, Supplier and Reseller Activity scope integration: 2a7e7d7c35f69f2fdf6166bdab21747f372dfbab; 7d64dd0c75a09af12efa20fa530d1d8df8d1ebec; 7046d23f680c177c1410ccff862c6f7ee0e81421
  - Parent and Supplier feature Activity scope integration: 35c6c8905952eab9cc034aba7659ac66114e1259; 8e51dffadd0912bb370aa6e0fd3cf6b179b32481; a2bf530f246b6adc5fa0b40af81e1684e757c720; 8d4395f1426b8733643fac33ef51bf201de2ad32; f0eb5f81d0f32a3768c007fc0272c4d9bef97045; ecebef936fb548a31bab316c42a564ee8a4724a3; 02121f97315ce9011900c8101b0ab5b7edcdcaf0; 7c6a2613e0d02d8dbde602bec442dd99132ede1d
  - Scoped palette and system-bar treatment: 0d95b12ac088a59f53aa5494226b3f2431d933f2; 9bd26a18b1b2570558d3aff6fb52f5b04211b23e; 7c9661c43bfcdb5d54600c7bfd63abfcce3961a7; abbe1f0d917184d06de42768bcb7e32e904d1f86; 3c5b9ec1d7a2c55b609479af8b95979740efe72f; 7cc70704907dd406b959c1636fd8cd6935ea44b1; aa00917fd8a569cb83b31ce5e83b9ac87eee80a8; ad1d55b5e93351793efb93e55a87ec38d5c8335c; e41afce68334ae1cb9aa4062c654c15b6de1b1ed; 9120e5fd0d70c6518bb1f3a292ed2bced69de736; af34d4f6d91278dfb7b57f2d6edf6e8bdadb1727
  - Settings locale/timezone/save integration and scope correction: 611f64622e31a059de8c2e4fbd649e5a19861976; 5b9b2d93896db0718c403372b98d27d490ec593c; 8f91b54e4288fcd1dc11a0bcf93778ef1a76b43b; 877ee6a33674fd3abfa33618da8127f5a3281061; 6d74ad05fb740ccea1348917da6f1fa09d60dc06; 72ab10388bebd28d398b110fb5f25cdbfe50977a
  - Resume refresh and composition-root correction: cc679e218f2dee0dc0104fe26bbd2a0c6fa3e310; 6bc7fa9e44b278aa8ea95d95f87f14397dcf4e72
  - Parent Settings availability: b8faee4ad7e8641d7a22c377bbc05b6e17c40251
  - Progress handoff: pending
- **Remaining work:** Hard-coded Bangla UI copy is not yet fully migrated to Android string resources, so selecting English does not translate every existing feature screen. Several feature-owned Views still use fixed light palette values rather than the owning Activity's scoped palette. Scope-aware date/time formatting must be adopted by the remaining business feature screens; number/currency formatting remains feature-owned and must preserve existing business calculations.
- **Blockers / approvals:** No business or financial policy was changed. No Supabase schema, RLS, RPC, Edge Function or live data was changed in this batch. No build, test, compile, lint, audit, check, verification or runtime execution was run.
- **Next agent task:** Migrate the remaining Parent/Own/Supplier/Reseller hard-coded presentation copy to locale-specific Android string resources and wire the existing scope-aware formatter into feature-owned date/time displays, without changing business calculations, records or financial rules. Do not run build/test/check/audit/verification.


## 68. Parent Admin official Brand Presence ও social-channel links

- **Updated at:** 2026-12-31 11:37 +06:00
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Admin → Settings & Control Center → Brand Presence & Social Channels
- **Owner-provided official destinations:**
  - Website: https://mm-bazaar-online.web.app/
  - TikTok: https://www.tiktok.com/@mmbazaar.online
  - Facebook Page: https://www.facebook.com/mmbazaaronline
  - YouTube: https://www.youtube.com/@mmbazaaronline
- **Implemented in this batch:**
  - Added a Parent-only Brand Presence settings category and an Admin UI showing four branded channel cards with direct HTTPS open actions.
  - Added an edit flow for the four URLs. Client and server both enforce channel-specific HTTPS host/path allowlists; edits require the existing MANAGE_SETTINGS authorization.
  - Added a dedicated Supabase brand profile record with optimistic version checking, idempotent save request handling and immutable before/after audit events. This record is Parent-owned and does not share mutable settings with Own, Supplier or Reseller.
  - Initial profile values are seeded from the four links supplied by the owner. The website URL is normalized to HTTPS; TikTok is normalized to the canonical HTTPS profile URL because the supplied text used a mailto wrapper without an explicit URL scheme.
  - Clearly separated public quick-access links from provider OAuth/API connectivity; no login token, publishing, inbox or analytics access is claimed.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/settings/data/SupabaseScopedSettingsRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - supabase/migrations/20261231120000_parent_brand_presence_links.sql
  - docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHA:** pending
- **Validation:** CODE ONLY. No build, compile, test, lint, static analysis, migration execution, database check, runtime check, audit or verification was run.
- **Next task:** Apply the saved Parent brand presence links to the Parent Admin app's public-facing contact/share affordances where those destinations are relevant, without injecting them into Own/Supplier/Reseller business records or claiming provider API integration. Then continue the next Blueprint gap with a coherent backend/domain/UI batch.


## 70. Brand Presence settings share preview ও per-channel copy actions

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Implemented:**
  - Added a share-ready preview assembled from the currently loaded Parent brand profile, not from hardcoded values.
  - Added a per-channel Copy link action for Website, TikTok, Facebook Page and YouTube using Android ClipboardManager.
  - Added a native Android share chooser with all four current official destinations and a clear MM BAZAAR subject.
  - Copy actions reject non-HTTPS or hostless values before placing content on the clipboard.
  - Existing MANAGE_SETTINGS visibility boundary, server-side URL allowlist, versioned source of truth and Parent-only ownership remain unchanged.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHA:** `f0a18c9345d8106b4bee7fcf76b39c1076c0adbb` (final retained share-preview/copy implementation; earlier implementation commit `d1a84f21273fff6801b04427b10a42915a5d8182` was superseded by a tree-preservation correction)
- **Validation:** CODE ONLY per PROJECT_GUIDE.md. No build, compile, test, lint, static analysis, migration execution, database check, runtime check, audit or verification was run.
- **Next task:** Resume the earliest incomplete unblocked localization task from Section 67: migrate Parent Admin feature-owned hard-coded UI copy to locale-specific Android string resources first, then continue Own/Supplier/Reseller in coherent batches. Keep all business calculations and records unchanged; do not run build/test/check/audit/verification.


## 69. Parent Admin navigation official channels quick access

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Implemented:**
  - Added an Official website & social channels entry in the Parent Admin navigation menu, visible only to authenticated principals with `MANAGE_SETTINGS`.
  - The panel loads the current brand profile from the authenticated Supabase repository and shows Website, TikTok, Facebook Page and YouTube.
  - Each row opens only a validated HTTPS destination; Share all links launches Android's native text share chooser.
  - Added a permission-aware branded header shortcut: tapping the Parent Admin identity area opens the same current official channels panel only when the signed-in principal has `MANAGE_SETTINGS`.
  - No sign-in, session, business-app routing or Own/Supplier/Reseller data flow was changed.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/ParentAdminNavigation.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/BusinessAppHeader.kt
- **Commit SHA:** `6f4488b189ec9750fe6cd68f2bbfdedc67929d13` (navigation panel) and `3ba134fe575793196efb44e854e2602ea9d93662` (header callback; followed by preservation correction `f0a18c9345d8106b4bee7fcf76b39c1076c0adbb)).
- **Validation:** CODE ONLY. No build, compile, test, lint, static analysis, migration execution, database check, runtime check, audit or verification was run.
- **Next task:** Continue with the next unblocked Parent Admin brand-presence improvement from the blueprint; preserve current saved profile source, Parent permission boundary and business isolation. Do not claim provider OAuth/API integration.


## 71. Parent Admin brand presence navigation and share affordances — consolidated handoff

- **Status:** CODE_WRITTEN_NOT_TESTED
- **Current implementation state:**
  - Parent Admin navigation has a `MANAGE_SETTINGS`-gated Official website & social channels entry. It loads the saved Parent profile, opens HTTPS destinations and shares all links using the Android share chooser.
  - Parent Admin shared header identity area has an optional permission-aware click callback to open the same channel panel. Shared-header behavior for Own/Supplier/Reseller remains unchanged because the callback is optional and only Parent supplies it.
  - Brand Presence settings has a share preview generated from the current loaded profile, per-channel HTTPS-only copy actions, and a native share chooser.
- **Relevant commits:**
  - Navigation quick access: `6f4488b189ec9750fe6cd68f2bbfdedc67929d13`
  - Permission-aware branded header callback: `3ba134fe575793196efb44e854e2602ea9d93662`
  - Settings share preview/copy retained on current tree: `f0a18c9345d8106b4bee7fcf76b39c1076c0adbb`
  - Documentation checkpoint: `8b583a0b64c0e0e0feed0c7612dd9f6bc98ace34`
- **Validation:** CODE ONLY. No build, compile, test, lint, static analysis, migration execution, database check, runtime check, audit or verification was run.
- **Exact next task:** Follow Section 67. Start with Parent Admin brand-presence and navigation copy: add default English `values/strings.xml` entries and Bengali `values-bn/strings.xml` entries, migrate touched Parent brand-presence/settings/navigation labels to resources, then proceed through other Parent feature Activities. Preserve scope-specific language behavior and avoid changing authentication, permission, route, business or financial logic.


## 72. Parent Admin Brand Presence ও navigation-এর বাংলা/ইংরেজি resource localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Admin → Settings & Control Center → Brand Presence; Parent Admin navigation → official channel quick access
- **Implemented:**
  - Added default English Android string resources and Bengali values-bn translations for Parent Admin navigation labels and the touched Brand Presence settings, share, copy, open, edit, save, loading, error and dialog copy.
  - Migrated the Brand Presence controls in SettingsControlCenterActivity and official-channel navigation panel/menu labels in ParentAdminNavigation to resource-backed copy.
  - Kept channel URL values sourced from the current Parent-owned repository profile; resource files contain labels/copy only, not duplicate destination URLs.
  - Preserved MANAGE_SETTINGS authorization, HTTPS checks, repository calls, versioning, audit, route behavior and Own/Supplier/Reseller isolation.
- **Changed files:**
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml (new)
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - app/src/main/java/com/mmbazaar/admin/ParentAdminNavigation.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Validation:** CODE ONLY. No build, compile, test, lint, static analysis, audit, verification or runtime execution was run.
- **Next task:** Continue Parent Admin localization from the remaining Parent-owned feature Activities. Keep feature/domain/business/financial logic unchanged, and migrate each touched screen's visible copy to default English plus Bengali resources before proceeding to Own/Supplier/Reseller.


## 73. Parent Admin People, Activity ও Global Overview screen localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Admin → People & Permissions; Activity & Stock Alerts; Global Overview
- **Implemented:**
  - Migrated visible UI copy for customer/guest/staff directory, role-permission projection, activity log, out-of-stock alerts and business-app navigation hub to Android resources.
  - Added matching default English and Bengali resource values, including loading/error/empty states, dynamic record counts, role labels, action labels, search hints, buttons and share chooser copy.
  - Kept CSV field headers and business record values as stable export data; no record shape or business calculation was changed.
  - Preserved read-only data access, MANAGE_STAFF / VIEW_ACTIVITY guards, server-side RLS/RPC authority, pagination and independent Own/Supplier/Reseller navigation.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/PeopleManagementActivity.kt
  - app/src/main/java/com/mmbazaar/admin/AdminActivityActivity.kt
  - app/src/main/java/com/mmbazaar/admin/GlobalOverviewActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Validation:** CODE ONLY. No build, compile, test, lint, static analysis, audit, verification or runtime execution was run.
- **Next task:** Continue with the remaining Parent Admin feature-owned Activities and screens, then migrate Own/Supplier/Reseller screens in isolated, scope-aware batches. Preserve all data ownership, permission, business and financial contracts.


## 74. পরবর্তী এজেন্টের নির্দিষ্ট resume checkpoint

- **Updated at:** 2026-12-31
- **Current branch:** `main`
- **Current HEAD at checkpoint:** `05bfcc9c285901452ca5eef03df6fd862bf1b2fa`
- **Status:** CODE_WRITTEN_NOT_TESTED
- **সম্পন্ন ও সংরক্ষিত কাজ:** Section 72-এর Brand Presence/navigation localization এবং Section 73-এর People Management, Activity & Stock Alerts, Global Overview localization। সংশ্লিষ্ট default English ও Bengali Android string resources যুক্ত হয়েছে। Section 73-এর পরের একটি corrective commit-এ permission disclaimer resource reference ঠিক করা হয়েছে।
- **অবশিষ্ট কাজ:** `SettingsControlCenterActivity.kt`-এর Brand Presence ছাড়া বাকি Settings & Control Center এবং Security/session/MFA screen-এর hard-coded presentation copy এখনো সম্পূর্ণ locale resource-এ migrate করা হয়নি। তাই Section 73-এর generic “remaining Parent Admin Activities” কথাটির আগে এই একই Activity-র বাকি অংশ শেষ করতে হবে।
- **পরবর্তী এজেন্টের প্রথম কাজ (একটি নির্দিষ্ট ব্যাচ):**
  1. সর্বশেষ `main` HEAD ও tree SHA নতুন করে fetch করবে; এই নথির HEAD-কে স্থায়ী base ধরে নেবে না।
  2. `PROJECT_GUIDE.md`-এর CODE ONLY সীমা মেনে `SettingsControlCenterActivity.kt`-এর অবশিষ্ট user-visible category labels, preference descriptions/options, save/history states, session metadata, security audit, MFA status ও confirmation/error copy চিহ্নিত করবে।
  3. `app/src/main/res/values/strings.xml` এবং `app/src/main/res/values-bn/strings.xml`-এ matching resource যোগ করে শুধু presentation strings migrate করবে। Brand Presence-এর ইতোমধ্যে resource-backed অংশ পুনরায় বদলাবে না।
  4. Scope-specific locale/timezone/theme behavior, security API calls, session revoke semantics, permission guards, preference keys/values, server contracts, business rules ও financial logic অপরিবর্তিত রাখবে।
  5. এরপর অবশিষ্ট Parent Admin Activities screen-by-screen coherent batch-এ migrate করবে; তারপর Own, Supplier ও Reseller আলাদা scope-এ migrate করবে। এক business model-এর resources/logic অন্যটিতে মিশাবে না।
  6. প্রতিটি batch শেষে এই নথিতে changed files, commit SHA, CODE_WRITTEN_NOT_TESTED status এবং একটিমাত্র exact next task লিখে handoff আপডেট করবে।
- **Validation নিষেধাজ্ঞা:** বর্তমান নির্দেশ অনুযায়ী build/compile/test/lint/static analysis/audit/runtime verification চালানো যাবে না। কোনো Supabase migration বা production mutation চালানো যাবে না।
- **শেষ কথা:** এই checkpoint-এ `SettingsControlCenterActivity.kt`-এর Brand Presence অংশ localization করা আছে; বাকি Settings/Security অংশকে সম্পূর্ণ localized ধরে নেওয়া যাবে না।

## 75. Settings Control Center ও Security/Session/MFA বাংলা-ইংরেজি localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Admin ও business-scope Settings → Control Center, Preferences, Security, Session, Audit এবং MFA presentation
- **Implemented:**
  - Settings Control Center-এর static heading, scope/capability summary, category navigation affordance, empty state, approval notice ও change-lifecycle copy Android string resource-এ স্থানান্তর করা হয়েছে।
  - Scope preference-এর language, timezone, appearance title/description, option labels, save/loading/error state, version suffix এবং immutable history event presentation default English ও Bengali resource-এ স্থানান্তর করা হয়েছে।
  - Security section-এর session metadata, other-session revoke confirmation/status, provider session behavior, device inventory limitation, security audit event presentation এবং MFA factor/readiness copy resource-backed করা হয়েছে।
  - Availability state label এবং setting scope metadata-ও locale-specific resources থেকে আসে।
  - Bengali resource file-এ আগের partial write থেকে তৈরি duplicate resource entry সরিয়ে একক Bengali definition রাখা হয়েছে।
  - Session revoke behavior, current-session preservation, Supabase Auth calls, MFA read-only boundary, MANAGE_SETTINGS permission, setting keys/versioning, scope-specific locale/theme/timezone behavior এবং Own/Supplier/Reseller isolation অপরিবর্তিত রাখা হয়েছে।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - English settings/security resources: `80b178a9209a4df4e67ddc277dd5207d076b7a32`
  - Bengali settings/security resource correction: `48b72f35c25af051fd05f3f90caa62b8cf358925`
  - Scope metadata and availability resources: `e64bf8ed0afba8d17c8a948c947c96ee92327865`, `90e1affe23a70eae1813e285faa261fe6e133901`
  - Settings Control Center localization: `bb444ac1c9539cb545dc464565fbd7d872a51c37`, `7dd36837793d9f61256a60d4d896a9c1b94e315d`
- **Validation:** CODE ONLY. কোনো build, compile, test, lint, static analysis, audit, verification, runtime execution বা Supabase migration execution চালানো হয়নি।
- **Remaining localization gap:** `SettingsCategoryRegistry.kt` থেকে আসা category title/description, setting display name/description, status reason ও validation summary এখনো registry-owned literal; এই batch-এ সেগুলো পরিবর্তন করা হয়নি।
- **Next task:** `SettingsCategoryRegistry.kt`-এর Parent/Own/Supplier/Reseller scope-owned category ও typed setting metadata-কে default English এবং Bengali resources-এ স্থানান্তর করা; registry-এর category ID, setting ID, owner, availability, permission, route ও validation semantics অপরিবর্তিত রাখতে হবে। এরপর অবশিষ্ট Parent Admin screen localization চালিয়ে যেতে হবে।

## 76. তিন Business Scope-এর Settings Category catalogue localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent / Own / Supplier / Reseller Settings → Category catalogue presentation
- **Implemented:**
  - 31টি scope-owned settings category-এর title ও description-এর জন্য default English এবং Bengali resource যোগ করা হয়েছে।
  - নতুন presentation-only `SettingsCategoryLocalizer` stable category ID থেকে resource name resolve করে localized title/description তৈরি করে; resource অনুপস্থিত থাকলে registry-এর original text fallback থাকে।
  - Settings Control Center category list এবং category detail উভয় স্থানে localized category copy ব্যবহার করে।
  - Category ID, scope owner, route ID, availability, permission, typed setting definitions, setting ID, server contract এবং business/financial behavior অপরিবর্তিত রাখা হয়েছে।
  - Parent, Own, Supplier ও Reseller-এর category text আলাদা stable ID namespace-এ রাখা হয়েছে; কোনো business catalogue অন্য business-এর data হিসেবে ব্যবহৃত হয় না।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryLocalizer.kt` (new)
  - `app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - English category resources: `3435dcf747bcbc786d9844f6858cc4252ddd0148`
  - Bengali category resources: `fa6fe731b21e56bc6792e567cb931008e95520a8`
  - Category localizer: `a42bf730bf40276b87437c7f828dbccd25751418`
  - Settings Control Center integration: `2f1d2a2d80a198ed82f2fb149071ed7c7e32fda6`
- **Validation:** CODE ONLY. কোনো build, compile, test, lint, static analysis, audit, verification বা runtime execution চালানো হয়নি।
- **Remaining localization gap:** Registry-এর setting definition display name, description, validation summary এবং category status reason এখনো সম্পূর্ণ resource-backed নয়। Parent/Own/Supplier/Reseller-এর বাকি feature Activities-এ hard-coded UI copy-ও পর্যায়ক্রমে migrate করতে হবে।
- **Next task:** `SettingsCategoryRegistry.kt`-এর 31টি category-এর status reason এবং typed setting definition-এর display name/description/validation summary default English ও Bengali resource-এ স্থানান্তর করা। Stable IDs, permission, availability, route, validation contract ও business scope অপরিবর্তিত রাখতে হবে।

## 77. Settings Registry-এর status reason ও typed definition localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent / Own / Supplier / Reseller Settings → Category status এবং typed setting definition presentation
- **Implemented:**
  - 31টি category-এর status reason-এর জন্য default English ও Bengali resource যোগ করা হয়েছে।
  - 48টি typed setting definition-এর display name ও description-এর জন্য scope/setting-ID-ভিত্তিক পৃথক English ও Bengali resource যোগ করা হয়েছে।
  - Generic unregistered validation state এবং language, timezone, appearance ও official-channel URL-এর existing allowed-value validation summary locale-specific resource-এ স্থানান্তর করা হয়েছে।
  - Presentation localizer category এবং nested definition-কে copy করে localized text সরবরাহ করে; original registry record, stable ID, owner, scope, permission, availability, route, value type, sensitivity ও validation semantics অপরিবর্তিত থাকে।
  - Resource না থাকলে existing registry text fallback হিসেবে থাকে; কোনো category বা setting contract বাদ পড়ে না।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryLocalizer.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Category status-reason resources/localizer: `13294e795bdfb0c803c7e6de1f7eb709e0d88265`, `939b46d83984bbffbde2777e76a6ea994614b0f8`, `7c8203bb22246b1a1bd0453fd0bb6a4283abb897`
  - Typed definition resources/localizer: `ebd98f69cc681e5d4c7079bf40cd78a21e398d46`, `1b165ed00488dc070faceb5e8a72db9615d31ea6`, `db6e55e88ba549167b34407b239d0e3bf28447c3`
- **Validation:** CODE ONLY. কোনো build, compile, test, lint, static analysis, audit, verification বা runtime execution চালানো হয়নি।
- **Remaining work:** Settings registry-এর UI copy localization gap এই batch-এ resource-backed করা হয়েছে। Parent Admin-এর অন্যান্য feature-owned Activity, dialog, navigation ও empty/error state-এর hard-coded copy এখনো screen-by-screen migrate করতে হবে; এরপর Own, Supplier ও Reseller screen-গুলো তাদের নিজস্ব scope বজায় রেখে migrate করতে হবে।
- **Next task:** Parent Admin-এর অবশিষ্ট feature Activities থেকে পরবর্তী coherent localization batch শুরু করা; প্রথমে Parent navigation এবং remaining Parent-owned operational screens-এর visible copy-কে default English ও Bengali resources-এ স্থানান্তর করতে হবে। Existing permission, data source, route ও business behavior অপরিবর্তিত রাখতে হবে।

## 78. Parent Admin Authentication ও Business Launcher localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Parent Admin → Sign-in/Biometric Unlock, Business App Launcher, Parent Header Menu ও Profile
- **Implemented:**
  - Admin sign-in screen-এর heading, email/password labels ও hints, show/hide password accessibility labels, sign-in/sign-out action এবং input/status/error state default English ও Bengali resources-এ স্থানান্তর করা হয়েছে।
  - Biometric sign-in button, device capability state, success/failure/session-restore messaging এবং Android BiometricPrompt title/subtitle/negative action locale-aware করা হয়েছে।
  - Parent Business Application launcher-এর title, description, Own/Supplier/Reseller app card title/description/open action, no-access state ও Parent-level administration guidance locale resource-backed করা হয়েছে।
  - Parent header menu, profile labels, account-type description এবং business card accessibility description locale resource-backed করা হয়েছে।
  - Authentication coordinator, biometric authenticator strength, session restore/sign-in/sign-out flow, route authorization, app entitlement calculation, three-app navigation এবং business isolation অপরিবর্তিত রাখা হয়েছে।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/MainActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/BusinessSectorActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Parent login/launcher resources: `f23cf46f258c974bbb260919f60f2b92dfad59b0`, `ec5e64e663f4d2f4f47a921343ef3a57893eda0c`
  - Authentication UI: `a4a8fdec0dfec37d5c4b904396bad208517c1444`
  - Business launcher/profile UI: `5e5d1dc5c18c94badb502e069ffce7f9777ca4a5`
- **Validation:** CODE ONLY. কোনো build, compile, test, lint, static analysis, audit, verification বা runtime execution চালানো হয়নি।
- **Remaining work:** Parent Admin-এর প্রধান authentication, launcher, People, Activity, Global Overview, Settings এবং Brand Presence screen-এর visible copy resource-backed হয়েছে। আরও minor Parent utility/dialog copy থাকতে পারে; Own, Supplier ও Reseller feature screen-গুলোর locale migration এখনো বাকি।
- **Next task:** Own Business-এর screen-by-screen localization শুরু করা। প্রথমে Own Business dashboard ও navigation-এর visible labels, empty/loading/error states এবং dialog copy default English ও Bengali resources-এ স্থানান্তর করতে হবে; Supplier ও Reseller-এর strings বা business logic পুনর্ব্যবহার করে scope boundary ভাঙা যাবে না।

## 79. Own Business Navigation ও Dashboard localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** MM BAZAAR OWN BUSINESS → Navigation shell, dashboard KPI, charts, ledger caveats ও alerts
- **Implemented:**
  - Own Business navigation drawer-এর section heading, Dashboard, Product, Inventory, Purchase, Order, Customer, Finance, Settings, app switcher ও sign-out labels locale resources-এ স্থানান্তর করা হয়েছে।
  - Own workspace-এর screen notice/title এবং order detail accessibility text resource-backed করা হয়েছে।
  - Own Dashboard-এর loading/error/empty/freshness state, finance/collection KPI, order value metrics, chart labels, product/stock metrics, customer analysis, expense analysis, business alert এবং accessibility/empty-state copy default English ও Bengali resources-এ স্থানান্তর করা হয়েছে।
  - Financial caveat ও alert policy disclaimer-এর অর্থ অক্ষুণ্ণ রেখে অনুবাদ করা হয়েছে: stored order total-কে revenue বলা হয়নি, collection/expense ledger limitation গোপন করা হয়নি এবং অনুপস্থিত low-stock/budget/profit policy থেকে alert অনুমান করা হয়নি।
  - Dashboard controller-এর generic load failure message-ও resource-backed করা হয়েছে।
  - Own-only repository/controller, route ID, action permission, data query, KPI calculation, financial ledger, stock/order ownership এবং Supplier/Reseller isolation অপরিবর্তিত রাখা হয়েছে।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardController.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Own Dashboard/navigation resources: `94ea8dac950a42880c17ef48ea114bdd093555f6`, `1425b43322fd2f6526d313b807f9d2965cbe473c`
  - Own navigation shell: `8fb58a5de28d6b7ba0de6272ff2e1d25451a524a`
  - Own Dashboard presentation: `12310139cfdd1de786ffcb2b473202b4d819a9e1`
  - Own Dashboard controller copy: `ff85c96ba8ec2e718dedba92670f7277db2ca8d7`
- **Validation:** CODE ONLY. কোনো build, compile, test, lint, static analysis, audit, verification বা runtime execution চালানো হয়নি।
- **Remaining work:** Own Product, Inventory, Purchase, Order, Order Intake/Detail, Customer ও Finance/Statement feature Views-এর নিজস্ব copy, dialogs, input hints, loading/empty/error state এবং evidence-import messages এখনো সম্পূর্ণ resource-backed নয়।
- **Next task:** Own Business Product ও Inventory feature Views-এর UI localization এক coherent batch-এ সম্পন্ন করা; product/image, stock adjustment, ownership, audit ও permission behavior অপরিবর্তিত রাখতে হবে। এরপর Purchase, Order, Customer এবং Finance-এ এগোতে হবে।

## 80. Own Product Catalogue ও Inventory/Stock UI localization

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Own Business → Product Catalogue, Product Editor, Inventory, Stock Movement ও Adjustment UI
- **Implemented:**
  - Product editor-এর field hint, search/filter, category selection, loading/empty/permission state, product count, image description/status, price/category/brand metadata, edit/activate/deactivate এবং save/cancel actions locale resource-backed করা হয়েছে।
  - Inventory screen-এর search, loading/empty/permission state, product count, stock valuation summary, per-product stock/cost, movement history, pagination, purchase/adjustment metadata, supplier/invoice/reason labels, CSV share affordance এবং stock-adjustment dialog copy locale resource-backed করা হয়েছে।
  - English ও Bengali resources-এ 63টি নতুন Own-only UI string যোগ করা হয়েছে।
  - Product ownership, image URL allowlist, upload request flow, stock adjustment command, movement ledger, cost snapshot, CSV field header, repository/controller calls, permission ও audit behavior অপরিবর্তিত রাখা হয়েছে।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductCatalogView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Own Product/Inventory resources: `fc7b5fa9402cae90e8bebeeb3a1cb4e70f3df060`, `a82fda3c5f1bfda0bd0536e762b280c334228c8f`
  - Product Catalogue UI: `6a79529b51b91475a0cb806aa22afa0b14cb6c94`
  - Inventory/Stock UI: `6ba62abcbe382c0eef1b9a2c64f7bf5d871f8fa5`
- **Validation:** CODE ONLY. কোনো build, compile, test, lint, static analysis, audit, verification বা runtime execution চালানো হয়নি।
- **Remaining work:** Product ও Inventory controller থেকে আসা state notice/error copy এখনো controller-owned literal; English locale-এ এগুলোকে resource-backed করতে হবে। Own Purchase, Order, Order Intake/Detail, Customer ও Finance/Statement UI-ও বাকি।
- **Next task:** Product ও Inventory controller state message-কে stable presentation message key/typed message contract-এ রূপান্তর করে View থেকে locale resource resolve করা; repository/domain failure semantics, mutation idempotency, stock movement, product image flow ও permission behavior অপরিবর্তিত রাখতে হবে। এরপর Own Purchase ও Order screens-এ এগোতে হবে।

## 81. Own Product ও Inventory controller feedback localization contract

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Own Business → Product Catalogue এবং Inventory/Stock state feedback
- **Implemented:**
  - Product controller-এর load, image upload, numeric price validation, product normalization, save, activate/deactivate ও status-change fallback feedback-এর জন্য `OwnProductCatalogMessage` typed message contract যোগ করা হয়েছে।
  - Inventory controller-এর inventory/movement load, pagination failure, adjustment input validation, projection validation, successful adjustment, ambiguous network outcome এবং generic adjustment failure-এর জন্য `OwnInventoryMessage` typed message contract যোগ করা হয়েছে।
  - Controller state-এ raw server/exception detail এবং stable local message key আলাদা রাখা হয়েছে; fallback copy View-এর current locale থেকে resource resolve করে।
  - Unknown stock-adjustment outcome-এর warning অক্ষুণ্ণ রাখা হয়েছে: refresh করে stock যাচাই না করে একই adjustment পুনরায় submit না করার নির্দেশ locale-aware করা হয়েছে।
  - Existing mutation sequence, repository calls, permission detection, IOException ambiguity handling, idempotency assumptions, stock projection, audit/ledger write এবং product image upload behavior পরিবর্তন করা হয়নি।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductCatalogController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductCatalogView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - English/Bengali feedback resources: `143ceec7b67c6f0a354b649392ee31886e43dde7`, `7446cc8d5bc60342f8233b6ff316208eb928d13d`
  - Product typed feedback controller/view: `6f4b383c450aacc387eb198dffcefc40506726a6`, `e6560fbea9ef419baa31016265ad382a67aedf28`, `61a1ed61ebf8e7e89dc80e81ab6867a95e68b930`
  - Inventory typed feedback controller/view: `d174bfcfa9d6b3a1386c0710c2790c166c7ab22f`, `f6e55e408536318dbdf0a170584ff98a61c3b970`, `5749862069fb7b31d7dec0b59e4a9f27dce6af82`, `6948c3f9b8d49dae499082cb4b687b041912b1ac`
- **Validation:** CODE ONLY. কোনো build, compile, test, lint, static analysis, audit, verification বা runtime execution চালানো হয়নি।
- **Remaining work:** Own Purchase, Order, Order Intake/Detail, Customer ও Finance/Statement screens-এর controller feedback এবং UI copy localization বাকি।
- **Next task:** Own Purchase ও Order feature-এর View/controller feedback এক coherent batch-এ resource-backed করা; purchase stock-in, canonical order ownership, order transition, snapshot, payment/collection separation ও financial ledger semantics অপরিবর্তিত রাখতে হবে।

## 82. Debug-only APK workflow dispatch

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Android delivery → GitHub Actions Debug APK workflow
- **Implemented:**
  - Manual workflow dispatch-এ required boolean `run_checks` input যোগ করা হয়েছে; default `false`, ফলে সাধারণ manual dispatch কেবল Debug APK build job চালাবে।
  - `unit-tests` এবং `android-lint` job-এ condition যোগ করা হয়েছে: push/pull_request event-এ আগের মতো চলবে, আর manual dispatch-এ কেবল `run_checks=true` হলে চলবে।
  - Debug APK build job অপরিবর্তিতভাবে `:app:assembleDebug` চালায় এবং `mmbazaar-final-admin-debug-apk` artifact upload করে।
  - কোনো source application code, build configuration বা business behavior পরিবর্তন করা হয়নি।
- **Changed files:**
  - `.github/workflows/build-apk.yml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHA:** `5516695af073a164fd5e4472289dda6d486221e7` (workflow update)
- **Validation:** Workflow source edit only. কোনো build, test, lint, static analysis, audit বা verification চালানো হয়নি।
- **Remaining work:** নতুন dispatch input-এর default `false` রেখে GitHub Actions থেকে Debug APK build dispatch এবং artifact সংগ্রহ করতে হবে; build result এখনো অজানা।
- **Next task:** `main` branch-এর `Build Android APK` workflow-এ `run_checks=false` দিয়ে manual dispatch করে শুধু Debug APK build চালানো এবং সফল হলে APK artifact link সংগ্রহ করা।

## 83. Debug APK resource merger blocker correction

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Android delivery → Bengali Android string resources
- **Implemented:**
  - প্রথম Debug APK build run #753-এ resource merger duplicate `String/settings_control_center_title` error-এ ব্যর্থ হয়েছে; একই Settings/Security resource block-এর 106টি key Bengali resource file-এ দুইবার ছিল।
  - Bengali `strings.xml`-এ duplicate key-গুলোর প্রথম English copy বাদ দিয়ে Bengali localized definition অক্ষুণ্ণ রাখা হয়েছে।
  - Workflow-এ `[debug-only]` push commit marker যোগ করা হয়েছে: tagged push-এ Unit tests ও Android lint skip হবে, কিন্তু Debug APK build চলবে। `[skip-apk]` marker workflow-only commit-কে সব build job থেকে বিরত রাখে; সাধারণ push ও pull_request-এর পূর্বের CI behavior অক্ষুণ্ণ।
  - Resource correction commit `[debug-only]` marker দিয়ে করা হয়েছে; সংশ্লিষ্ট Debug APK workflow run স্বয়ংক্রিয়ভাবে queued হয়েছে।
- **Changed files:**
  - `app/src/main/res/values-bn/strings.xml`
  - `.github/workflows/build-apk.yml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Workflow dispatch/push isolation: `4cc8b4bafa6db14a10fc124cb9819bd21d97cd50`
  - Bengali duplicate resource correction: `543ef5d5913f0398cfade920ca0594047341caf7`
- **Validation:** প্রথম build run #753-এ resource merger error পাওয়া গেছে; duplicate resource definitions source-এ সংশোধন করা হয়েছে। সংশোধনের পর নতুন Debug APK build run queued; তার ফলাফল এখনো অজানা। কোনো unit test বা Android lint চালানো হয়নি।
- **Remaining work:** নতুন Debug APK build run #755-এর ফলাফল এবং artifact সংগ্রহ করতে হবে।
- **Next task:** run #755-এর Debug APK build completion status পড়ে সফল হলে `mmbazaar-final-admin-debug-apk` artifact link সংগ্রহ করা; ব্যর্থ হলে build log-এর পরবর্তী নির্দিষ্ট blocker সংশোধন করে একই debug-only সীমা বজায় রাখা।

## 84. Android string apostrophe escaping correction

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Android delivery → Default English string resources
- **Implemented:**
  - Debug APK run #755-এ duplicate Bengali resource blocker আর ছিল না; পরবর্তী resource merge error-এ ছয়টি English string resource-এ unescaped apostrophe শনাক্ত হয়েছে।
  - Android string resource escaping অনুযায়ী `settings_scope_description`, `settings_scope_history_description`, `settings_independent_preferences_description`, `security_mfa_user_status_unavailable`, `settings_category_parent_brand_presence_description` এবং `settings_category_parent_security_status_reason`-এর apostrophe escape করা হয়েছে।
  - Build workflow-এর `[debug-only]` push behavior বজায় আছে; Unit tests ও Android lint এই corrective push-এর জন্য skip হবে, Debug APK build চলবে।
- **Changed files:**
  - `app/src/main/res/values/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHA:** `149c2cf70338062951c351228885a1c35ca7ca35`
- **Validation:** Run #755-এ resource merge failure-এর log পড়ে source correction লেখা হয়েছে। এই correction-এর পর নতুন Debug APK build ফলাফল এখনো অজানা। কোনো unit test বা Android lint চালানো হয়নি।
- **Remaining work:** নতুন Debug APK run-এর build result ও artifact সংগ্রহ করা।
- **Next task:** সর্বশেষ debug-only workflow run সম্পন্ন হওয়া পর্যন্ত অপেক্ষা করা; সফল হলে APK artifact URL সরবরাহ করা, ব্যর্থ হলে নির্দিষ্ট build error source-এ সংশোধন করা।

## 85. Debug APK compile failure handoff

- **Updated at:** 2026-12-31
- **Status:** IN_PROGRESS
- **Epic / Feature:** Android delivery → Debug APK compile readiness
- **Implemented:**
  - Debug-only workflow dispatch/push path কার্যকর হয়েছে; run #756-এ কেবল `Build debug APK` job চলেছে এবং Unit tests ও Android lint skip হয়েছে।
  - Bengali duplicate resource ও default English string apostrophe resource-merger blocker সংশোধনের পর build Kotlin compilation পর্যায়ে পৌঁছেছে।
  - Run #756 compile log-এ 345টি diagnostic line পাওয়া গেছে, যেগুলো প্রধানত 20টি source file-এ API/contract drift, missing Android `R` imports, literal escaped newline syntax, unresolved feature types/methods এবং named-argument mismatch-এর cascading diagnostics।
- **Changed files in preceding delivery batch:**
  - `.github/workflows/build-apk.yml`
  - `app/src/main/res/values-bn/strings.xml`
  - `app/src/main/res/values/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Relevant commits:** `5516695af073a164fd5e4472289dda6d486221e7`, `142c3b79afb2fdb3f2cb5ee4093c9a8e3d56c9a3`, `4cc8b4bafa6db14a10fc124cb9819bd21d97cd50`, `543ef5d5913f0398cfade920ca0594047341caf7`, `149c2cf70338062951c351228885a1c35ca7ca35`, `d39016755b73e1fe7285d9dc7bdcad7866a1bc23`
- **Build outcome:** Run #753 failed on duplicate Bengali resource; run #755 passed resource merge but failed on invalid apostrophe escaping; run #756 passed resource merge but failed at `:app:compileDebugKotlin`. কোনো APK artifact তৈরি হয়নি। Unit tests ও Android lint কোনো run-এ চালানো হয়নি।
- **Primary compile-blocked files:**
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/ParentAdminNavigation.kt`
  - `app/src/main/java/com/mmbazaar/admin/PeopleManagementActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductCatalogView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/settlement/data/SupabaseResellerSettlementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/settlement/presentation/ResellerSettlementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryLocalizer.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierFinanceRepository.kt`
- **Remaining work:** Kotlin compile blockers resolve না হওয়া পর্যন্ত Debug APK artifact তৈরি সম্ভব নয়। একাধিক feature contract-এর mismatch আছে; কোনো business/financial contract না বুঝে signature বা data semantics অনুমান করে বদলানো যাবে না।
- **Next task:** Compile diagnostics-এর প্রথম root-cause batch থেকে শুরু করে missing imports, literal newline corruption ও local syntax errors ঠিক করা; এরপর Own order/finance, Parent brand-presence/settings, Reseller settlement/orders এবং Supplier finance-এর typed interface/model contract মিলিয়ে implementation ঠিক করা। শুধুমাত্র Debug APK build workflow ব্যবহার করতে হবে; unit tests ও lint skip থাকবে।

## 86. Debug APK compile blockers resolved and APK artifact delivered

- **Updated at:** 2026-12-31
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Epic / Feature:** Android delivery → Debug APK build; compile blocker remediation
- **Implemented:**
  - Own Business shell-এর duplicate/missing header reference সরানো হয়েছে; Own Order Detail Actions interface-এ বিদ্যমান controller capability-গুলোর typed method contract যোগ এবং return/QC/stock-recovery model imports সম্পূর্ণ করা হয়েছে।
  - Own customer collection repository contract-এ payment channel parameter যোগ করে controller ও Supabase adapter-এর signature এক করা হয়েছে; UI-তে collection channel selector সংযুক্ত হয়েছে।
  - Own stock-operation Bengali interpolation-এর invalid identifier parsing সংশোধন; dashboard controller থেকে Android Context/resource dependency সরানো এবং resource-using Own dashboard/product/inventory views-এ app R imports যোগ করা হয়েছে।
  - Parent brand presence profile-কে top-level model এবং scoped settings repository-র member API করা হয়েছে; Settings category localization adapter-এর malformed newline syntax এবং Activity import/rendering সংশোধন করা হয়েছে।
  - Reseller shell-এর duplicate header, duplicate companion declaration, Locale import এবং malformed activity-result callback syntax সংশোধন করা হয়েছে; order evidence action-এর malformed newline syntax ঠিক করা হয়েছে।
  - Reseller settlement dispute archive projection-এ model fields যোগ এবং review-queue loading state-এর সঠিক state source ব্যবহার করা হয়েছে।
  - Supplier drawer-এ authenticated principal resolve করা এবং Supplier finance response errors-এ operation context দেওয়া হয়েছে।
  - People Management-এর missing common load-more string English ও Bengali resource-এ যোগ করা হয়েছে।
  - সব সংশোধন সরাসরি `main` branch-এ করা হয়েছে। Build workflow-এ Debug-only dispatch behavior বজায় ছিল।
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/ResellerBusinessActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/settings/data/SupabaseScopedSettingsRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryLocalizer.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductCatalogView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/settlement/domain/ResellerSettlement.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/settlement/presentation/ResellerSettlementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierFinanceRepository.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Build result:** GitHub Actions run #780 (`52920301199`) completed with conclusion `success`. `Build APK` and `Upload APK artifact` both succeeded. Unit Tests and Android Lint were explicitly skipped. No test, lint, audit or separate verification job was run.
- **Build source commit:** `b2ca5b511dc2c7fbf2f0ed075aee2a8b72e4b5d6`
- **Artifact:** `mmbazaar-final-admin-debug-apk`, artifact ID `18310239790`, ZIP size 5,737,779 bytes, expiry 2027-01-14. Extracted `app-debug.apk` to `/mnt/data/MM_BAZAAR_Admin_Debug.apk` (6,502,784 bytes).
- **Remaining work:** Debug APK build completed. Full app test/lint/functional verification remains intentionally unperformed. Remaining product roadmap features listed in prior handoffs are still incomplete.
- **Next task:** Continue the next unfinished Own Business Purchase/Order/Customer/Finance localization and feature-completeness work from the previous roadmap handoff; do not claim whole-app verification from this APK build.

## 87. Master Remaining Coding Backlog — পরবর্তী Agent-এর authoritative work queue

- **Updated at:** 2026-12-31
- **Status:** IN_PROGRESS
- **Epic / Feature:** Project-wide implementation completion → Remaining code inventory and execution handoff
- **Blueprint authority:** `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md` অপরিবর্তিত থাকবে। এই section কেবল agent-দের জন্য implementation backlog; Blueprint-এর scope, business rule বা priority পরিবর্তন করে না।
- **Guide update:** `PROJECT_GUIDE.md` Section 14-এ এই backlog অনুসরণ, source-first duplicate prevention, P0–P3 priority এবং CODE ONLY execution rule বাধ্যতামূলক করা হয়েছে।
- **Progress interpretation:** নিচের item-গুলো current handoff-এ অসমাপ্ত/আংশিক হিসেবে চিহ্নিত candidate scope। প্রতিটি item-এর আগে agent সংশ্লিষ্ট source ও backend contract দেখে status নির্ধারণ করবে। কোনো sub-feature আগে থেকেই বাস্তবায়িত থাকলে পুনরায় লিখবে না; শুধু missing অংশ implement করবে। এই তালিকা full repository audit বা test result নয়।

### 87.1 P0 — Core foundation, identity, access ও audit

- [ ] **Parent Admin authentication/session completeness:** login/logout, session lifecycle, expiry/refresh, revoke-other-sessions, device/session visibility, recovery/error states; বিদ্যমান implementation extend করতে হবে।
- [ ] **User & staff lifecycle:** invitation, activation, suspension, role assignment, offboarding, session/token revocation এবং access history।
- [ ] **Granular RBAC:** sector × module × action × record scope; UI visibility-এর পাশাপাশি Supabase RLS/RPC/server-side enforcement; fail-closed behavior।
- [ ] **MFA enforcement ও recovery:** বর্তমান read-only MFA readiness থেকে approved enrollment/challenge/recovery/enforcement flow; unsupported provider capability বানিয়ে নয়।
- [ ] **Maker-checker / approval foundation:** sensitive money, stock, refund, discount, access ও destructive action-এর requester/approver separation, limits, expiry, escalation, rejection ও audit।
- [ ] **Immutable audit event coverage:** actor, role/agent, action, target/source IDs, before/after, reason, timestamp, correlation/trace ID; sensitive data minimization।
- [ ] **Security & fraud controls:** rate limiting, suspicious login/action flags, duplicate/abuse detection, evidence access control, secret isolation, privacy request/access logging।
- [ ] **Parent Admin overview completion:** authorized consolidated read-only metrics, source lineage ও drill-down; কোনো business ledger/data merge নয় এবং existing dashboard formulas approval ছাড়া বদল নয়।
- [ ] **Cross-app boundary enforcement:** Own/Supplier/Reseller route, session context, repository, data ownership ও permission isolation; authorized API/event ছাড়া cross-app access নয়।

### 87.2 P0 — Independent Order Management System (Own / Supplier / Reseller পৃথক policy)

- [ ] **Own OMS completion:** order queue/list, search (ID/customer/phone/tracking/payment ref), filters, sorting, pagination, saved views, assignment, priority, tags, internal/customer notes, attachments, timeline।
- [ ] **Order create/edit safeguards:** all supported source channels, customer/address capture, duplicate prevention, idempotent create/update, reasoned edits, immutable line/price/discount/charge/tax snapshots।
- [ ] **Lifecycle completion:** Draft/Pending/Confirmed/Processing/Packed/Shipped/Delivered এবং policy-supported Cancelled/Return Requested/Returned/Refund Pending/Refunded/Replacement; invalid transition rejection, role/sector guard, transition history।
- [ ] **Reservation & stock integration:** availability projection, reserve/release, expiry/recovery, concurrent order safety, cancel/return/replacement linkage; stock ledger reconciliation।
- [ ] **Fulfilment completion:** pick/pack checklist, picker/packer assignment, package/label/invoice/manifest, partial fulfilment/split shipment/backorder only where policy supports, dispatch and tracking।
- [ ] **Delivery state completion:** shipment assignment, courier event mapping, delivery attempts, proof-of-delivery, failed reason, reattempt/RTO, COD expected/collected/settled status।
- [ ] **Bulk operations & exception queue:** preview, affected count, per-row errors, permission check, confirmation, SLA/aging, escalation, safe retry/recovery।
- [ ] **Supplier-owned order/procurement workflow:** Supplier app-এর নিজস্ব order intake, confirmation, processing, fulfilment, shipment, delivery, cancellation/return ও order timeline; Own order table/ledger reuse করে ownership merge নয়।
- [ ] **Reseller-owned order workflow:** reseller attribution, customer capture, own order visibility boundary, base-price/margin snapshot, fulfilment coordination, cancel/return/reversal; অন্য reseller-এর record access নিষিদ্ধ।
- [ ] **Order detail/action completeness:** প্রতিটি button/menu/icon action-এর stable ID, permission, confirmation, result/error/retry, audit event ও localization; dead/no-op control নয়।

### 87.3 P0/P1 — Own Business procurement, inventory ও warehouse

- [ ] **Purchase planning/requisition:** manual request, reorder-triggered request, required-by date, item/quantity/cost estimate, owner ও approval।
- [ ] **RFQ & quotation:** supplier invitation, quote line comparison, lead time/MOQ/terms, negotiation history, selection reason ও approval।
- [ ] **Purchase Order:** draft/submit/approve/send/acknowledge/revise/partial receive/close/cancel, line-level quantity/cost/charge/tax/terms, change reason ও audit।
- [ ] **Goods Receiving (GRN):** PO-linked receiving, partial/over/under/extra/damaged quantity, discrepancy, evidence, receiving actor/time।
- [ ] **Quality Control:** inspection checklist/sample, pass/fail/quarantine/return disposition, defect evidence, approval ও supplier claim।
- [ ] **Three-way invoice match:** PO vs GRN vs supplier invoice; variance queue, tolerance/approval policy, debit/credit note এবং payable linkage।
- [ ] **Supplier returns/disputes:** return request, replacement/credit, claim evidence, resolution history ও supplier scorecard।
- [ ] **Warehouse master:** multiple warehouse/location/bin, zone, capacity/active state, address, authorized operators।
- [ ] **Stock movement coverage:** receive, put-away, transfer, issue, pick, pack, dispatch, return, adjustment, damage, quarantine, write-off; immutable movement reference।
- [ ] **Stock count:** cycle/full count, blind count where applicable, recount, variance investigation, approval, adjustment journal ও audit।
- [ ] **Inventory projections:** on-hand/available/reserved/damaged/returned/in-transit/quarantine; stock ageing, low-stock, reorder/safety stock; valuation policy অনুমোদিত না হলে valuation rule উদ্ভাবন নয়।
- [ ] **Barcode/QR & scan workflow:** SKU/variant/bin scan, quantity validation, mismatch guard, offline queue/replay যেখানে architecture সমর্থন করে।
- [ ] **Own Product & Catalogue completion:** category tree, attributes, variants, SKU/barcode, media rights/alt text, supplier mapping, cost/price history, approval/revision, bundle/kit, duplicate handling, bulk import/export dry-run ও row-level error; ইতোমধ্যে থাকা Product Catalog implementation extend করতে হবে।

### 87.4 P0/P1 — Payments, COD, returns ও financial reconciliation

- [ ] **Payment records:** cash/COD/bank/MFS/approved gateway attempt, reference, status, verification, evidence, partial/full allocation ও duplicate prevention।
- [ ] **Payment gateway adapter:** provider contract, webhook signature, idempotency, event replay protection, status mapping, timeout/unknown outcome recovery।
- [ ] **COD lifecycle:** order-wise expected, courier-collected, courier-remitted, bank/MFS credited, short/excess/failed settlement ও discrepancy queue।
- [ ] **Bank/MFS reconciliation:** statement import (existing Own statement import flow extend), parser/mapping, duplicate reference collision, candidate matching, explicit allocation, reversal, private evidence, dispute/chargeback, history/pagination ও process-recreation-safe retry।
- [ ] **Refund/partial refund:** eligibility, approval, amount cap, original payment linkage, payment execution reference, failure/unknown state, reversal/compensation, customer communication।
- [ ] **Return/RMA:** request, eligibility, receive, inspection, restock/quarantine/damaged disposition, replacement/exchange, refund linkage ও audit।
- [ ] **Courier claims:** lost/damaged parcel, claim evidence, expected recovery, approval, resolution ও finance linkage।
- [ ] **Own Finance completion:** expense categories/entry, payment channel, cash drawer, cash-in/out, daily close, bank/MFS/cash reconciliation, income/expense ledger, payable/receivable, statement and dispute workflows।
- [ ] **Supplier Finance completion:** supplier delivery expense, customer collection, MM BAZAAR share/remittance, supplier payable/receivable, payment proof, allocation, dispute, reversal ও supplier-only ledger; already implemented expense/remittance/evidence parts duplicate নয়।
- [ ] **Reseller Finance completion:** customer collection vs reseller margin payout পৃথক, payable allocation, eligible/approved/paid/reversed margin, payout batch, proof, dispute, reversal ও reseller-only ledger; already implemented payout/evidence parts duplicate নয়।
- [ ] **Accounting core:** Chart of Accounts, journal/voucher/receipt/invoice/debit-credit note, double-entry postings where required, sector cost centres, COGS, capital/liability, tax/VAT configurable policy, trial balance, general ledger।
- [ ] **Financial statements & close:** P&L, cash flow, balance sheet, aging, budget-vs-actual, daily/monthly close, period lock, correction journal, source-ledger drill-down; closed period destructive edit নয়।
- [ ] **Money correctness:** exact decimal/minor units, immutable financial facts, idempotency keys, reconciliation, audit, reversal/compensating entry; floating-point money calculation নয়।

### 87.5 P1 — Supplier Business independent application

- [ ] **Supplier profile & verification:** legal/business/contact/address/document records, terms, category coverage, service area, status, re-verification, restricted document access।
- [ ] **Supplier dashboard:** supplier-only sales/order/fulfilment/delivery/expense/collection/remittance/settlement/quality KPIs with lineage and drill-down।
- [ ] **Supplier catalogue/source management:** manual/API/import source, SKU mapping, sync status/history, validation, duplicate/error queue, approved product feed।
- [ ] **Supplier pricing rules:** base price, markup/percentage, override, effective date/version, margin preview and approval; Own pricing state shared নয়।
- [ ] **Supplier order management:** supplier-owned order inbox, acceptance/rejection, preparation, fulfilment, dispatch, delivery, customer collection and exceptions।
- [ ] **Supplier delivery management:** delivery charge/expense, courier/provider mapping, proof, failed delivery, claim and expense reconciliation।
- [ ] **Supplier customer collection:** collection channel/reference/evidence, partial/full collection, allocation and reconciliation; MM BAZAAR remittance থেকে পৃথক।
- [ ] **Supplier remittance/settlement:** eligible payable, calculation source, batch, approval, actual payment, proof, dispute, reversal, history ও statement।
- [ ] **Supplier customer/support handling:** only authorized supplier-owned/customer-linked context, communication log, complaint and SLA; cross-sector privacy বজায়।
- [ ] **Supplier reports/settings/staff:** supplier-specific reports, preferences, role/permission, notification, audit ও independent configuration।

### 87.6 P1 — Reseller Business independent application

- [ ] **Reseller onboarding:** application, unique ID, verification, agreement, active/warning/suspended/terminated lifecycle, group/territory ও contact।
- [ ] **Reseller dashboard:** reseller-owned sales/order/customer/margin/eligible payable/payout/return KPIs; source lineage ও drill-down।
- [ ] **Approved product feeds:** Own/Supplier approved source selection, sync/mapping, availability, price version, feed error ও access entitlement।
- [ ] **Reseller pricing/margin engine:** base price, markup/percentage/override, product/category/tier rule only where policy allows, effective date/version, final customer price preview।
- [ ] **Reseller order intake:** channel attribution, customer/address, source snapshot, duplicate guard, order status visibility and permitted edits।
- [ ] **Reseller fulfilment coordination:** order confirmation, supplier/Own fulfilment reference, shipment/tracking, delivery proof, failure/return state; ownership boundary explicit।
- [ ] **Margin ledger:** pending/eligible/approved/paid/reversed states, immutable base/final/margin snapshot, cancel/return/refund adjustment।
- [ ] **Settlement/payout:** payout batch, manual allocation, evidence, dispute, approval, actual payout reference, statement, reversal and history।
- [ ] **Reseller customer collection:** collection records/evidence separate from margin payout; allocation and reconciliation।
- [ ] **Reseller risk/performance:** performance scorecard, abuse flags, training/communication, dispute and suspension controls।
- [ ] **Reseller reports/settings/staff:** reseller-only reports, notifications, roles, access, settings and audit.

### 87.7 P1 — CRM, support, communication ও documents

- [ ] **Customer 360:** profile, verified contacts, address book, consent/preferences, tags/segments, lifetime value and complete order/payment/return/ticket/communication timeline।
- [ ] **Privacy controls:** purpose/role-based access, access log, correction/export/deletion request lifecycle where applicable, consent/opt-out enforcement।
- [ ] **Support ticket system:** inbox, category, priority, owner, status, SLA, escalation, linked order/payment/return, internal notes vs customer reply।
- [ ] **Communication center:** approved email/SMS/push/WhatsApp adapters, templates, delivery logs, retry, consent and provider failure handling।
- [ ] **Knowledge/document management:** document vault, file metadata, access scope, version, retention/archive, secure evidence preview/download and audit।
- [ ] **Task/calendar/workforce:** task assignment, due date, reminders, delegation, workflow queues, staff schedule/availability where specified।

### 87.8 P1/P2 — Pricing, marketing, analytics ও reports

- [ ] **Pricing governance:** sector/channel/customer/reseller price lists, cost build-up, margin visibility, effective date, version/history ও approval।
- [ ] **Promotion engine:** coupon/voucher/bundle/flash sale/free shipping, eligibility, usage cap, stacking, budget, margin impact preview ও approval।
- [ ] **Campaign management:** calendar, channel, audience, budget, content approval, product/campaign attribution ও reseller asset distribution।
- [ ] **Growth/retention:** repeat purchase, consent-based follow-up, referral/loyalty only with explicit rules and abuse controls।
- [ ] **KPI dictionary:** formula/version, source lineage, freshness, sector ownership ও metric definitions।
- [ ] **Reports:** sales/order funnel, cancellation/return/AOV/margin, product profitability, stock turnover/ageing, procurement/supplier scorecard, reseller margin/settlement, payment/COD/refund, courier SLA/RTO, customer cohort/support SLA, campaign ROI only where reliable।
- [ ] **Report UX:** role/sector/date filters, drill-down, saved reports/views, scheduled exports, CSV/XLSX/PDF permissions and formula-injection protection।
- [ ] **Dashboard completion:** period comparison, actionable alerts, customizable widgets/saved layout, role-specific layout; synthetic metrics নয় এবং existing formula অনুমতি ছাড়া বদল নয়।

### 87.9 P1/P2 — Settings, integration hub, automation ও notifications

- [ ] **Four isolated Settings scopes:** Parent Admin, Own, Supplier, Reseller; each scope-এর category inventory, typed schema, validation, search, save state, version/history, approval, rollback ও permission।
- [ ] **Settings category completion:** business profile, catalogue, inventory, pricing, order lifecycle, fulfilment, customer, payment, finance/report, supplier/reseller rules, staff/roles, locale/timezone/currency, notification, integration, security/agent governance।
- [ ] **Integration registry:** provider configuration, credential reference (secret value UI/log/source-এ নয়), health/status, capability, version, enable/disable, rotation ও audit।
- [ ] **Courier integrations:** create shipment, label/manifest, tracking webhook, delivery event, COD settlement and retry/reconciliation।
- [ ] **Payment integrations:** payment initiation/status, webhook verification, refund, settlement statement and provider-specific error mapping।
- [ ] **Notification integrations:** email/SMS/push/WhatsApp provider adapters, templates, consent, delivery status and retry।
- [ ] **Webhook infrastructure:** signed payload, timestamp/replay defense, idempotency, event inbox, retry/backoff, dead-letter queue, manual replay permission ও audit।
- [ ] **Automation/workflow engine:** trigger, condition, action, schedule, approval gate, run history, failure/retry, pause/kill switch; sensitive action auto-execute নয়।
- [ ] **Notification center:** in-app inbox, unread/read/archive, severity, actor/owner, linked record, preference, escalation and delivery channel status।
- [ ] **Global search/command surface:** authorized cross-feature search, command palette/quick actions where device UX supports; search result must respect sector/record permission।

### 87.10 P1/P2 — Platform reliability, data quality ও operations

- [ ] **Supabase contracts:** required migrations, schema, indexes, RLS, RPC, Edge Functions, storage policies and versioned API/event contracts; existing database object duplicate নয়।
- [ ] **Data quality/reconciliation:** orphan/mismatch detection, duplicate detection, source-of-truth lineage, exception queue, repair proposal and audited correction।
- [ ] **Operational observability:** structured logs, metrics, tracing, correlation IDs, crash/error monitoring, integration health and background-job status।
- [ ] **Performance/scalability:** pagination, query/index strategy, caching, large-list loading, image/file handling, rate limit and resource budgets।
- [ ] **Offline/resilience:** stale/offline UI states, safe local queue where supported, retry/backoff, unknown mutation outcome handling and idempotent replay।
- [ ] **Backup/recovery:** backup policy/configuration, restore/recovery procedure, incident response, rollback and operational runbook code/config/documentation।
- [ ] **Data lifecycle:** retention/archive/purge/export, privacy and evidence retention, migration/backfill strategy, safe version compatibility।
- [ ] **Feature flags/configuration:** server-governed flags, scoped rollout, kill switch and configuration history।

### 87.11 P2/P3 — Business intelligence, digital twin ও governed AI

- [ ] **Business Digital Twin data model:** Actual/Planned/Predicted/Simulated states পৃথক; source lineage, event/time model and confidence metadata।
- [ ] **Forecasting:** demand, replenishment, cash/settlement/operations forecast with version/confidence; prediction কখনো actual ledger fact নয়।
- [ ] **Simulation studio:** what-if assumptions, scenario comparison, saved scenarios; simulated outcome actual order/stock/ledger-এ post হবে না।
- [ ] **Decision journal:** recommendation, evidence, confidence, human decision, outcome and later review।
- [ ] **AI assistance:** ticket draft, OCR extraction, anomaly triage, natural-language reports under row-level permission; read/draft/shadow mode first।
- [ ] **Governed agent workforce:** stable agent identity/version, owner, purpose, scope, tool allowlist, permissions, budget/rate limit, approval, audit, evaluation and kill switch।
- [ ] **Human authority:** AI কোনো অনুমোদন ছাড়া sensitive refund/payment/stock/discount/customer-facing/destructive action execute করবে না; manual fallback থাকবে।

### 87.12 Cross-cutting mandatory completion — প্রতিটি feature/screen-এ

- [ ] Blueprint Section 36 অনুযায়ী dashboard-first app entry, app-specific hamburger drawer, full-page destination ও route/back/deep-link behavior।
- [ ] প্রতিটি screen-এর stable Screen ID/Feature ID, owner app, purpose, permission, data contract, entry/exit, responsive layout ও acceptance criteria।
- [ ] প্রতিটি button/icon/menu/card/table-row/form action-এর stable action ID, exact responsibility, permission, confirmation, success/failure/retry/recovery; কোনো dead/no-op placeholder নয়।
- [ ] UI state matrix: initial/loading/content/empty/error/offline/stale/partial/permission denied/submitting/success।
- [ ] Shared design tokens/components consistent; app-specific identity বজায়; কোনো arbitrary palette/layout বা bottom navigation as primary navigation নয়।
- [ ] বাংলা ও ইংরেজি localization: screen title, label, validation, feedback, accessibility description, date/number/currency formatting।
- [ ] Compact/medium/expanded responsive behavior, tablet/large screen, keyboard/touch, TalkBack/focus/text scaling।
- [ ] Form validation, dirty/unsaved state, destructive confirmation, duplicate/concurrency feedback, accessible touch target।
- [ ] Search/filter/sort/pagination/saved views, detail timeline, attachment, audit, bulk preview যেখানে feature-এ প্রযোজ্য।
- [ ] Loading/empty/error/offline/permission/success feedback-এর typed contract ও localized copy।
- [ ] Feature isolation: private ViewModel/repository/table/state অন্য feature direct access করবে না; typed public contract/event/use case ব্যবহার।
- [ ] Feature documentation/traceability: blueprint section → epic → feature → screen/action → source files → implementation status।
- [ ] কোনো placeholder বা UI-only mock-কে completed feature বলা যাবে না; backend persistence/authorization/ledger contract-ও বাস্তব implementation-এর অংশ।

### 87.13 Already implemented / do-not-repeat register

নিচের কাজগুলো handoff history-তে implementation হিসেবে নথিভুক্ত; নতুন agent সংশ্লিষ্ট source পুনরায় তৈরি করবে না। প্রয়োজন হলে কেবল নির্দিষ্ট missing sub-feature extend করবে:

- Parent Launcher-এ Own/Supplier/Reseller পৃথক app entry এবং permission-gated navigation foundation।
- Own, Supplier, Reseller app-এর dashboard-first shell ও পৃথক hamburger/navigation foundation-এর পূর্ববর্তী batches।
- Shared design tokens, App Header, route registry, screen contract ও navigation authorization foundation।
- Own OMS stock reservation, availability/timeline read model, lifecycle state machine, manual/admin order intake, canonical order detail, pick/pack/QC, shipment/dispatch, delivery proof, cancellation/recovery, return receiving/QC/refund এবং collection/cash/COD reconciliation-এর একাধিক foundation।
- Own statement import parser/UI, candidate allocation, collision protection/resolution, retry persistence, private evidence/SHA-256, archive/retention, typed evidence, dispute/chargeback workflow-এর একাধিক foundation।
- Supplier delivery expense, private fulfilment evidence, remittance idempotency/payment proof-এর foundation।
- Reseller actual payout, manual payable allocation, customer collection evidence, fulfilment evidence-এর foundation।
- Four-scope Settings persistence foundation এবং app preference runtime application।
- Parent Brand Presence/social channel/share preview/copy/navigation quick access/localization।
- Parent People/Activity/Global Overview, Settings, Security/Session/MFA, Settings category/registry, authentication/launcher, Own navigation/dashboard, Product/Inventory এবং controller feedback-এর বাংলা/ইংরেজি localization batches।
- Debug APK compile blockers সংশোধন ও Debug APK artifact delivery (Actions run #780); এটি পুরো application feature-complete বা tested হওয়ার প্রমাণ নয়।

**Do-not-repeat rule:** উপরোক্ত তালিকায় কোনো feature-এর foundation আছে মানেই পুরো epic complete নয়। Existing source-এর public contract ও missing state/permission/error/recovery/locale/backend behavior দেখে কেবল বাকি অংশ লিখবে। একইভাবে 87.1–87.12-এর checkbox source inspection ছাড়া tick করা যাবে না।

### 87.14 Next-agent execution queue

1. **বর্তমান task — Own Business Purchase/Procurement continuation [IN_PROGRESS → Batch 232 completed]:** প্রথম procurement backend batch এখন আছে (Section 88); পরবর্তী agent RFQ/quotation comparison, invoice variance review/approval ও payable posting contract, vendor/PO/GRN detail read models, এবং Android screen/controller/navigation integration সম্পন্ন করবে। Existing simple purchase ledger screen/RPC duplicate করবে না।
2. পরবর্তী task — Own Business Customer/CRM এবং Support-এর পূর্ণাঙ্গ profile/timeline/ticket/consent flow।
3. পরবর্তী task — Own Business Finance/Accounting: existing expense, cash drawer, statement, collection ও COD workflows-এর সঙ্গে ledger/COA/journal/receivable/payable/close integration।
4. পরবর্তী task — Own OMS remaining queue/SLA/bulk/assignment/search/filter এবং delivery/return/replacement gap পূরণ।
5. এরপর Supplier Business-এর missing catalogue/order/fulfilment/customer collection/remittance/settlement screens।
6. এরপর Reseller Business-এর missing onboarding/feed/pricing/order/customer/margin/payout/settlement screens।
7. এরপর shared cross-cutting CRM/support, integrations, notification, reporting, workflow, security/operations এবং P2/P3 intelligence।
8. প্রতিটি batch-এর আগে dependencies যাচাই, duplicate prevention, implementation শেষে এই Progress/Handoff file-এ নতুন numbered entry এবং updated queue/status।

- **Changed files in this documentation batch:** `PROJECT_GUIDE.md`; `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`।
- **Commit SHA:** PROJECT_GUIDE update: `f709716f507c200634dac2f6e2bf9e447e7b209f`; backlog/handoff update: `062caff0a423ce11e6f0427c49b1433dfd987cae`.
- **Validation:** Documentation-only code writing. কোনো build, test, compile, lint, audit, check, verification বা runtime execution চালানো হয়নি।
- **Remaining work:** Section 87-এর backlog item-গুলো বাস্তব source/backend contract অনুযায়ী একে একে implement করা; checkbox কেবল বাস্তবে code লেখা ও handoff update-এর পর mark হবে।
- **Next agent task:** Section 87.14-এর প্রথম task — Own Business Purchase/Procurement-এর বর্তমান implementation inspect করে missing requisition/RFQ/quotation/PO/GRN/QC/three-way invoice match code-এর পরবর্তী coherent slice লেখা। CODE ONLY, main branch only; Master Blueprint অপরিবর্তিত।


## 88. Own Business procurement backend foundation and Android contracts

- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Own Business / Blueprint Section 6.1 Product sourcing & procurement.
- **কাজ:** Existing simple Own purchase ledger এবং inventory stock-in RPC অক্ষুণ্ণ রেখে পৃথক Own procurement domain foundation যোগ করা হয়েছে। Vendor directory schema, purchase requisition ও line items, review/approval, approved requisition থেকে PO issue, partial goods receipt/GRN, receipt inspection, accepted quantity থেকে Own stock ও canonical inventory purchase ledger-এ atomic stock-in, procurement audit trail এবং procurement overview RPC যোগ হয়েছে। Supplier invoice ও line model এবং PO/accepted-GRN/price ভিত্তিক initial three-way match outcome (matched/variance) যুক্ত হয়েছে। Android-এর জন্য typed procurement contracts এবং authenticated Supabase RPC repository adapter যোগ হয়েছে। Supplier Business-এর vendor/finance records বা ledger reuse করা হয়নি।
- **Backend capabilities added:** own_business.procurement_vendors, purchase_requisitions, purchase_requisition_items, purchase_orders, purchase_order_items, goods_receipts, goods_receipt_items, supplier_invoices, supplier_invoice_items, procurement_audit; RLS enabled and direct client table access revoked. Mutations use private SECURITY DEFINER functions with permission checks and public SECURITY INVOKER RPC wrappers.
- **Changed/created files:**
  - supabase/migrations/20261231130000_own_business_procurement_lifecycle.sql
  - supabase/migrations/20261231131000_own_procurement_vendor_and_invoice_matching.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 2ff0d1b507b748331dea91468cacf9c720732fbb; 00374009bf88564089d6b0dd36561ff30a54872e; 905ca92e47ad52a626f0c3675fb80dd8f6fe46a5; d6bad3c216a537c0b4459bbd01d2cf8cfc5acfce.
- **Do-not-repeat additions:** Do not recreate the above procurement tables/RPCs/contracts/repository. Extend them for missing RFQ/quotation, detailed read models, variance resolution/approval and payable posting. The pre-existing OwnPurchaseRepository and SupabaseOwnPurchaseRepository remain the simple direct purchase-ledger path; do not replace or duplicate that workflow.
- **Screen/action traceability:** Backend RPC and typed repository contracts are present. The procurement dashboard, vendor management UI, requisition editor/review UI, PO issue/detail UI, GRN receiving/inspection UI and invoice review UI are not yet wired into the app navigation or presentation layer.
- **Remaining/blockers:** RFQ and quotation comparison; PO/GRN detail pagination and read RPCs; explicit invoice variance review/approval and safe payable/finance integration; vendor archive/reactivate; Android controller, state, premium screens, localized resources and app navigation wiring; procurement attachment/evidence handling. No payable was posted automatically by invoice registration.
- **Next single task:** Continue Own Procurement end-to-end by adding RFQ/quotation and invoice variance approval/payable-safe contract, then wire the new repository into the existing Own Purchase destination with full vendor → requisition → PO → GRN/QC → invoice screens and Bengali/English UI states. Keep accepted-stock posting idempotent and preserve the current simple purchase ledger path.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 89. Own Business procurement RFQ/quotation, invoice approval and app integration

- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Own Business / Blueprint Section 6.1.
- **কাজ:** Procurement-এর RFQ creation ও invited vendor tracking, quotation line capture, quotation comparison, selected quotation থেকে approved requisition-এর ভিত্তিতে PO award, invoice variance/matched review approval/dispute, PO detail ও GRN inspection detail read RPC যোগ হয়েছে। Android application composition root-এ procurement repository register করা হয়েছে; controller-এ RFQ, quotation, award, invoice review এবং PO/GRN detail load actions যুক্ত হয়েছে। Existing Own Purchase destination থেকে পৃথক Procurement Control Center full-page view খোলা যায়; vendor create এবং purchase requisition submit UI যুক্ত হয়েছে।
- **Changed/created files:**
  - supabase/migrations/20261231132000_own_procurement_rfq_quotation_invoice_review.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnPurchaseView.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 3d7cbfd53dcec344d835c4236c8be1cc47a83aa2; 7bff107a657ebdd553d85d9c4ab5511c9b480a0b; 5ca712a33c66eda1babde0196d42257865d042ec; 4268465485e5a3afddceea2069a746006e99a964; e90d42e5ec9415e70f989ebab99adc858a175e7f; ceeab1b2662774f5220be0c4877d8b53daf44cb3; e3e175d070e5a687b1bd15a362beecb101146ca4; 052ca38e338ef8efbd3c6c14c2ed9246bc287bca; 8d552d8138f5810964fb3184d046c4513cd9bad1.
- **Do-not-repeat additions:** Do not recreate RFQ/quotation tables, comparison/award RPCs, invoice review RPC, procurement detail RPCs, controller, repository adapter or Control Center entry/view. Continue only missing workflow states and presentation actions.
- **Screen/action traceability:** Existing Own Purchase screen now opens Procurement Control Center. Vendor create and requisition submit are wired to controller/repository/RPC. The overview displays vendor/requisition/PO/GRN summary. RFQ/quotation capture/comparison/award, PO receipt, GRN inspection, invoice registration/review are available as domain/repository/controller operations but their complete forms and detail action UI are not yet exposed in the view.
- **Remaining/blockers:** Complete RFQ and quotation forms/comparison UI; requisition line detail and review UI; PO create/detail/receive UI; GRN inspection UI; supplier invoice register/match/review UI; procurement audit timeline and evidence attachments; add bilingual string resources and refined error/empty/offline/loading state mapping; safe payable posting integration with Own Finance after accounting contract is defined. Existing invoice approval records approval/dispute only and intentionally does not create payable or payment.
- **Next single task:** Finish the Procurement Control Center presentation end-to-end: detail read models and interactive actions for RFQ/quotation, PO receiving, GRN QC, invoice matching/review; add Bengali/English resources and precise permission/error/retry states. Do not repeat backend migrations or simple purchase-ledger implementation.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 90. Own Procurement end-to-end operational presentation and quotation workflow

- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Own Business / Blueprint Section 6.1.
- **কাজ:** Procurement Control Center-এ requisition detail ও approve/reject action, approved requisition থেকে multi-vendor RFQ creation, invited vendor ও approved line read model, vendor quotation capture, quotation comparison ও award-to-PO action, PO detail এবং partial goods receiving form, GRN detail এবং accepted/rejected QC form, supplier invoice registration form এবং invoice approval/dispute action যুক্ত হয়েছে। PO detail-এ vendor identity snapshot-এর পাশাপাশি vendor ID পাঠানো হয় যাতে invoice registration সঠিক vendor/PO scope-এ থাকে। সব action authenticated repository/controller/RPC path দিয়ে যায়।
- **Changed/created files:**
  - supabase/migrations/20261231133000_own_procurement_detail_read_models.sql
  - supabase/migrations/20261231134000_own_procurement_rfq_detail_read_model.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 59ae16558740481636d57a2085eb5f3d84c73e59; 609f5e5ab8b33d95716b06f2a474fd9f203d9a0c; fbbd5168fe9bd062f6ec8976a46251865cbfad710; bc33754c30a657492498341df3916de162040f79; 108e7c2b24a0c1f077c42e1e3e3546048f26ff1c; 7678b8c9bcdd06b2f0e021d916ae051825156db0; c46e310a312b451e60480c359758fb69f8a82537; 437d1c3578312d481e1570b0f29badee0f4a2787; 6a1d0509610dd7c89bf880f1c6924ebe8be70750; 03f23c18ecd2ed3c0414f43177a32e7dda39779f; 71d8012b3ec6f318399b15175c2b4c20e0761cb4; b54b514941d9791d68fbca1e2af5d00bf85d3404; 2ff67149d6e33ad6851b9ffcb7cb05e20cbe2497; dab15588e102448ae55fe85990f8fb0a59ec57cd; 5dfee7ee543e5b1dac9158b3e0cee49e5af0b39f; bb9b726a73c3e585a958b50d621ba966d898a39a; fc54fc1f5e03ca61574f5fe2de29a37820e67e00; 1ec494ba796a34add1a0678c143e7ef2123ac6e6.
- **Do-not-repeat additions:** Do not recreate the procurement detail read models, RFQ detail model, vendor quotation capture, RFQ award, PO receipt, GRN inspection, supplier invoice registration/review forms, or vendor ID mapping.
- **Screen/action traceability:** Vendor create; requisition create/detail/approve/reject; RFQ create/detail; quotation record/compare/award; PO detail/partial receipt; GRN detail/inspection; invoice register/detail/approve/dispute are now connected to real repository/controller actions. The original simple purchase ledger remains separately accessible and unchanged.
- **Remaining/blockers:** Supplier payable subledger/finance integration after invoice approval; vendor archive/reactivation and richer terms history; supplier return/replacement and debit/credit note; invoice evidence upload and review trail; RFQ expiry/reminder; procurement cost allocation and landed-cost policy; bulk requisition/PO operations; bilingual resource-backed copy, responsive/tablet refinement, typed error mapping and accessibility pass. Invoice approval currently does not post payment or a full double-entry accounting journal.
- **Next single task:** Implement the Own Business supplier payable subledger and link approved supplier invoices to an immutable, idempotent payable fact with vendor/invoice snapshots, due-date aging and finance-only access; do not execute actual payment or invent a bank transfer.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 91. Own Business supplier payable subledger and invoice approval integration

- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P0/P1 — Own Business Finance & Procurement.
- **কাজ:** Approved Own supplier invoice-এর জন্য dedicated Own-only supplier payable subledger যোগ হয়েছে। Invoice approval এবং payable creation একই database transaction-এ হয়; invoice ID unique key হওয়ায় retry-তে duplicate payable হয় না। Vendor name, invoice number, amount ও due date payable row-তে snapshot করা হয়। Initial invoice-approved event append-only event table-এ লেখা হয়। Finance permission ছাড়া payable list/detail পড়া যায় না; Android procurement controller/view-তে Finance permission-guarded payable summary ও overdue-day projection দেখানো হয়। কোনো payment transfer বা paid status auto-set করা হয়নি।
- **Changed/created files:**
  - supabase/migrations/20261231135000_own_supplier_payable_subledger.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 1a923375dd38260d1806e05039249fcb4655684f; 839d2f969abaac51d99e22db0d0cf7c56e0ee208; 27e22d1dfaafbbabd0a7cef5de1ac8db869786e2; b1519d486f78666a5d727d7ee612f8b40d42e86a; bfd56e4226cf898e379aed856512656478a0f7e4; 8bf380ae94faeb6bd3b62a2f01e0d3fe3b4f7813.
- **Do-not-repeat additions:** Do not recreate Own supplier payable tables, invoice approval posting logic, idempotent invoice-to-payable link, payable list RPC or Android payable read model.
- **Screen/action traceability:** Procurement invoice review action now posts one payable fact when approved. Procurement Control Center shows payable amount, outstanding amount, due/overdue age; read denied state is distinct for users without finance permission.
- **Remaining/blockers:** Payable event detail/history drill-down; finance payment recording only after an authorized, audited payment workflow is designed; partial payment allocation, credit/debit note and reversal; aging buckets/statement/export; integrate payable summary into the dedicated Own Finance screen rather than Procurement summary; full accounting COA/journal posting is still separate and not claimed complete.
- **Next single task:** Continue Own Finance by adding the payable ledger and event history to the Finance destination with safe read/detail UX, then implement payment recording as an append-only, idempotent finance-authorized event with remaining-balance concurrency guard. Do not initiate an actual bank/mobile-wallet transfer.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 92. Own Finance payable ledger, event history and idempotent payment recording
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Own Business Finance / supplier payable management.
- **কাজ:** Dedicated Own Finance destination-এ supplier payable list, amount/paid/outstanding/due-date/overdue age, payable detail এবং append-only payment event history যুক্ত হয়েছে। Payment RPC Finance permission বাধ্যতামূলক করে, payable row lock করে, outstanding balance-এর বেশি payment reject করে, request_id unique idempotency ব্যবহার করে এবং payment event insert + paid amount/status update একই transaction-এ করে। Bank/mobile wallet/card channel-এর জন্য external transaction reference আবশ্যক। Android repository outcome-unknown exception ও same-request retry flow দেয়; UI স্পষ্ট করে যে এটি কেবল আগে বাস্তবে সম্পন্ন payment-এর ledger record, কোনো bank/wallet transfer initiate করে না।
- **Changed/created files:**
  - supabase/migrations/20261231136000_own_supplier_payable_payment_events.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 2aaf7972156d0da3dc610aa57a7c8a0d2ba290ab; 68c48a939b57de3d8559bb7a4099c12da73c6379; 7e9bd53a0746ac5c826bbd626257159652bd59ff; 7ed754b4646445e4b794d8624b6e9bc91b83d380; 92f08adf1376f901ad5b0ac95e8ae4dc2b186497; b8a0f250639ebfeec5f8e5e9ca9fdabfb74c8800; 18585197d34ec2206f78e066628bd95db54037ea; 4b42873cdc5e10348e1862460dd9d43fbeef453c; 59fd03b74d2964813b0d7140189bb27c691ac80d; 9edb53022aa0b2ff7342f410572f3b1003d3ff20; b1ae6bbf771585f852d01808b6ad6b5400360741.
- **Do-not-repeat additions:** Do not recreate Own payable event table, append-only trigger, payment RPC, idempotent request handling, finance repository adapter, finance state/controller, or payable payment UI.
- **Screen/action traceability:** Own Finance now reads payable ledger, opens payable detail/event history and records externally completed supplier payment with channel/reference/reason; retry reuses the same request ID after an unknown outcome. Supplier payable totals remain separate from physical cash drawer, customer collections and business expenses.
- **Remaining/blockers:** Payable CSV/export and date/status filters; evidence attachment for payment; event-level reversal/credit note with approval; supplier payment reconciliation to bank statement; Finance COA/journal and double-entry posting; aging buckets and payable statement. Payment entry is an internal record only, not a bank transfer.
- **Next single task:** Continue Own Business Finance by implementing chart-of-accounts and controlled journal foundation, then map approved expenses, supplier payable approval/payment events, customer collections, COD/bank settlements and cash drawer movements to auditable journal entries without double counting or inventing accounting policy.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 93. Own Business accounting foundation, journal approval/posting and reversal
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P0/P1 — Blueprint Sections 12.1 and 15.1–15.14.
- **কাজ:** Own-only Chart of Accounts, account hierarchy/control account metadata, non-overlapping accounting periods, period lock এবং separate reopen request + different-user approval workflow যুক্ত হয়েছে। Balanced debit/credit journal draft, submit, maker-checker review, posting, immutable posted history, linked reversal draft ও reversal posting যুক্ত হয়েছে। Trial Balance, General Ledger with opening balance/running balance, P&L summary এবং Balance Sheet summary read RPC যোগ হয়েছে। Android-এ authenticated accounting repository, state controller, COA/period/journal/statement UI এবং Finance থেকে Accounting Control Center navigation যুক্ত হয়েছে। কোনো default account বা unapproved business-event-to-account mapping seed করা হয়নি; তাই existing expense/collection/payable/stock event স্বয়ংক্রিয়ভাবে journal-এ post হয় না।
- **Changed/created files:**
  - supabase/migrations/20261231137000_own_business_accounting_foundation.sql
  - supabase/migrations/20261231138000_own_accounting_read_models_and_period_governance.sql
  - supabase/migrations/20261231139000_own_journal_reversal_workflow.sql
  - supabase/migrations/20261231140000_own_journal_reversal_reporting_semantics.sql
  - supabase/migrations/20261231141000_own_accounting_period_reopen_read_model.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/domain/OwnAccountingContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/data/SupabaseOwnAccountingRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 750aa42b08a836a5372adead6ca92bcda7186c38; a7734f469453d021ed1470fd1d6840fe6d220b2c; dc084657211ff4ca28bf22b5b5b45ef55eeb6f8f; b3cf1088675e0c2c4803378ce87a418a42222b18; 27b26864e45047c49aa2172a83a99dc173ec8a63; 8f1316375dd5e31d4c1fa948267edf1a0e4abbd7; bb6ec96d2c19b70a05c04c91bd89393d311f4854; 1337c6f799f39c8e3033fa2af1625d505f1322b8; f65729f592326fa930bc51e175993d83cc3a7c84; b9d0bb0f3bdecee27673de2af556d484689a7f86; 295e3b51205c0d5043ec64d85949c976817f5f8b; 3d9e98fa8ebd13058718f867be6c115ca1a1c1b4; bc0705b696d6d32218cc86cacbe02552df6a2133; 68e9e8975bbf81a471c77461c3f98441984900b0; 7144376954b4817f1b808c18c4b65f6c650acee4; fdebd970b11686fffa4b58c1f79e1816cacccde5; 62eff6710472241515849b71dd35182717ff97bc; b6229d8d9201708ce6ce582edcdf83223478954e; 8ff2d58bb1a79ff2bf7c672b7f9d6dd2b039547b; 0093e4b01ad1a25ebf94b2ca6acba649a6634053; f7c7e59fb2a55319e63aecfada435bbff1a3c8c7; 0a318b854c944404a871fbdc8e4247e4ffd95013.
- **Do-not-repeat additions:** Do not recreate Own COA, accounting period, reopen request, journal draft/review/post/reversal, trial balance/general ledger/P&L/balance-sheet RPCs, repository/controller/view, or Finance navigation entry.
- **Remaining/blockers:** Cash flow statement, journal attachment/source-document vault, debit/credit note, account reconciliation, audit export, fiscal-year configuration, period close checklist, reversal approval evidence, cost-centre management, full P&L/Balance Sheet drill-down, chart import/export, and resource-based bilingual/accessibility polish. Do not map or auto-post existing operational ledgers until the account mapping and accounting basis are explicitly approved; cash/accrual basis remains unconfigured.
- **Next single task:** Own Business Customer/CRM & Support: complete customer profile/contact/address/consent/history/timeline, support ticket/SLA/escalation and privacy request workflows using existing customer records and permissions; do not repeat current customer list foundations.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 94. Own Customer CRM profile, address book, consent and support ticket foundation
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Own Business / Blueprint Section 6.4 Customer service.
- **কাজ:** Existing read-only Own customer contact projection অক্ষুণ্ণ রেখে customer_key-ভিত্তিক Own-only CRM profile, address book/default address, append-only communication consent/revocation, Own order history timeline, support ticket create/list/detail/status update, assignment/SLA target storage এবং audit event backend যুক্ত হয়েছে। Android customer screen-এ profile edit, address add/archive, explicit consent grant/revoke, support ticket create/detail/status update UI/controller/repository integration যুক্ত হয়েছে। Customer identity আগের projection-এর একই user:/phone:/order: key থেকে derive হয় এবং every CRM action fully Own-owned order history validate করে। Contact verification status unverified/pending/verified রাখা হয়েছে; কোনো OTP বা external verification ছাড়া verified mark করা হয় না। SLA target operator-provided; undocumented SLA duration auto-invent করা হয়নি।
- **Changed/created files:**
  - supabase/migrations/20261231142000_own_customer_crm_and_support.sql
  - supabase/migrations/20261231143000_own_customer_identity_safe_own_order_guard.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/domain/OwnCustomer.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 45c01d365e1c20d60311dd0b48855f0ad0592d53; 48a2d042dbe3f96e3bb9c6b704add9cfd7bc8b6e; b487017cfd8c2ff8dcadccb27269ed5eaf175ba5; ef8f04a603ae566de4675630aa88459f1d71c636; 660044fb5609a57cc3d76a79b8ed29ed7dbdb08d; 5d0e7d7523ced10a9ba257e92009c018d8e6a56f; cf86b46b796ac350576d3a57412a1430faf37167; 773eebbf6fe9b52478cffe7bc2b66058736942e8.
- **Do-not-repeat additions:** Do not recreate Own customer CRM profile/address/consent/support tables, safe customer identity helpers, customer profile/address/consent/ticket RPCs, repository/controller/view actions, or customer order timeline mapping.
- **Screen/action traceability:** Existing Own customer list and CSV share remain. Customer card opens CRM profile; profile edits, address create/archive, consent grant/revoke, ticket creation, ticket detail and status update are wired. Ticket assignment is preserved during status update. Support events and consent events are append-only.
- **Remaining/blockers:** Contact verification workflow requires an actual OTP/email provider and verified callback; support SLA policy/targets and escalation workflow; ticket internal/public message thread and verified response templates; customer merge with conflict/audit workflow; privacy access/export/deletion request queue under policy; return/refund case linkage; customer feedback/product review moderation; address/contact duplicate resolution; pagination/filtering/assignment UX; bilingual string resources and responsive/accessibility polish.
- **Next single task:** Extend Own Customer CRM with privacy access/export/deletion request workflow and support ticket SLA escalation/message history/verified response templates. Deletion must remain a reviewed request and must not erase operational/financial records without an approved retention policy.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 95. Own CRM privacy requests, support escalation/messages, verified templates and feedback moderation
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Own Business / Blueprint Section 6.4 Customer service.
- **কাজ:** Customer data access/export ও deletion request queue, maker-checker review, approved access request থেকে customer profile/order/address/consent/ticket export, deletion approval-কে approved_pending_policy status-এ আটকে রাখা (কোনো data erase নয়), support ticket manual escalation (priority step-up), internal ticket note, approved response template তৈরি/review/queue এবং customer-visible response কেবল approved template body থেকে record করার backend যুক্ত হয়েছে। Ticket message delivery_status not_sent; কোনো outbound message পাঠানো হয়নি। Customer feedback/product review submission, Own order/product ownership guard, pending moderation ও separate reviewer approval যুক্ত হয়েছে। Android customer CRM screen-এ privacy request queue/review/export share, response template create/approve, internal note, approved template response, manual escalation এবং feedback capture/moderation UI যুক্ত হয়েছে।
- **Changed/created files:**
  - supabase/migrations/20261231144000_own_crm_privacy_support_escalation_templates.sql
  - supabase/migrations/20261231145000_own_customer_export_transaction_fix.sql
  - supabase/migrations/20261231146000_own_support_template_review_queue.sql
  - supabase/migrations/20261231147000_own_customer_feedback_moderation.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/domain/OwnCustomer.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 415dd1115f533089b3521497f28f89e971b21f6a; caff9f6e4fd83f4f36e08a71d75ce1ff26d37160; 1a85a4de9909cec657807bce7e0c5885aba67bf1; 76ba09bcd26d82e6655d4045927537783c4a6faa; 1aef264e6e752adc5d5068a757b4562bf7691ef9; e25d41b729e9d62f3c3769aac7245cf18a6d5501; a6a627c3929999a8f44a7e4ac44ee24a3e55d8f3; 9ac56781de148d96ace33ebb3429b6bb73b0464d; b151cbc8c11d0c87312640a127260615dedc9c15; ba1cc840fd068c40ab9ca0e10fd82427dd4753a1; de3ca6fce329d06cf4d5f7a6554b68a67c9b910b; 1a85a4de9909cec657807bce7e0c5885aba67bf1; 0cbf029d79e12ac7f1fe9326f2a587f98f5d236f; 863cda3fd8ae1dbd88750489d2c86c60f9708354; 82fba67a229b012a14f074bbc4622c22e3e221a0; e424326560dc4ab29eb1e2492e991906748bcacd; a59342fdf5f9b01242e4f1eea83a6b7285be0edc; 5972a6b6eb0b4e0b32eb5e400617c9035e0c7315; a8482f30a2790111c2bdefd108a700e2b582284f; b33632b17271e25719cd699b7850ea3b633c423b; e63b49333194e35efa569f63bcaabb0f1a6f4748; fbf317ab3b8e2865dc54616d93c80813435fa304; 3529ca0743f151d5e4c214dd964a4c8fc35f3f7f; 87fd161929134a1d5822a53175fce56e7933bf5a; 0aaccc4bf9a1992c1ca8ad1b2f399d5811b0428a.
- **Do-not-repeat additions:** Do not recreate privacy request/export workflow, deletion-policy hold, ticket escalation/message records, response template moderation, template-only customer response RPC, feedback moderation tables/RPCs, or Android actions.
- **Remaining/blockers:** Customer identity merge with conflict resolution and alias consolidation; external OTP/email verification; response template editing/versioning and outbound notification integration; support SLA target policy, timer/queue automation and escalation rules; privacy deletion execution after retention/legal policy approval; export file delivery/audit retention; customer feedback analytics/public review publication; return/refund request integration; resource-based bilingual copy/accessibility polish.
- **Next single task:** Implement audited Own customer identity merge with explicit conflict detection/resolution and alias-aware customer projection, profile/address/consent/ticket/order timeline continuity. Never merge or delete records silently; preserve original order and consent audit history.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 96. Audited Own customer identity merge and alias-aware customer history
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Own Business / Blueprint Section 6.4 Customer identity deduplication and merge.
- **কাজ:** Customer identity merge request ও maker-checker approval queue, source→canonical alias table, cycle-bounded canonical resolver, conflict detection (different non-empty display name/email এবং duplicate default address), merge reason/audit trail এবং alias-aware customer projection যুক্ত হয়েছে। Approval-এর সময় source profile তথ্য target profile-এ non-destructive merge, address/ticket/feedback/privacy request canonical customer-এ move, consent event history source key-এ immutable অবস্থায় রাখা এবং historical Own orders source identity থেকে canonical identity-তে timeline projection করা হয়। Customer list এখন merged identities canonical key-এ group করে। CRM profile/address/consent/ticket/privacy/feedback writes canonical key resolve করে। Merge-এর আগে conflicting fields/default address manually resolve করতে হয়; original orders, consent events বা audit records delete করা হয় না।
- **Changed/created files:**
  - supabase/migrations/20261231148000_own_customer_identity_merge.sql
  - supabase/migrations/20261231149000_own_customer_merge_projection_fix.sql
  - supabase/migrations/20261231150000_own_customer_merge_review_queue.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/domain/OwnCustomer.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 88a81c91ce2c7d8eb5332e71affa351acc3ee6d4; 166aa29a1bd5fe5e4a61862984aa0d5092e08f54; 59905102fe4021e3c48318cf45ad6ddd5c462c5a; ec797516deaca7b08566dde003a8c0c0661d606f; 61dd18a0db9970157c37ac0924729172c80a87f3; 02def1383363ac3343a997c76be36dcf7bbe16c9; f74f3a4f2c7034d2c311459e14e85ce658d74db4; 8298cd0fbcee9c1d3b4c8639fa84acc7d2074453.
- **Do-not-repeat additions:** Do not recreate Own customer merge request/approval, identity alias resolver, conflict guard, canonical customer list/profile projection, or Android merge queue/action.
- **Screen/action traceability:** Customer CRM supports merge request from customer profile, merge request queue, approve/reject review. A merge only occurs after a different reviewer approves and server-side conflict checks pass. Historical order and consent timelines remain available via canonical profile.
- **Remaining/blockers:** Contact verification requires OTP/email provider integration; SLA target policy and scheduled breach detection; response template editing/version history and outbound delivery connector; privacy deletion execution under approved retention policy; export download file rather than share payload; customer merge conflict resolution wizard instead of manual profile/address edit; customer feedback analytics/public display; return/refund request workflow and customer-facing portal; bilingual string resources and accessibility refinement.
- **Next single task:** Continue with Supplier Business operational completeness: supplier onboarding/KYC evidence, product acquisition/catalogue mapping, RFQ/quotation/PO fulfillment, supplier delivery, remittance/settlement, finance statement and support workflows. Keep Supplier schema, permissions, ledgers and data fully independent from Own and Reseller.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

## 97. Supplier catalogue integration sync history and operational visibility
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Supplier Business / catalogue source management and integration observability.
- **কাজ:** আগের `resellhat_sync_runs` ledger-কে reuse করে idempotent request identity ও safe sync outcome metadata যোগ হয়েছে; parallel/duplicate run table তৈরি করা হয়নি। প্রতিটি ResellHat catalogue sync-এর শুরুতে একটি unique run record তৈরি হয়; সফল/ব্যর্থ/partial outcome, fetched/imported/skipped count, provider error code/message, start/finish timestamp সংরক্ষিত হয়। Provider network timeout, non-JSON response, pagination limit, invalid product feed, catalogue read failure এবং partial import failure-এর জন্য explicit failed/partial history outcome লেখা হয়। Credential, raw API response ও sensitive provider payload history-তে রাখা হয় না। Table-এর direct access কেবল service role-এর জন্য; Android admin read permission-checked RPC ব্যবহার করে সর্বশেষ ২০টি run পড়ে। Supplier onboarding integration panel-এ sync history, run status, count summary এবং failure reason দেখানো হয়।
- **Changed/created files:**
  - supabase/migrations/20261231157000_supplier_integration_sync_history.sql (existing resellhat_sync_runs extension)
  - supabase/functions/resellhat-sync/index.ts
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierOnboarding.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierOnboardingRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/presentation/SupplierOnboardingController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/presentation/SupplierOnboardingView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 5b61c4328c0a294b134678278fdedb45c59b3a93; 338241b290dcbf645a972529315b6c8a9e9aec35; e459b13d37598eab8d25bf896911dd26d145c78f; decf092482f8e86ab3dd4fb7228b65d0440bbb97; eb21c981f03838d739e8e057c92856b5976abfc2; 3bdd4fbe34aaad39497b0a592fe50608b00eb3d5; 863c6c6f07ba48c6d6b03d36cc2f59174fa150d0; 2cba4888b836ea82fb69b49eae328f15b0c9dc08.
- **Do-not-repeat additions:** Do not create a parallel Supplier sync-run table or recreate the existing ResellHat sync ledger, its service-role write boundary, permission-checked read RPC, ResellHat run outcome recording, or Android sync history read model/presentation.
- **Remaining:** Supplier catalogue acquisition still needs staged manual/import feed, supplier SKU-to-MM BAZAAR product mapping, row-level validation/duplicate resolution, review/approval queue and approved-feed publication. Current ResellHat sync remains the only direct provider importer; new products stay inactive.
- **Next single task:** Implement Supplier catalogue acquisition staging and explicit product mapping: source batch, immutable source-row snapshot, row-level validation/error queue, duplicate supplier SKU detection, map-to-existing vs create-new decision, maker-checker approval and safe publication to the Supplier-owned catalogue. Preserve supplier ownership and never modify Own catalogue records.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

## 98. Supplier catalogue CSV staging, SKU mapping and maker-checker publication
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Supplier Business / catalogue source acquisition and governance.
- **কাজ:** Supplier catalogue-এর জন্য ৫ MB/৫০০-row bounded CSV import, UTF-8/BOM ও quoted-field parser, import template, source-row snapshot, server-side validation এবং review queue যুক্ত হয়েছে। Backend Supplier ownership scope-এ SKU uniqueness, required title/SKU, purchase/selling price, whole-number stock, HTTPS image URL, bounded metadata, duplicate-in-batch detection এবং existing Supplier SKU match করে update-vs-create mapping নির্ধারণ করে। Invalid/duplicate row আলাদা error list-এ থাকে; valid rows reviewer approval-এর আগে product catalogue-এ লেখা হয় না। Approval-এ maker-checker separation, reason requirement, active Supplier operational gate এবং transaction-scoped upsert থাকে। নতুন Supplier product নিষ্ক্রিয় অবস্থায় তৈরি হয়; existing product-এর active state, product ID ও historical order snapshot অপরিবর্তিত থাকে। Existing SKU match হলে একই Supplier-owned product update হয়; Own product বা অন্য Supplier-এর product target করা যায় না। Android Supplier Catalogue screen-এ CSV picker, template share, stage preview, import queue, row validation detail, SKU mapping outcome, approve/reject review action যুক্ত হয়েছে।
- **Changed/created files:**
  - supabase/migrations/20261231158000_supplier_catalog_import_staging.sql
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierCatalogImport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierCatalogRepository.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierCatalogActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 038a8a8dd65cf844733eb0fd7a869b83f855dc1e; 405e8aa3f93972fd5cfda89208d0591fea88feaa; 31ef34439f977fce10cd5bcfad028cc23428f3a9; 86fa33720e6d74f47deeb30e208bf7d45618c2d2; cdaa40f0d4a79b68e3eb13d86bdb78986ade3381; 34be2592d24e61eeecf7d98945b8bb87cae499a5; bd81cbebb4f0e927856a51682ffafc0a84eb4236.
- **Do-not-repeat additions:** Do not recreate Supplier catalogue import batch/row/event tables, staging/read/review RPCs, CSV parser/template, exact Supplier SKU mapping, duplicate validation, maker-checker approval, inactive-new-product publication policy, or Android import/review queue.
- **Remaining:** Manual mapping override and row-level correction/retry UX; bulk category mapping; richer source adapters and feed health; supplier price history/version approvals; Supplier-owned order intake and full lifecycle; Supplier-specific support/customer communication; collection and settlement statement/dispute completion; supplier dashboard KPIs and scorecard.
- **Next single task:** Implement Supplier-owned order intake and lifecycle as an independent Supplier order aggregate, linking to source customer order/item snapshots only through explicit supplier attribution. Add acceptance/rejection, preparation, shipment/tracking, delivery proof, cancellation/return and immutable transition history; never mutate Own order ownership or reuse Own financial ledgers.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

## 99. Supplier fulfilment lifecycle state machine and immutable event history
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P0/P1 — Supplier Business / supplier-attributed order fulfilment.
- **কাজ:** Supplier-attributed customer order item-এর জন্য per-supplier lifecycle transition RPC ও append-only event history যুক্ত হয়েছে। State transition: not_ordered → ordered → processing → shipped → delivered; cancellation/return কেবল নির্দিষ্ট allowed predecessor state থেকে। Shipped-এর জন্য courier ও tracking ID, cancelled/returned-এর জন্য reason, delivered-এর জন্য verified delivery_proof এবং returned-এর জন্য verified return_proof বাধ্যতামূলক। Order item-এর order-time supplier attribution ছাড়া অন্য Supplier-এর transition সম্ভব নয়। Transition transaction-এ parent customer order lock ও supplier fulfillment row lock হয়; deterministic request ID idempotent retry দেয়। প্রতিটি event-এ previous/new state, supplier order ID, courier/tracking, reason, actor ও timestamp সংরক্ষিত। Event update/delete trigger দিয়ে immutable। Supplier lifecycle transition parent customer order status, Own order ownership বা কোনো financial ledger mutate করে না। Android Supplier Orders screen-এ guarded transition form, state-aware next-state list, lifecycle history এবং proof prerequisite hint যুক্ত হয়েছে। Legacy unguarded supplier fulfillment status-writing RPC authenticated role-এর জন্য revoke করা হয়েছে; metadata-only tracking update path অপরিবর্তিত।
- **Changed/created files:**
  - supabase/migrations/20261231159000_supplier_fulfillment_lifecycle_events.sql
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierOrder.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierOrderRepository.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierOrdersActivity.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** f4ee2e7f40975bac12cc5a9568fde81f7337196d; 9b09078d9b0412e0690cc57e9dfee40988190ae9; c708f2efce8a9b87a729832b0c16d63f35b20cfb; cf74c5962d70b0a82472dfddfc00e4f41cfc4b5c; c49b114b28e67edc774c41551cbd617db84e4857; 1ff44c883ea0467d757f5aa03036e538c84d7563; d7bd3d91f330aaa568dfbecfc3964030f6ff7f42; d2991bfb8a2938029b6f38a1823a372ece7066dd.
- **Do-not-repeat additions:** Do not recreate Supplier fulfillment lifecycle event table, transition state machine, delivery/return proof gates, idempotent transition RPC, immutable event history RPC, or Android transition/history controls.
- **Remaining:** Supplier-originated order intake independent of the customer storefront order projection; supplier support/customer communication tickets; failed-delivery/re-attempt/RTO and supplier claim workflow; customer collection capture and settlement/dispute/reversal; Supplier dashboard KPI lineage and supplier scorecard.
- **Next single task:** Implement Supplier-owned support case workflow with scoped case intake, customer/order linkage only when supplier attribution authorizes it, private messages/attachments, assignment/priority/status/SLA timestamps, immutable case timeline, and Supplier-only access boundaries.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

## 100. Supplier support case inbox, internal timeline and private attachments
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Timestamp:** 2026-12-31 (Asia/Dhaka)
- **Phase/Epic:** P1 — Supplier Business / support operations and exception management.
- **কাজ:** Supplier-scoped support ticket/case tables, immutable timeline events, immutable internal messages এবং private attachment metadata যোগ হয়েছে। Case intake-এ Supplier, category, priority, subject, description, optional SLA target এবং optional customer order link থাকে। Order link দিলে backend order-time supplier attribution যাচাই করে; অন্য Supplier-এর order attach করা যায় না। Ticket queue pagination/search/status filter, status/assignment/SLA update, allowed lifecycle transitions, escalation priority, internal notes এবং SLA overdue projection যুক্ত হয়েছে। Closed/rejected ticket-এ note বা attachment upload বন্ধ; ticket ও attachment read access Supplier scope এবং MANAGE_ORDERS permission-এ সীমাবদ্ধ। Attachment private Storage bucket-এ থাকে; authenticated Storage policy ticket/Supplier path check করে, registration RPC object metadata size/MIME যাচাই করে এবং short-lived signed URL দিয়ে preview হয়। Customer-visible message send এই feature-এ ইচ্ছাকৃতভাবে নেই; UI স্পষ্টভাবে internal-only support note হিসেবে দেখায়, তাই approved communication provider/template ছাড়া customer-কে message পাঠানো হয় না। Supplier workspace module, shared Supplier navigation, route registry, manifest ও repository composition root-এ feature যুক্ত হয়েছে।
- **Changed/created files:**
  - supabase/migrations/20261231160000_supplier_support_cases_and_attachments.sql
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierSupport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierSupportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierSupportActivity.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/SupplierBusinessNavigation.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/AndroidManifest.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commits:** 73b89bd507b2529c041b2451217f6fb8815aac29; 9dde4cb8594bb115a9e2a7b36d198574a1c87f8b; c6144ec4c995c4b38811117a8320ddfcbc2a528a; a45cdde98d28111e33a400f23e72055b0bdd22da; ee1401570cbffa324cdc47e913527ca16ea3e78c; bc235f25485e6122bea7d0ddf27b95060a34e443; 2fdca4b40592574a5f3b8f20dbd6086e26b989ae; f9839ae243c1990b5c47382e78073c8552d04b9e; 193cd9acd04365bcfc594dbfc05a0d738b1510e8; f1756fbed1fe6e9684cfc31dcf54ccc9e11e4a7c; 6d966179486861800c7e864d2ffe1d71a5e4b727.
- **Do-not-repeat additions:** Do not recreate Supplier support ticket/event/message/attachment tables, private bucket/policies, supplier-attribution order-link guard, queue/detail/update/note/escalation/attachment RPCs, Supplier support repository, Activity, route registry entry or workspace navigation.
- **Remaining:** Customer-visible communication requires approved Supplier-specific response templates and an approved outbound messaging adapter; attachment checksum verification/virus scanning and retention lifecycle are not implemented. Supplier-originated order intake remains separate from the current supplier-attributed customer order projection. Supplier collection capture, settlement batch/dispute/reversal and supplier KPI/scorecard remain open.
- **Next single task:** Implement Supplier-originated order intake as a separate Supplier-owned order aggregate, with explicit customer/contact snapshots, Supplier catalogue SKU line snapshots, idempotent create, guarded acceptance/rejection, preparation, shipment, delivery/return/cancellation lifecycle and immutable transition history. Do not insert into or mutate Own customer order records or reuse Own financial ledgers.
- **Validation:** No build, compile, test, lint, audit, check, verification, workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 101. স্থায়ী Agent Governance — Feature Independence, Blueprint Retrofit First এবং Full-Code Completion

- **Updated:** 2026-12-31 (Asia/Dhaka)
- **Status:** GOVERNANCE_RULES_ESTABLISHED
- **Authority:** ব্যবহারকারীর সর্বশেষ নির্দেশ; PROJECT_GUIDE.md Section 15; Master Blueprint Section 0 এবং সংশ্লিষ্ট business/feature/UI/UX specification।
- **কেন এই update:** শুধু Own/Supplier/Reseller-কে পরস্পর থেকে আলাদা রাখাই যথেষ্ট নয়। প্রতিটি Business App-এর ভিতরের প্রতিটি feature/sub-feature/function-ও নিজস্ব responsibility, state, permission, data ownership এবং public contract boundary-তে স্বাধীনভাবে maintainable হতে হবে। Own Business-এর ক্ষেত্রে এই নিয়ম বিশেষভাবে স্পষ্টভাবে বাধ্যতামূলক করা হয়েছে; একই standard Supplier ও Reseller-এর ক্ষেত্রেও প্রযোজ্য।

### 101.1 Non-negotiable independence rules

1. Own Business, Supplier এবং Reseller সম্পূর্ণ আলাদা Business Application; কোনো shared mutable business record, operational repository বা financial ledger নয়।
2. Own Business-এর প্রতিটি feature—Product, Category, Procurement, Inventory, Order, Customer, Payment, Delivery, Accounting, Expense, Reports, Settings এবং Blueprint-এ নির্ধারিত অন্য capability—নিজস্ব bounded context ও owner থাকবে।
3. কোনো feature অন্য feature-এর private repository/ViewModel/state/table mutation বা business rule সরাসরি access করবে না। Same-app feature communication explicit typed contract, owner use case, scoped orchestrator বা versioned event দিয়ে হবে।
4. Shared code কেবল domain-neutral technical primitive/design system/infrastructure; shared mutable business state বা policy নয়।
5. Cross-business communication কেবল Blueprint-approved authorized integration contract দিয়ে; destination Business-এ নিজস্ব record/snapshot/reference ও correlation/audit trail থাকবে।
6. Feature independence মানে প্রতিটি ছোট helper function-এর জন্য আলাদা module নয়; bounded context ও data ownership অনুযায়ী modularization।
7. Financial, stock, order, payout, refund, tax, delivery charge বা margin policy Blueprint-এ না থাকলে Agent উদ্ভাবন করবে না। Policy-dependent operation সীমিতভাবে block/configure/approval-gate করবে; স্বাধীন implementation চলবে।

### 101.2 Agent execution order — until all Blueprint code is written

**Phase A — Documentation/governance alignment**
- PROJECT_GUIDE, Master Blueprint ও এই Progress/Handoff-এর current references/authority এক করা।
- Stale next-task reference এবং duplicate/conflicting progress numbering থাকলে historical marker দিয়ে পরিষ্কার করা; একটিমাত্র current next task রাখা।

**Phase B — Existing code retrofit (new unrelated feature নয়)**
- আগে থেকে থাকা Own/Supplier/Reseller feature-গুলো Blueprint অনুযায়ী feature-by-feature align করতে হবে।
- Compliant code preserve; partial code targeted extend; conflicting code targeted correct; missing code remaining backlog-এ।
- প্রতিটি retrofit task-এ Blueprint reference, Business owner, feature owner, data boundary, permissions, backend contract, screen/action inventory ও missing states record করতে হবে।
- broad rewrite, unrelated refactor, already-compliant feature পুনর্লিখন নিষিদ্ধ।

**Phase C — Remaining Blueprint implementation**
- Existing-code retrofit queue শেষ হলে Blueprint-এর সব অনুপস্থিত feature/sub-feature dependency-aware P0→P3 priority-তে implement করতে হবে।
- Backend/domain/data/authorization + full UI/action/state + navigation + audit/recovery যতটা সম্ভব coherent end-to-end batch-এ করতে হবে।
- Dashboard shortcut বা placeholder-কে পূর্ণ feature বলা যাবে না।

**Phase D — Handoff/completion record**
- প্রতিটি meaningful batch শেষে এই ফাইল update করতে হবে।
- CODE ONLY restriction বহাল: build, test, compile, lint, audit, check, verification, workflow বা runtime execution নয়। তাই code-only কাজকে CODE_WRITTEN_NOT_TESTED status-এ রাখতে হবে।

### 101.3 Current execution handoff — sequential business completion

- **Phase order (absolute):** Own Business → Supplier Business → Reseller Business → final approved cross-business integration.
- **Current active Business:** OWN BUSINESS ONLY.
- **Current phase:** Own Business existing-code Blueprint retrofit, followed by completion of every Own Business Blueprint feature/sub-feature.
- **Next single task:** Own Business-এর Blueprint-defined feature inventory থেকে প্রথম dependency-ready existing feature বেছে তার task-specific source/schema/RLS/RPC/UI contract পড়ো; Blueprint mismatch থাকলে targeted code retrofit implement করো। কোনো mismatch না থাকলে একই Own feature-এর পরবর্তী incomplete sub-feature-এ যাও। Supplier/Reseller feature-এ কাজ শুরু করবে না।
- **Own completion gate:** Own-এর প্রতিটি Blueprint feature/sub-feature/function code-এ বাস্তবভাবে implement; feature-level independence; Own-owned records/repositories/ledger; server-side permission/RLS/RPC; complete navigation/screen/action; applicable loading, empty, partial, validation, denied, offline, error, retry, success ও recovery states; এবং প্রতিটি requirement-এর file/contract traceability নথিভুক্ত থাকতে হবে। Code-only restriction-এর কারণে runtime/test validation হয়েছে এমন দাবি করা যাবে না।
- **Supplier unlock condition:** Own completion gate-এর প্রতিটি item code-এ পূরণ ও Progress/Handoff-এ evidence/paths দিয়ে recorded হওয়ার পরই Supplier retrofit শুরু হবে।
- **Supplier completion gate:** Supplier-এর নিজস্ব সব Blueprint feature/sub-feature/function এবং স্বাধীন data/permission/ledger/workflow/UI বাস্তবায়ন ও traceability record সম্পন্ন হলে Reseller phase unlock হবে।
- **Reseller completion gate:** Reseller-এর নিজস্ব সব Blueprint feature/sub-feature/function এবং স্বাধীন data/permission/ledger/workflow/UI বাস্তবায়ন ও traceability record সম্পন্ন হলে final integration phase unlock হবে।
- **Do-not-repeat:** Existing compliant code অকারণে rewrite নয়; completed business-এর কাজ পুনরায় নয়; current business gate পূরণের আগে পরবর্তী business-এর feature coding নয়; parallel Own/Supplier/Reseller implementation নয়.
- **Execution restriction:** সরাসরি main branch; no new branch/PR; no build/test/compile/lint/audit/check/verification/runtime execution.
- **Completion wording:** Gate পূরণ হয়েছে বলা যাবে কেবল code ও traceability evidence থাকলে। Test/verification না করা অবস্থায় CODE_WRITTEN_NOT_TESTED; কোনো অনুপস্থিত requirement থাকলে PARTIALLY_IMPLEMENTED বা NOT_IMPLEMENTED।

### 101.4 এই governance setup-এর GitHub পরিবর্তন

- `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`-এ Section 0-এর অধীনে Feature/Function-level Independence-এর authoritative product/architecture rule যুক্ত হয়েছে।
  - Commit: `16d92e2f2810948d5b48fb8ee22103673a0c7e5e`
- `PROJECT_GUIDE.md`-এ Section 15 যোগ হয়েছে: feature-level isolation, Own Business-এর অতিরিক্ত independence guarantee, shared code বনাম shared state, retrofit-first phase sequence, feature batch contract এবং policy safety।
  - Latest commit: `e0984b4d7a8df2a42b667cf1561eba040d44f98d`
- এই Progress/Handoff file-এ Section 101 যোগ হয়েছে এবং baseline/current phase retrofit-first governance-এর সঙ্গে সামঞ্জস্য করা হয়েছে।
  - Latest commit before this note: `940a1e438caf5250895753f683fa9aa1a5a323e4`
- **Implementation scope:** এই batch-এ কেবল authoritative documentation ও agent handoff configuration পরিবর্তন হয়েছে; Android/Supabase application feature code পরিবর্তন হয়নি।
- **Validation:** কোনো build, compile, test, lint, audit, check, verification, CI/workflow বা runtime execution করা হয়নি।


## 102. Sequential Business Completion Policy — Own → Supplier → Reseller

- **Updated:** 2026-12-31 (Asia/Dhaka)
- **Status:** EXECUTION_ORDER_UPDATED
- **Authority:** ব্যবহারকারীর সর্বশেষ স্পষ্ট নির্দেশ; PROJECT_GUIDE.md Section 15.4 ও স্থায়ী resume rule।
- **Core rule:** তিনটি Business App একসাথে বা parallel implement করা হবে না। একটি Business সম্পূর্ণ code-wise Blueprint-aligned না হওয়া পর্যন্ত পরবর্তী Business-এর feature implementation শুরু হবে না।

### 102.1 বাধ্যতামূলক ক্রম

1. **Own Business first:** Existing Own code-এর Blueprint retrofit → Own-এর সব remaining feature/sub-feature/function end-to-end code implementation → Own completion gate record.
2. **Supplier second:** Own gate পূরণের পর Existing Supplier code retrofit → Supplier-এর সব remaining feature/sub-feature/function end-to-end code implementation → Supplier completion gate record.
3. **Reseller third:** Supplier gate পূরণের পর Existing Reseller code retrofit → Reseller-এর সব remaining feature/sub-feature/function end-to-end code implementation → Reseller completion gate record.
4. **Final integration last:** তিনটি Business আলাদাভাবে complete হওয়ার পরে কেবল অনুমোদিত cross-business integration, Parent Admin consolidated capability ও shared technical integration code সম্পন্ন হবে।

### 102.2 Gate bypass নিষিদ্ধ

- Own incomplete থাকলে Supplier/Reseller feature coding নয়।
- Supplier incomplete থাকলে Reseller feature coding নয়।
- কোনো business-এর কাজকে “প্রায় শেষ”, “UI পরে হবে” বা “backend done” বলে next phase unlock করা যাবে না।
- Feature count, dashboard cards বা documentation tick দিয়ে completion নির্ধারিত হবে না; Blueprint-এর প্রতিটি applicable requirement-এর বাস্তব code implementation ও traceability লাগবে।
- Shared technical prerequisite কেবল current business-এর direct dependency হলে implement করা যাবে; future business-এর feature scaffolding বা parallel domain work নয়।
- Critical defect বা security issue যদি অন্য business-কে সরাসরি প্রভাবিত করে, current phase-এর অখণ্ডতা বজায় রেখে narrowly scoped correction করা যাবে; সেটি পরবর্তী business phase শুরু করার অনুমতি নয়।

### 102.3 প্রত্যেক business-এর completion evidence

প্রতিটি business gate-এর আগে Progress/Handoff-এ নিচের evidence record করতে হবে:
- Blueprint section/requirement → implementation file/contract mapping;
- feature/sub-feature/function inventory ও status;
- independent domain/repository/data/table/RLS/RPC/ledger ownership;
- permissions, audit, idempotency, lifecycle ও recovery;
- navigation, screen, form, control এবং user-visible state coverage;
- remaining gap/blocker শূন্য কি না, এবং unresolved business-policy item আলাদাভাবে blocked কি না।

Build/test/compile/lint/audit/check/verification/runtime execution নিষিদ্ধ থাকলে gate কেবল code implementation completeness বোঝাবে, verified/production-ready বোঝাবে না। Status যথাযথভাবে CODE_WRITTEN_NOT_TESTED থাকবে।

### 102.4 Immediate next action

পরবর্তী Agent সরাসরি Own Business-এর প্রথম dependency-ready retrofit task দিয়ে শুরু করবে। Supplier বা Reseller-এর কোনো feature task গ্রহণ করবে না, যতক্ষণ না আগের Business-এর gate পূরণ হয়েছে এবং এই ফাইলে স্পষ্টভাবে next phase unlock record করা হয়েছে।


### 102.5 GitHub policy update record

- `PROJECT_GUIDE.md` Section 15.4 এবং স্থায়ী resume rule sequential Own → Supplier → Reseller completion gate অনুযায়ী update হয়েছে।
- **PROJECT_GUIDE commit:** `de2a5e4c159746e6138c8cdcbe36e4701fe08250`
- **Progress/Handoff current update:** এই Section 102 এবং Section 101.3 handoff update-সহ বর্তমান commit।
- **Application code:** এই governance batch-এ কোনো Kotlin/Supabase application code পরিবর্তন করা হয়নি।
- **Validation:** কোনো build, compile, test, lint, audit, check, verification, CI/workflow বা runtime execution করা হয়নি।

## 103. Own Business Product Variant & SKU Registry — Backend/domain batch

- **Updated at:** 2026-12-31 16:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / product catalogue variant identity.
- **Blueprint alignment:** Product & Catalogue capability inventory (product SKU, barcode, variant size/colour/model, unit, weight/dimensions, product revision/history); implementation priority Own catalogue foundation. The variant aggregate is Own-owned and does not merge Supplier/Reseller catalogue state.
- **Implemented in this batch:**
  - Added `public.own_product_variants` as a dedicated Own Business variant registry with SKU, optional barcode, JSON option values, unit, optional price override, weight and dimensions, active state and optimistic version.
  - Added case-insensitive unique SKU and unique nonblank barcode indexes, product ownership foreign key, and Own product association.
  - Added append-only `public.own_product_variant_history` with before/after snapshots, actor and timestamp; database trigger records create/update/activate/deactivate events.
  - Added permission-checked private RPCs and authenticated public wrappers for listing and version-checked saving of Own variants. Product ownership is checked against `supplier_id='own'`; no Supplier/Reseller product can be attached.
  - Kept variant stock out of the new model and schema. Stock remains owned by Own Inventory; no purchase cost or ledger fields were added.
  - Added Kotlin `OwnProductVariant` domain model and normalization policy, repository interface methods, JSON mapping, authenticated Supabase RPC adapter methods, and `OwnProductVariantController` state owner with loading, permission, save and optimistic conflict states.
  - Kept RLS read policies scoped to the dedicated Own-only table and product-management permission; direct table writes are revoked. Existing canonical product and inventory contracts were not replaced.
- **Changed/created files:**
  - `supabase/migrations/20261231170000_own_product_variant_registry.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductVariant.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductJsonMapper.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductVariantController.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `cc146f1b8343d658565c1627f80e5a4edd27e459`; `8026cda96a6d337030e096400103f51baea27971`; `a1c55718347bb3682e096e7b7d917c982ac685b3`; `ace8bf945fe86b92a45cd45ec923e3f317c9b072`; `fb54c46a715a2c4911bcc86fb31f2bd49d22e8b7`; `8b4f9b18db55f40f36012d89cce78fce062137b5`; RLS policy correction: `8aedaf0ef727d2eeba9bc7a70240ba24eadd63d7`.
- **UI/UX status:** PARTIAL_UI_UX. Backend/domain/repository/controller contracts are written; variant list/editor screens, navigation entry, validation presentation, loading/empty/error/conflict UI and accessible actions are not yet connected.
- **Remaining work:** Integrate variant registry into Own Product detail/editor as a full-page feature-owned surface; implement option editor and SKU/barcode capture, per-field validation, duplicate/conflict handling, variant history timeline and complete UI states. Add explicit product media gallery/source-rights and richer attribute support in subsequent Own PIM batches. Ensure inventory quantity changes remain in the Inventory feature and consume variant identity only through a typed contract.
- **Blockers / approvals:** None for variant metadata. No pricing, stock, purchase cost, supplier settlement or reseller policy was invented. No production database operation was performed.
- **Next single task:** Implement the Own Product Variant Management full-page UI and route integration using `OwnProductVariantController`, including create/edit, active toggle through versioned save, SKU/barcode and option fields, dimensions, optimistic conflict recovery, history display where source-backed, and complete loading/empty/permission/error/success states. Continue Own Business only; do not start Supplier or Reseller.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

## 104. Own Business Variant Management UI and route integration

- **Updated at:** 2026-12-31 16:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / SKU and product variant management.
- **Blueprint alignment:** Product & Catalogue variant, SKU/barcode, unit, weight/dimensions and history requirements; full-page navigation and feature-level independence.
- **Implemented in this batch:**
  - Added `OwnProductVariantView` as a dedicated full-page Own screen with variant list, create/edit form, SKU/barcode, up to three key/value option pairs, unit, optional price override, weight and dimensions.
  - Added per-field input parsing and paired option-name/value validation, duplicate option-key rejection, 48dp action sizing and explicit empty/loading/permission/error/success/conflict messaging.
  - Kept variant activation as a versioned metadata save; no stock quantity controls were introduced into Product Catalogue.
  - Added a SKU/variant management action to each Own product card.
  - Integrated variant screen/controller into `OwnBusinessWorkspaceActivity`; returning from the screen restores Own product catalogue.
  - Registered `own.products.variants` in the route registry and added its full-page screen contract.
  - Improved optimistic conflict recognition for the PostgREST error response used by the SQL serialization guard.
- **Changed/created files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductVariantView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductCatalogView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductVariantController.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `8826368b5b3cab53c8c367bdfb906d840ca4c5f5`; `3f726e98603bdd34d8de0792947d3492dc654c71`; `5ac60952b6284c05cc81862bc78269a243a0a322`; `ce8de4e9fb34c3240180195ec5c232df1d1ee08f`; `509d971173c3a71dd45d63237d8559e657ccc05f`; `342f7bc7a13f179dbc6cfca5a33670932d266109`; `c7dee1666b36aea117dcb4ee815ee276371e6a1e`; `0a199950b72f0ea1352af7b706a5ebb2f486f8be`.
- **UI/UX status:** PARTIAL_UI_UX. The primary variant list/editor route is connected. Variant history timeline, barcode scanner integration, product-detail deep-link restore, responsive expanded layout refinement, and richer server-backed field error mapping remain open.
- **Remaining work:** Add authenticated variant-history read RPC and timeline UI; implement barcode scanner capture without weakening manual entry; add full gallery/media source-rights and richer attribute support to Own PIM; define a typed Own Inventory-to-variant reference contract before stock-by-variant behavior. Do not add stock or purchase cost to variant metadata.
- **Blockers / approvals:** None for metadata CRUD. Scanner capability may use Android camera integration only when existing app permission and dependency contracts are understood. No live database operation was performed.
- **Next single task:** Add Own variant-history read RPC/repository contract and render an immutable before/after event timeline in the variant screen, with product/variant scope enforced server-side. Continue Own Business only.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

## 105. Own Product Variant immutable history read and timeline

- **Updated at:** 2026-12-31 16:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / SKU and variant lifecycle history.
- **Blueprint alignment:** Product revision/history, auditability, Own feature independence, scoped authorization and complete history UI states.
- **Implemented in this batch:**
  - Added a product-scoped and optionally variant-scoped server-side history read RPC. The RPC checks Own product ownership and product-management permission, returns at most 200 newest immutable history entries, and does not expose Supplier/Reseller history.
  - Added typed Kotlin history contract and mapper for before/after snapshots, event type, version, actor reference and timestamp.
  - Added authenticated repository history retrieval.
  - Extended Own variant controller with separately loaded history state and stale-response request sequencing so a previous product's response cannot overwrite the current product timeline.
  - Added a history timeline to the Own variant screen with create/update/activate/deactivate event labels, version, timestamp, SKU transition and saved option snapshot; includes loading, empty and error states.
- **Changed/created files:**
  - `supabase/migrations/20261231170000_own_product_variant_registry.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductVariant.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductJsonMapper.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductVariantController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductVariantView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `a2bb6157cb5c2e542b3940d11b0a27a8eb265142`; `43abc3b591847e1a3f989ac97aa33593715ec6e5`; `46e33e26a6f89adb778df3eeb0bffcc333cae80f`; `be4e4b45531b11d788019449fe5c12bee0645b67`; `864410136112918c347bbf06da5cc0057c90e78f`; `8cd86d6a779bb02661360d6889d7d25b3a96fdb3`; `e609bc84954dda6855b7c43c6134f2e2db8ec901`; `20d4b2b8ea4c1dd09afaf9b3ae2b64a6c5908b1f`.
- **UI/UX status:** PARTIAL_UI_UX. Variant CRUD and timeline are connected. Camera barcode scanning, richer product attributes/media gallery, expanded-layout refinement and source-rights evidence UI remain incomplete.
- **Remaining work:** Barcode scanning and duplicate resolution UX; richer attribute definitions and media source/rights; Own inventory typed variant reference and stock movement integration; variant history pagination beyond the 200-entry server window if needed by actual usage. No inventory quantity is to be added to product variant metadata.
- **Blockers / approvals:** None for the current SKU/variant metadata and history contract. No live database operation was performed.
- **Next single task:** Implement Own Product Information Management attribute definitions and product media gallery/source-rights metadata as Own-owned, permission-checked backend contracts and corresponding UI, without modifying Supplier/Reseller catalogue state or adding stock/cost writes to PIM.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

### 105.1 Variant editor validation recovery correction

- **Status:** CODE_WRITTEN_NOT_TESTED
- **Change:** Moved option-pair, duplicate-key and decimal parsing validation into the editor's handled validation boundary so malformed user input is rendered as an inline error instead of escaping the UI callback. Save remains available after a recoverable failure.
- **File:** `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductVariantView.kt`
- **Commit:** `8a05717b447680e1bdb193ed87098958008006ee`
- **Validation:** No build, test, lint, compile, audit, check or verification was run.


## 106. Own Business PIM attribute dictionary, product specifications ও media rights metadata

- **Updated at:** 2026-12-31 16:52 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / attribute governance and product media metadata.
- **Blueprint alignment:** Sections 3.1–3.6, 3.14–3.15, 4.1–4.3 এবং feature-level independence requirements।
- **Implemented in this batch:**
  - Own-only attribute definition registry যোগ হয়েছে: stable key, display name, category scope, text/number/boolean/choice/multi-choice type, allowed values, required flag, active flag, sort order ও optimistic version।
  - Own product attribute values আলাদা product/attribute aggregate-এ সংরক্ষিত হয়; type-specific server validation, category applicability ও required-attribute enforcement আছে।
  - Attribute value পরিবর্তনে immutable before/after history record তৈরি হয়।
  - Own product media metadata registry যোগ হয়েছে: image/video/document reference, HTTPS source URL, alt text, source/creator, usage-rights classification, rights reference, expiry, sort order, active state ও optimistic version।
  - Attribute definition এবং media metadata update-এর immutable before/after history table/trigger যোগ হয়েছে।
  - Product/attribute/media read ও write-এর জন্য Own product ownership এবং MANAGE_PRODUCTS permission-checked RPC boundary যোগ হয়েছে; direct table write grant দেওয়া হয়নি।
  - Kotlin Own PIM domain contract, normalization policy, Supabase adapter, controller এবং full-page PIM screen যোগ হয়েছে।
  - Product card থেকে PIM entry, Own workspace integration, route registry ও screen contract যুক্ত হয়েছে।
  - PIM UI-তে attribute create/edit, product-specific attribute values save, media metadata create/edit/archive/restore এবং loading/empty/permission/error/success states যুক্ত হয়েছে।
  - PIM value serialization attribute definition-এর type অনুযায়ী number, boolean, multi-choice বা text JSON তৈরি করে; পুরোনো product response নতুন product load-এর সময় দেখানো হয় না।
  - Variant registry, inventory quantity, purchase cost, Supplier catalogue, Reseller catalogue ও কোনো financial ledger এই batch-এ পরিবর্তন করা হয়নি।
- **Changed/created files:**
  - `supabase/migrations/20261231180000_own_product_pim_attributes_and_media.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductCatalogView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `2e8872ab02609ddcf0c110457fe192efc11ebcea`, `448799676592e4c0d73aebe28393c160807ac2aa`, `2c2a68a129526eb1ba8b6c35babe702fc5f20333`, `837242975cf16c2068cc9c6584aa960cebe3b65f`, `7227ea744a94a0784725640ee7e2fec8331f0ffd`, `7ea87c8570bc408d81d2b59471064efcf5d17e1f`, `e1b9cd23f9ed066de02425409e852fd75f0a9f9d`, `329de4000e15043fb0e96382bc7f4403e18145c9`, `bfedf8e1466a33ed089f053923905e1e91d1dd0a`, `043b3b69e46e506de103c098762083dcda3a93b7`, `e6a867b71f1343f35884f93f4eda2b310b1ab7b6`, `a6b41888b161caa1b44b9c5e2585723e9ccde85b`, `c5f01d6d54ab1a709fb8cb8ce1abf8b605b656e9`, `2a3128a9f43a66a228b366b074fadb825359cfed`, `04a773e398350c5f281f3fd5567c6dc8fca78fb9`, `2762cabdc078e90b67f8320c4e3a77de671714e8`, `7b15e5ad290b4011b3457f85923c21698a7d1e95`.
- **UI/UX status:** PARTIAL_UI_UX. Core PIM screen/actions and principal states are connected. Category selector/search, definition deactivate/archive, dedicated immutable history timelines, multi-choice chip/picker UX, responsive expanded layout refinement, distinct conflict recovery and actual binary upload/capture are not implemented in this batch.
- **Remaining work:** Complete PIM category assignment UX and definition lifecycle; add attribute/media history read RPCs and immutable timelines; implement secure binary media ingestion (private/public storage decision, MIME/size limits, rights and retention controls) rather than treating external URL metadata as an upload; add category completeness scoring/templates and import/export templates. Product taxonomy tags/collections, duplicate SKU/barcode resolution, bulk operations, product approval/scheduling, bundles and compatibility remain in the Own PIM backlog.
- **Blockers / approvals:** No business-policy blocker for the metadata registry. This batch deliberately stores declared media source/rights metadata only; it does not upload binary video/document assets or claim ownership/license validity. External media rights evidence remains an operator-provided reference, not legal verification. No production database operation was performed.
- **Next single task:** Implement Own PIM secure media ingestion and source-rights lifecycle end-to-end: private upload staging with MIME/size limits, checksum and scan-status metadata, server-issued signed access, explicit rights evidence/expiry, archive/retention workflow and corresponding UI states. Keep all tables, policies, storage paths and UI strictly Own-owned.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 107. Own PIM private binary media upload, scan quarantine ও archive lifecycle

- **Updated at:** 2026-12-31 17:05 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / private media ingestion and rights lifecycle.
- **Blueprint alignment:** Sections 3.4 (media library, alt text, source, usage rights, sort order, compression), 3.15 (revision/audit) এবং feature-level independence/security requirements।
- **Implemented in this batch:**
  - Dedicated private Supabase Storage bucket `own-product-media` যোগ হয়েছে; JPEG/PNG/WebP/MP4/PDF allowlist এবং 25 MB limit নির্ধারিত।
  - Authenticated `own-product-media-upload` Edge Function যোগ হয়েছে। এটি user JWT যাচাই, Own product PIM permission/ownership RPC, file-name/MIME/size validation, binary signature validation এবং SHA-256 digest করে।
  - Binary object path Own product ও unique asset ID-তে scope করা; service-role storage upload শেষে caller JWT-তে registration RPC চালানো হয়। Registration ব্যর্থ হলে uploaded object rollback করা হয়।
  - `own_product_media_assets`-এ file name, MIME, byte size, SHA-256, storage path, uploader, timestamp ও scan status সংরক্ষিত হয়; idempotent asset registration এবং product/media ownership guard যুক্ত।
  - সব নতুন asset `pending_scan` অবস্থায় থাকে। Scanner clean status না দেওয়া পর্যন্ত Storage read policy object access বন্ধ রাখে এবং Edge Function signed URL ইস্যু করে না।
  - Media record archive/restore হলে সংশ্লিষ্ট private binary asset metadata-ও archive/restore হয়; storage read policy active media এবং clean scan status দুটোই দাবি করে।
  - Android-এ bounded content reader, MIME allowlist, private upload adapter, scan-state domain model, controller action, product media card upload action এবং document picker integration যুক্ত হয়েছে।
  - Asset status UI-তে file name, MIME, size ও scan status দেখানো হয়। কোনো media binary-কে public URL-এ রূপান্তর করা হয়নি।
- **Changed/created files:**
  - `supabase/migrations/20261231190000_own_product_private_media_assets.sql`
  - `supabase/migrations/20261231200000_own_product_media_archive_lifecycle.sql`
  - `supabase/functions/own-product-media-upload/index.ts`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductMediaAsset.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductMediaContentReader.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `5d72deaa9c0786c95b935d3d6ec66e7e0836467d`, `e29c673b0d4cdba1c779be6ba597e0f56acfe4a0`, `307ea924e298b03f0777867d0ba7a2ffd2681f04`, `7464eebc941d57f24f9e54ebdab9ac04075a10bf`, `8a82b22c04a81064d1136e61e53c63676934f151`, `b03a8a4a8ddcd84f3405b1904defe85dc11ad540`, `464b85dd113c952539fc43072e84c2c6a2e8c7b1`, `fde9dd4e52376a004ce2ca75855cda8b3d558148`, `858becd3d80eb8bd9667484dcf9e8c559e6f29b6`, `cd3d0d7a8fd629abb2de6e872c92913c6872e68a`, `78b937f7a05fe15aaaa5e199534c45dc103300d0`, `a7180fd360ba1a913d0eb74fbd182e594775bb81`, `6a1e0c10ca96492949fe5333e2aaa1f1e7d40e6f`, `dd372f9602b6be3206b98baebce6e5923a4da787`, `6862ddf41ebdf18d8dae418ea2e2ea486c1f9cca`, `ea200a9f3fc899b00d33f28482cfd6cc2a10e63b`, `17d1bd6b78b14368e977bea0302de06b2bb2095e`.
- **UI/UX status:** PARTIAL_UI_UX. Upload selection, progress, pending-scan state and archive/restore actions are connected. Scan completion/failed/quarantine review, signed preview after clean, retry/cancel upload and retention administration are not yet implemented.
- **Remaining work:** Connect an approved malware/content scanner that can securely transition `pending_scan` to `clean` or `quarantined`; implement authenticated signed preview/download only for clean active assets; add failed-scan/retry/quarantine review and retention expiry cleanup. No scanner integration or false clean status has been invented.
- **Blockers / approvals:** External malware scanning provider/endpoint is not present in the repository contract. Until a scanner is integrated, uploaded files remain private and inaccessible for preview/download by design. This is a security-safe incomplete state, not a completed media-serving workflow.
- **Next single task:** Implement the Own PIM scan-result ingestion boundary and clean-only signed media access: define a server-authenticated scanner callback/secret contract, immutable scan event history, idempotent scan transitions, quarantined/failed recovery, and user-JWT permission-checked signed URL issuance. Keep all paths and permissions Own-scoped.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 108. Own PIM scan-result callback, immutable scan timeline ও clean-only signed access

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / media security, quarantine and access lifecycle.
- **Blueprint alignment:** Sections 3.4, 3.15 এবং security/audit/feature-independence requirements।
- **Implemented in this batch:**
  - Trusted scanner callback-এর জন্য পৃথক Edge Function যোগ হয়েছে। Callback timestamp-এর পাঁচ মিনিট freshness window, HMAC-SHA256 signature, asset ID, scanner job ID, SHA-256 এবং verdict validate করে।
  - Scan verdict সীমাবদ্ধ: `clean`, `quarantined`, `scan_failed`; callback শুধুমাত্র configured webhook secret জানে এমন trusted scanner থেকে গ্রহণযোগ্য।
  - Service-role-only RPC scanner result apply করে; asset digest match, job-id idempotency, immutable scan event insert এবং safe state transition enforce করে।
  - Clean asset-কে পরবর্তী callback দিয়ে downgrade করা যায় না; quarantined asset স্বয়ংক্রিয়ভাবে clean করা যায় না। Quarantine release-এর জন্য আলাদা authorized workflow প্রয়োজন।
  - Immutable Own media scan event history table ও product-scoped read RPC যোগ হয়েছে।
  - Clean + active + non-archived asset-এর জন্য user-JWT permission-checked asset RPC যোগ হয়েছে; পৃথক Edge Function 60-second short-lived signed URL দেয়। Pending/quarantined/failed/archived media-এর জন্য signed URL ইস্যু হয় না।
  - Android repository/controller signed access ও scan event history load করে; PIM screen scan timeline দেখায় এবং clean asset-এর জন্য native preview/download intent খোলে।
  - Scanner callback এখনও কোনো নির্দিষ্ট external malware-scanning vendor-এর সঙ্গে যুক্ত নয়; external service configured না থাকলে asset pending_scan-এ private থাকে।
- **Changed/created files:**
  - `supabase/migrations/20261231210000_own_product_media_scan_and_signed_access.sql`
  - `supabase/functions/own-product-media-scan-callback/index.ts`
  - `supabase/functions/own-product-media-signed-url/index.ts`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductMediaAsset.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `daf64bcb0fdf6280161be9fb37bbd7b4476d6e26`, `d65cd2c005bc1795722d6ea492402ec24a77908e`, `7cd0e97a3833476806728ee1813418023f7f91b5`, `6a490e213cb74557658ea1d9b16cf8ba8aa6378a`, `e54a70939ce06c03061b7d5045a1a25372328fb1`, `48519726bec041d61c2dae98af69c24866a74506`, `30e3998986e7c6d73806403012457da0e07e5935`, `e8da567fc997b775354e23ce1348771be9061dc2`, `4a541f1e2faafce5d0ab1eed4bfd942101861deb`, `36ff01d9a405e92e442c37b20fef310e0a5a484b`, `f16f470b13d447b100d741856562a4e96ca6021f`, `44b7345249a74e917d16505000c3a2a55993a8e1`, `1b0c7645373e5ddc27659eaf2cff5f52f2417235`, `94bb93e238549305f7049d61e9616adc9597d9c2`, `bfdf9bc986fe5bb32e9bad1dacfd14f0be1204cd`.
- **UI/UX status:** PARTIAL_UI_UX. Scan timeline and clean-only open action are connected. External scanner setup, scan retry/quarantine review, scanner operational monitoring, signed URL renewal after expiry and retention cleanup UI remain incomplete.
- **Remaining work:** Configure and connect a real malware scanner using `OWN_MEDIA_SCANNER_WEBHOOK_SECRET`; add scanner delivery retry/dead-letter monitoring; implement quarantine review/release with a separate authorized approval contract; add retention expiry cleanup and user-visible expired/failed state recovery. Until scanner configuration exists, no media is considered clean.
- **Blockers / approvals:** External scanner service and its secret are deployment dependencies and are not present in this repository context. No scanner result was fabricated and no media was marked clean by application code. No production storage or database operation was performed.
- **Next single task:** Implement Own PIM category governance and completeness: category-aware attribute template editor, required-field completeness calculation with versioned rule snapshot, product-level missing-field drill-down and category template lifecycle. Keep it independent from Supplier/Reseller catalogues.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 109. Own category attribute templates ও versioned PIM completeness

- **Updated at:** 2026-12-31 17:38 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / category governance and completeness.
- **Blueprint alignment:** Sections 3.5, 4.2–4.4 এবং feature-level independence requirements।
- **Implemented in this batch:**
  - Own category-specific attribute template registry যোগ হয়েছে; category ID, template name/description, required attribute IDs, active state ও optimistic version সংরক্ষিত হয়।
  - প্রতি category-তে একটিমাত্র active template constraint আছে; template item কেবল active Own attribute এবং global/category-compatible attribute থেকে নেওয়া যায়।
  - Template create/update-এর immutable before/after history trigger এবং version conflict guard যোগ হয়েছে।
  - Product category ও active template version অনুযায়ী completeness evaluate হয়; template না থাকলে existing category/global required attribute definitions fallback হিসেবে ব্যবহৃত হয়।
  - Missing attribute IDs, required/completed count, percentage, template version এবং rule fingerprint-সহ immutable completeness snapshot তৈরি হয়। একই rule fingerprint অপরিবর্তিত থাকলে অপ্রয়োজনীয় duplicate snapshot তৈরি হয় না।
  - PIM overview RPC, Kotlin template/completeness models, Supabase mapping, controller save flow ও category-template editor UI যুক্ত হয়েছে।
  - Product-এর বর্তমান category ID template form-এ prefill হয়; dictionary-তে stable attribute IDs দেখানো হয়; UI completeness percentage ও missing field names দেখায়।
  - PIM route contract-এ private media upload/scan/signed access এবং category template/completeness capability যুক্ত হয়েছে।
- **Changed/created files:**
  - `supabase/migrations/20261231220000_own_product_attribute_templates_and_completeness.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `37a574fd839a5dc2ffff37ed74dcf2f559c8aa10`, `530138a03b6fde0857a9254d2458d24c8540f6c7`, `71437a7d37d7454cb77c58b77ba4d67adf3f5e41`, `70f5fe6ac0a3e6c5f99a089c77c3a35d7ca41c43`, `d58bafb71286c72a0a0db2767c0d904fdee8c59c`, `18969d9a89ef4fe6ad68907066a7bdafdbd45fa6`, `b9c9b0b9c3e586812895e85913db6d3bc4ee52a6`, `195c69a94dadf98a121ea7d2526b57b05165c122`, `8b81680c2196d5ef32eddac86ecfb45656e221c7`, `e0d0102743b1d6df8f9f07a39b7d2d9078196dc2`, `6835e489d66f720bc19c739a78a774df99e90580`, `1172eaf0a8409f1aa460a9e27e33cd9ab3fa5264`, `eb0c98d5ed4f1fc2b3a90d6ff9b001d3e9a728a9`, `74bc54d2517870bddcc0a864689bd26af21ff776`.
- **UI/UX status:** PARTIAL_UI_UX. Template create/edit, required attribute selection by IDs, completeness summary and missing-field names are present. Category picker, attribute multi-select instead of manual IDs, template archive/deactivation, impact preview and product-level filtered drill-down remain incomplete.
- **Remaining work:** Replace manual category/attribute ID entry with native category and attribute selectors; add template lifecycle/archive and impact preview; expose completeness history and category-level incomplete product queue; add category-specific import/export templates and attribute validation rules beyond basic type/allowed values.
- **Blockers / approvals:** None for the initial template and completeness model. Category selector currently uses the existing product category ID as a prefilled text value; no category hierarchy mutation or category merge policy was introduced. No production database operation was performed.
- **Next single task:** Implement Own PIM category-aware completeness workbench: category selector backed by Own product categories, attribute multi-select with required/optional toggles, template archive/restore with active-product impact preview, and paginated Own-only incomplete-product drill-down. Preserve current template versioning and immutable history.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 110. Own category-aware PIM completeness workbench ও template lifecycle

- **Updated at:** 2026-12-31 18:02 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / category template governance and completeness workbench.
- **Blueprint alignment:** Sections 3.5, 3.14–3.15 এবং Own feature completeness/security requirements।
- **Implemented in this batch:**
  - Existing Own product category source দিয়ে PIM category selector যুক্ত হয়েছে; category বদলালে সংশ্লিষ্ট active attribute definitions এবং active/archived template list reload হয়।
  - Required attribute IDs manual comma-separated entry থেকে checkbox multi-select-এ স্থানান্তরিত হয়েছে; নির্বাচিত attribute IDs ও template name/description edit করা যায়।
  - Template save API এখন active/inactive lifecycle সমর্থন করে; archived template list, edit/load, archive এবং restore action যুক্ত হয়েছে।
  - একটি category-তে অন্য active template থাকলে archived template restore blocked হয়; আগে active template archive করতে হবে।
  - Template impact preview RPC category-র active Own product count, proposed template অনুযায়ী incomplete count এবং complete count দেয়।
  - Own-only incomplete product queue RPC category/search/pagination support করে; UI-তে product title, completeness percentage, completed/required এবং missing attribute IDs দেখায়; 30-row pagination যুক্ত।
  - Category-scoped attribute definition এবং template list RPC যোগ হয়েছে; template data product category ID দিয়ে resolve হয়।
  - PIM route contract-এ category-aware template ও completeness workbench capability অন্তর্ভুক্ত।
- **Changed/created files:**
  - `supabase/migrations/20261231220000_own_product_attribute_templates_and_completeness.sql`
  - `supabase/migrations/20261231230000_own_pim_template_impact_and_incomplete_queue.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `37a574fd839a5dc2ffff37ed74dcf2f559c8aa10`, `530138a03b6fde0857a9254d2458d24c8540f6c7`, `71437a7d37d7454cb77c58b77ba4d67adf3f5e41`, `70f5fe6ac0a3e6c5f99a089c77c3a35d7ca41c43`, `d58bafb71286c72a0a0db2767c0d904fdee8c59c`, `18969d9a89ef4fe6ad68907066a7bdafdbd45fa6`, `b9c9b0b9c3e586812895e85913db6d3bc4ee52a6`, `195c69a94dadf98a121ea7d2526b57b05165c122`, `8b81680c2196d5ef32eddac86ecfb45656e221c7`, `e0d0102743b1d6df8f9f07a39b7d2d9078196dc2`, `6835e489d66f720bc19c739a78a774df99e90580`, `1172eaf0a8409f1aa460a9e27e33cd9ab3fa5264`, `eb0c98d5ed4f1fc2b3a90d6ff9b001d3e9a728a9`, `74bc54d2517870bddcc0a864689bd26af21ff776`, `8a5645257a2aad9496c44e555b62f0ce8e215444`, `72a7c2e7c02ba02bb550beecef4aabf4ad4a8f56`, `799463e3a05576efea5a739e0691c2e72a034881`, `186b9c999104bc9a409eb7ec45eb073427e3273b`, `49ec6cc90811df8820fdbdcd7eef825d4e83aa7b`, `34b3f3e124fff1ddd1117126c2f9b86f5508abdc`, `bd6ae69a49197d3be23efadac2d0a8f35556e34d`, `863ab4c053da966215dbdf5b1ed63bafd6ae119d`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8a81682`, `373c692a57688eb09fa2d8072a300f99e2c8374a`, `3806e96c5c86306ca9b46af90da7c8c4c4717763`, `612292535e0a3b205b6e69bb4a4fc3f7b78cbe17`, `a0586ed6ab4fcb6cfad4e11b387b018b55598c83`, `4c0fa55e01e2e092f6b85be75f23b0014b0abf1b`, `922f75313d2f82bd3a0365f6c8b255091efe59ed`, `b349e9ee510896bbfa8471470ad9ef165bb7051b`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8a81682`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `612292535e0a3b205b6e69bb4a4fc3f7b78cbe17`, `a0586ed6ab4fcb6cfad4e11b387b018b55598c83`.
- **UI/UX status:** PARTIAL_UI_UX. Category selector, attribute multi-select, template archive/restore, impact preview and paginated incomplete list are connected. Product row direct-open/edit action, completeness snapshot timeline, richer impact diff and bulk repair remain incomplete.
- **Remaining work:** Add direct product drill-down/edit from incomplete queue; show before/after impact diff for template edits; add optional vs required attribute rule types, template duplicate/clone, category-specific import/export; expose completeness snapshot history and scheduled recomputation when template or attribute values change.
- **Blockers / approvals:** No blocker for this workbench. Product queue is Own-only and category-scoped. No Supplier or Reseller tables, dashboards, settings or ledgers were changed. No production database operation was performed.
- **Next single task:** Implement Own PIM completeness automation and repair workflow: trigger snapshot recalculation on attribute/template changes, immutable completeness history timeline, direct open/edit action for incomplete products, and bulk missing-field remediation while preserving template versions.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 111. Own PIM completeness automation, history timeline ও incomplete product repair drill-down

- **Updated at:** 2026-12-31 18:26 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / completeness automation and repair.
- **Blueprint alignment:** Sections 3.5, 3.14–3.15 এবং Own-only product governance requirements।
- **Implemented in this batch:**
  - Own attribute value insert/update/delete, category template insert/update এবং Own product create/category/status change-এ completeness snapshot auto-refresh trigger যোগ হয়েছে।
  - Snapshot refresh rule fingerprint compare করে; rule/value change-এ meaningful immutable snapshot তৈরি হয়, একই state-এ duplicate snapshot তৈরি হয় না।
  - Own product completeness history read RPC ও Kotlin timeline mapping যুক্ত হয়েছে; PIM UI-তে সর্বশেষ ২০টি immutable snapshot দেখায়।
  - Category selector-এর জন্য category-scoped attribute definition এবং active/archived template listing contract যুক্ত হয়েছে।
  - Template lifecycle UI-তে saved template load/edit, archive এবং restore controls যুক্ত; active category conflict guard আছে।
  - Template impact preview active Own product count, proposed template-এ incomplete এবং complete product count দেখায়।
  - Incomplete Own product queue search/pagination সহ connected; প্রতিটি row থেকে সংশ্লিষ্ট product catalogue editor খোলার action যুক্ত।
  - Category-specific template editor checkbox-based required attribute selection ব্যবহার করে; manual ID entry আর primary interaction নয়।
  - Category template selector existing Own category catalogue থেকে আসে; empty category-তেও active category template setup করা যায়।
- **Changed/created files:**
  - `supabase/migrations/20261231230000_own_pim_template_impact_and_incomplete_queue.sql`
  - `supabase/migrations/20261231240000_own_pim_completeness_automation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `8a5645257a2aad9496c44e555b62f0ce8e215444`, `72a7c2e7c02ba02bb550beecef4aabf4ad4a8f56`, `799463e3a05576efea5a739e0691c2e72a034881`, `186b9c999104bc9a409eb7ec45eb073427e3273b`, `49ec6cc90811df8820fdbdcd7eef825d4e83aa7b`, `34b3f3e124fff1ddd1117126c2f9b86f5508abdc`, `bd6ae69a49197d3be23efadac2d0a8f35556e34d`, `863ab4c053da966215dbdf5b1ed63bafd6ae119d`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8a81682`, `373c692a57688eb09fa2d8072a300f99e2c8374a`, `3806e96c5c86306ca9b46af90da7c8c4c4717763`, `612292535e0a3b205b6e69bb4a4fc3f7b78cbe17`, `a0586ed6ab4fcb6cfad4e11b387b018b55598c83`, `4c0fa55e01e2e092f6b85be75f23b0014b0abf1b`, `922f75313d2f82bd3a0365f6c8b255091efe59ed`, `b349e9ee510896bbfa8471470ad9ef165bb7051b`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8a81682`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `612292535e0a3b205b6e69bb4a4fc3f7b78cbe17`, `a0586ed6ab4fcb6cfad4e11b387b018b55598c83`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `74bc54d2517870bddcc0a864689bd26af21ff776`, `7c545be7844b2d1696ddf000a2cfcbd15996d83f`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `3806e96c5c86306ca9b46af90da7c8c4c4717763`, `612292535e0a3b205b6e69bb4a4fc3f7b78cbe17`, `a0586ed6ab4fcb6cfad4e11b387b018b55598c83`, `b19acb0d17fe6c238472dde526694dc478665d22`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `baec77788a451d9cdded06dcc3bf156c3b91c17b`, `179d8240d8f593f25d7d40774cfd09b53de49b24`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `4c0fa55e01e2e092f6b85be75f23b0014b0abf1b`, `922f75313d2f82bd3a0365f6c8b255091efe59ed`, `b349e9ee510896bbfa8471470ad9ef165bb7051b`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `7c545be7844b2d1696ddf000a2cfcbd15996d83f`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `b19acb0d17fe6c238472dde526694dc478665d22`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `a0586ed6ab4fcb6cfad4e11b387b018b55598c83`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4c0fa55e01e2e092f6b85be75f23b0014b0abf1b`, `922f75313d2f82bd3a0365f6c8b255091efe59ed`, `b349e9ee510896bbfa8471470ad9ef165bb7051b`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8a81682`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `b19acb0d17fe6c238472dde526694dc478665d22`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `4c0fa55e01e2e092f6b85be75f23b0014b0abf1b`, `922f75313d2f82bd3a0365f6c8b255091efe59ed`, `b349e9ee510896bbfa8471470ad9ef165bb7051b`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8a81682`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `7c545be7844b2d1696ddf000a2cfcbd15996d83f`, `baec77788a451d9cdded06dcc3bf156c3b91c17b`, `179d8240d8f593f25d7d40774cfd09b53de49b24`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `4c0fa55e01e2e092f6b85be75f23b0014b0abf1b`, `922f75313d2f82bd3a0365f6c8b255091efe59ed`, `b349e9ee510896bbfa8471470ad9ef165bb7051b`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8a81682`, `eab6af530ed19a881c4e44ddbeb9f0fa3c896aae`, `ef87fe0e67a6994a76b4d2b31b0dccc8ba17110d`, `e425eedb53b6f9b7eca6a852ff5097af5aa40518`, `21d5ce9843e812f222edf8caae46f4be37f4e686`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `65037a1ba8cd266cacd7b5866c0bc68db36136b6`, `4df75d73a1db2174423f5983e730a93724ae14f6`, `8dd2af4070354ebf2d205941252c7c2964455963`, `9a468af7002a1c57d1165b4747a84b64b7b7ee3a`, `e836cf4ee0b473b4cee5953c655dd24c707dbed3`, `6721ceff65501998be2e33bcd935d6662c5e3b72`, `b19acb0d17fe6c238472dde526694dc478665d22`, `4c0fa55e01e2e092f6b85be75f23b0014b0abf1b`, `922f75313d2f82bd3a0365f6c8b255091efe59ed`, `b349e9ee510896bbfa8471470ad9ef165bb7051b`, `0f9bc2f4b036c26158b9589c3b840a1ea2a775c2`, `baa7878b4371aadba147768b730903e2f8f4a`.
- **UI/UX status:** PARTIAL_UI_UX. Completeness refresh triggers, immutable timeline, template lifecycle, impact preview, paginated incomplete queue and product editor drill-down are connected. Bulk multi-product repair, category-level summary dashboard and asynchronous large-category recompute queue remain incomplete.
- **Remaining work:** Bulk missing-field remediation and import/export; category-level completeness dashboard; asynchronous recomputation for large categories to avoid long synchronous template-update transactions; completeness snapshot retention and archive policy; optional attribute rules and richer template impact diff.
- **Blockers / approvals:** None for current code contracts. Completeness triggers currently refresh affected Own products synchronously; very large category template updates may increase transaction duration. A queued/background recompute strategy is recommended before very large catalogues. No production database operation was performed.
- **Next single task:** Implement Own PIM bulk remediation and scalable completeness recomputation: create an idempotent background recompute queue, worker claim/lease/retry flow, bulk attribute value save with per-product conflict reporting, and category-level completeness summary. Keep all queues and records Own-scoped.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 112. Own PIM asynchronous completeness queue ও bulk missing-value remediation

- **Updated at:** 2026-12-31 18:48 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / scalable completeness operations and bulk repair.
- **Blueprint alignment:** Sections 3.5, 3.14–3.15 এবং Own product data governance/security requirements।
- **Implemented in this batch:**
  - Own-only completeness recompute job table যোগ হয়েছে; pending/processing job-এ প্রতি product-এ একটিমাত্র open job partial unique index দিয়ে নিশ্চিত।
  - Product create/category/status, attribute value এবং category template/attribute rule change-এ recompute queue enqueue হয়; category-wide enqueue set-based insert ব্যবহার করে।
  - Service-role-only worker RPC row lock + SKIP LOCKED, bounded batch size, processing lease, attempt count, exponential retry, completed/failed state এবং last error সংরক্ষণ করে।
  - Recompute worker Edge Function যোগ হয়েছে; dedicated worker secret যাচাই করে সীমাবদ্ধ batch size-এ RPC চালায়। Supabase function config-এ এই endpoint-এর default JWT gate বন্ধ করে app-level secret authentication রাখা হয়েছে।
  - Completeness overview RPC service-role worker-এর জন্য Own product scope বজায় রেখে চালানো যায়; authenticated app access-এ আগের Own product permission check বহাল।
  - Bulk missing-value fill RPC সর্বোচ্চ ১০০টি Own active product-এ একই attribute value প্রয়োগ করে; existing non-empty value overwrite না করে per-product saved/conflict/failed result দেয়।
  - Bulk value update আগের attribute history বজায় রাখে এবং completeness queue-তে recompute enqueue করে।
  - Android repository, controller ও PIM UI-তে incomplete product multi-select, attribute selector, shared value entry, bulk apply এবং per-product conflict/failure result display যুক্ত হয়েছে।
  - Bulk save শেষে completeness snapshot ও incomplete product queue refresh হয়।
  - Route screen contract-এ asynchronous recompute ও bulk repair capabilities যুক্ত হয়েছে।
- **Changed/created files:**
  - `supabase/migrations/20261231250000_own_pim_completeness_recompute_queue.sql`
  - `supabase/migrations/20261231260000_own_pim_bulk_missing_value_repair.sql`
  - `supabase/functions/own-product-pim-recompute-worker/index.ts`
  - `supabase/config.toml`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `2b6cb9bdb5408cac9b9c810fdebc16ecddd41cb6`, `dc389b52f089e61a9f69187d838b55200872c0fb`, `f0992d1b725e2c3060b1982bc4e043d463fafd52`, `774f02c982e8b39d4756f1783a8377834aca611e`, `96342e2596bf968884f1a3f85081361d0ee4ae95`, `c488833e72924934730c092a58e72bb9a99e43ff`, `10ff42d0055dd7965ef721a362209fddb9b8124f`, `dc70ca04d59153f94f462cc321ff0f0da87729c0`, `551760b10bcf29724b6ca59b85ed89d4be7905e7`, `58cb9afa1234c75f8e992e96fed50e40bbda7efd`, `d7548aff93bb36d40239a82c190c063dedfc1362`, `ae31ae0be4931b8afc3163f8179777742f228ac6`, `2f4ed79651ad6a03b0e2b0bf7cb5cf80085896af`, `aca5aac394d6e16995cb722171d9604e149f5ae1`, `63f5e5f6f8fe2a64186422cce0ec83c010115b46`, `2232d9aac224cb69f1103a6946b34b8faa3ba41c`.
- **UI/UX status:** PARTIAL_UI_UX. Bulk missing-value apply, selection and per-product conflict summary are connected. The worker endpoint is not scheduled by a deployment cron in this repository; scheduler secret/configuration and worker monitoring remain deployment tasks. Bulk value editor currently uses a shared text field with definition-aware type conversion.
- **Remaining work:** Configure a trusted scheduler to invoke the recompute worker with `OWN_PIM_RECOMPUTE_WORKER_SECRET`; add queue dashboard/lease monitoring and dead-letter retry controls; add per-row correction for failed bulk results; support different values per product and bulk import mapping; optimize template-wide enqueue for very large categories and add background progress reporting.
- **Blockers / approvals:** Worker execution requires deployment environment variable `OWN_PIM_RECOMPUTE_WORKER_SECRET` and a trusted scheduler. No external scheduler was provisioned and no job was executed. Existing media scanner also separately requires `OWN_MEDIA_SCANNER_WEBHOOK_SECRET`. No production database or storage operation was performed.
- **Next single task:** Implement Own PIM queue operations and advanced bulk import: secure scheduler integration/runbook, queue status dashboard with retry/dead-letter controls, per-row repair editor for conflicts, and CSV attribute import preview with row-level validation and atomic/partial commit policy.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 113. Own PIM recompute queue operations, failed-job retry ও worker runbook

- **Updated at:** 2026-12-31 19:12 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / queue operations and operational recovery.
- **Blueprint alignment:** Sections 3.5, 3.14–3.15 এবং Own-only security/operability requirements।
- **Implemented in this batch:**
  - Category-scoped recompute queue list RPC যুক্ত হয়েছে; product title, job reason, status, attempts, lease expiry, error, request/completion timestamps পাওয়া যায়।
  - Failed job-এর জন্য authenticated Own product permission-checked manual retry RPC যুক্ত হয়েছে; retry attempt counter reset এবং job pending state-এ ফেরে।
  - PIM UI-তে queue status section, refresh action, job detail/error summary এবং failed-job retry action যুক্ত হয়েছে।
  - Android queue repository/controller mapping ও retry state flow যুক্ত হয়েছে।
  - `OWN_PIM_WORKER_OPERATIONS_BN.md` runbook যোগ হয়েছে; worker secret, scanner secret, scheduler request, HMAC payload, scan states, retry ও signed URL safety contract নথিবদ্ধ।
  - Route screen contract-এ queue dashboard এবং failed-job retry capability যুক্ত হয়েছে।
- **Changed/created files:**
  - `supabase/migrations/20261231270000_own_pim_recompute_queue_operations.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `supabase/functions/own-product-pim-recompute-worker/index.ts`
  - `supabase/config.toml`
  - `docs/OWN_PIM_WORKER_OPERATIONS_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `931c7e1fc85acb3945088743a8ae2f2e19063232`, `f01c1576d8a978e3a43811562467de944b6039b3`, `e97d31438ca95445eaeba6f9862c66464762f593`, `2166708fb8b1412fd9a164273a055d61b3277f93`, `fa48d6e68d9916381571424476e2ba480f6f03e0`, `d381efab32b084dc2bd63b38c5fc9102922786b7`, `414e8d1e8a2862bb041caf68a2b2f7d6b63bca94`, `194ddde88f4af3a2b4d13b9572f42f45a191f114`, `7f5d40de32b536a19ecba16c040abf1b88c7263d`, `d8168ffe664aadc5a71c79fb571683181c512b81`, `2b6cb9bdb5408cac9b9c810fdebc16ecddd41cb6`, `dc389b52f089e61a9f69187d838b55200872c0fb`, `f0992d1b725e2c3060b1982bc4e043d463fafd52`, `774f02c982e8b39d4756f1783a8377834aca611e`, `96342e2596bf968884f1a3f85081361d0ee4ae95`, `c488833e72924934730c092a58e72bb9a99e43ff`, `10ff42d0055dd7965ef721a362209fddb9b8124f`, `dc70ca04d59153f94f462cc321ff0f0da87729c0`, `551760b10bcf29724b6ca59b85ed89d4be7905e7`, `58cb9afa1234c75f8e992e96fed50e40bbda7efd`, `d7548aff93bb36d40239a82c190c063dedfc1362`, `ae31ae0be4931b8afc3163f8179777742f228ac6`, `2f4ed79651ad6a03b0e2b0bf7cb5cf80085896af`, `aca5aac394d6e16995cb722171d9604e149f5ae1`, `63f5e5f6f8fe2a64186422cce0ec83c010115b46`, `2232d9aac224cb69f1103a6946b34b8faa3ba41c`.
- **UI/UX status:** PARTIAL_UI_UX. Queue overview and failed retry are connected. Queue status filtering, worker heartbeat/last-run display, per-row repair detail and automated scheduler deployment remain incomplete.
- **Remaining work:** Configure the trusted scheduler in deployment; add queue status filters and worker heartbeat; add per-product bulk conflict resolution; implement CSV import preview and partial/atomic apply; add queue metrics and alerting.
- **Blockers / approvals:** Worker Edge Function is ready for authenticated scheduler invocation but no scheduler was provisioned. Required secrets must be set by deployment operator. No worker execution, scanner execution, database migration or production storage operation was performed.
- **Next single task:** Implement Own PIM CSV import workflow: bounded file reader, column-to-attribute mapping, row-level typed validation preview, duplicate product/SKU detection, per-row conflict reporting, and explicitly selected atomic or partial apply semantics.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 114. Own PIM CSV import preview, typed validation ও atomic/partial apply

- **Updated at:** 2026-12-31 19:35 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / bulk attribute import.
- **Blueprint alignment:** Sections 3.5, 3.14–3.15 এবং Own product data governance requirements।
- **Implemented in this batch:**
  - 5 MB bounded UTF-8 CSV content reader ও parser যোগ হয়েছে; quoted comma, escaped quote, multiline cell, BOM, duplicate header, column mismatch এবং 100-row batch limit handle করে।
  - CSV-এর প্রথম column অবশ্যই `product_id`; পরবর্তী column header existing Own attribute key-এর সঙ্গে match করে।
  - Android adapter attribute definition অনুযায়ী text/number/boolean/multi-choice value typed JSON-এ রূপান্তর করে; invalid raw cell preview-তে server validation-এর জন্য পাঠানো হয়।
  - Server preview RPC Own active product existence, duplicate product ID, category-compatible attribute ID এবং typed value/allowed option validation করে; row number ও error list ফেরত দেয়।
  - Atomic apply mode-এ preview invalid row থাকলে apply reject হয়; valid preview-এর পরও কোনো row save failure হলে পুরো transaction rollback হয়।
  - Partial apply mode প্রতিটি product row আলাদা subtransaction-এ চালায়; সফল row সংরক্ষণ হয়, failed row rollback হয়ে per-row error ফেরত দেয়।
  - CSV import apply existing Own PIM value save/history flow ব্যবহার করে; completeness recompute queue-তে job enqueue হয়।
  - PIM screen-এ CSV file picker, preview summary, invalid row detail এবং Atomic/Partial apply action যুক্ত হয়েছে।
  - Route contract-এ CSV import preview, atomic/partial import ও row-level error capability যুক্ত হয়েছে।
- **Changed/created files:**
  - `supabase/migrations/20261231280000_own_pim_csv_import_preview_and_apply.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductPimCsvReader.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductPimCsvContentReader.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `c488833e72924934730c092a58e72bb9a99e43ff`, `10ff42d0055dd7965ef721a362209fddb9b8124f`, `dc70ca04d59153f94f462cc321ff0f0da87729c0`, `551760b10bcf29724b6ca59b85ed89d4be7905e7`, `58cb9afa1234c75f8e992e96fed50e40bbda7efd`, `d7548aff93bb36d40239a82c190c063dedfc1362`, `ae31ae0be4931b8afc3163f8179777742f228ac6`, `2f4ed79651ad6a03b0e2b0bf7cb5cf80085896af`, `aca5aac394d6e16995cb722171d9604e149f5ae1`, `63f5e5f6f8fe2a64186422cce0ec83c010115b46`, `2232d9aac224cb69f1103a6946b34b8faa3ba41c`, `3424aaa548dce28208c60f29abd1680767eed3b7`, `127094e08f558690b816393ed971aad7843a22b9`, `11bfbf667b7b91428279fbefc8f7fec8fc504bca`, `3051f90a80dddc427a0995d71f4b8f371ed6788b`.
- **UI/UX status:** PARTIAL_UI_UX. CSV file selection, preview, invalid row display and atomic/partial apply actions are connected. SKU-based product resolution, column mapping wizard, downloadable template, dry-run diff, per-row correction UI and progress for large multi-batch files remain incomplete.
- **Remaining work:** Add SKU/variant identifier resolution; provide CSV template export and column mapping wizard; support files over 100 rows via sequential bounded batches with resumable checkpoints; add row correction and per-field conflict resolution; add import job history and undo/compensation policy.
- **Blockers / approvals:** No blocker for product-ID based import. CSV currently requires Own product ID in first column and matches attribute keys exactly. Atomic mode is a single database transaction limited to 100 rows; partial mode reports per-row failures. No production import was executed.
- **Next single task:** Implement Own PIM CSV mapping and resumable large-file import: SKU/variant-to-product resolution, user-reviewed column mapping, 100-row checkpoint batches, import job history, duplicate detection across batches and explicit rollback/compensation policy.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 115. Own PIM CSV multi-batch preview ও in-session resumable partial apply

- **Updated at:** 2026-12-31 19:58 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / larger CSV import batches.
- **Blueprint alignment:** Sections 3.5, 3.14–3.15 এবং Own-only bulk data governance।
- **Implemented in this batch:**
  - CSV parser-এর bounded row ceiling ১০০ থেকে ১,০০০ করা হয়েছে; 5 MB file cap এবং 100-row server RPC batch cap বজায় আছে।
  - Preview 100-row chunk-এ server-এ পাঠানো হয় এবং row number original CSV position অনুযায়ী পুনরায় map হয়।
  - Atomic mode এক transaction-এ সর্বোচ্চ ১০০ row পর্যন্ত সীমাবদ্ধ; বড় file-এ atomic apply block করে partial mode ব্যবহার করতে হয়।
  - Partial mode 100-row chunk sequentially apply করে; প্রতিটি সফল chunk-এর পর in-memory offset, saved/failed counters ও row result UI state-এ রাখা হয়।
  - Network interruption হলে একই app session-এ পরবর্তী partial apply action শেষ সফল offset থেকে resume করতে পারে; failed validation row আলাদা failed result হিসেবে থাকে।
  - Preview validation এখন template-required এবং definition-required attribute union বিবেচনা করে; missing required field row-level error হিসেবে দেখায়।
  - Partial apply server-side preview-তে invalid row skip করে failed status/error ফেরত দেয়; invalid row-এর অন্য valid row-গুলো আলাদাভাবে apply হতে পারে।
  - Existing required value না বদলে অন্য attribute update করার জন্য Own PIM save RPC-তে safe partial-update semantics যোগ হয়েছে।
  - CSV parsing IO dispatcher-এ সরানো হয়েছে; import UI-তে batch progress এবং per-row error summary দেখানো হয়।
- **Changed/created files:**
  - `supabase/migrations/20261231280000_own_pim_csv_import_preview_and_apply.sql`
  - `supabase/migrations/20261231180000_own_product_pim_attributes_and_media.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductPimCsvReader.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductPimCsvContentReader.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `4ba8492dc225ed9a2d8d320f79446984730d800b`, `c6d67fb2e0f199fb50ed9b975d06fd8fa5379016`, `2bed0f7b5bff2b799848feb64e5696d8622a371c`, `8f43a375851cd7aa1d2d493d82a53f46b537333c`, `28ff3f7c3056624f048d4bc65b994618dc1f8c55`, `d8bbf82d75e95170d8c8c5b3cbc5d176c413918d`, `3c97180d06726d602eaca00f889a3caf348aaa9c`, `e4b3a568fd564bbfdc70f681cba7fcc6e8bfb27b`, `1fa8270b38b50c32ae7a7264962ec8ceb5d59956`, `11bfbf667b7b91428279fbefc8f7fec8fc504bca`, `3051f90a80dddc427a0995d71f4b8f371ed6788b`, `127094e08f558690b816393ed971aad7843a22b9`, `3424aaa548dce28208c60f29abd1680767eed3b7`, `fe7479ec6350021f2d12ad2aa38ae9fd70b34b69`.
- **UI/UX status:** PARTIAL_UI_UX. 1,000-row preview and chunked partial apply are wired; import resume is in-memory for the current app session only. Durable resume after process death, SKU/variant mapping, custom column mapping and downloadable import template remain incomplete.
- **Remaining work:** Add a user-reviewed column mapping wizard; support product SKU/variant lookup in addition to product ID; persist import job/checkpoint/result server-side so resume survives process restart; add import history, cancellation and compensation/undo policy; add per-row correction UI.
- **Blockers / approvals:** No blocker for product-ID based import. Large-file partial mode is in-session resumable, not durable across app restart. Atomic mode is deliberately capped at 100 rows. No CSV import was executed against production data.
- **Next single task:** Implement Own PIM import mapping and durable import jobs: SKU/variant resolution, user-reviewed attribute column mapping, server-persisted job/checkpoint state, resumable partial apply across app restarts, cancellation and import history.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 116. Own PIM durable CSV import jobs, process-resume, history ও cancellation

- **Updated at:** 2026-12-31 20:24 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / durable bulk import operations.
- **Blueprint alignment:** Master Blueprint Sections 3.13–3.14, 4.4 এবং Own-only data governance/security।
- **Implemented in this batch:**
  - Durable Own CSV import job ও row-result tables যোগ হয়েছে; normalized row payload, category, file label, preview counts, current offset, saved/failed counters, status ও timestamps server-side থাকে।
  - Import job creation RPC সর্বোচ্চ ১,০০০ row নেয়; ১০০-row preview chunk করে, original row numbering বজায় রাখে এবং cross-chunk duplicate product ID শনাক্ত করে।
  - Job preview result per-row valid/invalid state ও error array হিসেবে persist হয়; payload ও job rows কেবল job creator-এর authenticated read policy-তে পাওয়া যায়।
  - Durable apply RPC ১০০-row batch-এ server-side checkpoint advance করে; invalid preview rows partial apply-তে skip হয় এবং failed হিসেবে count হয়।
  - Atomic job apply এক transaction ও এক batch-এ সর্বোচ্চ ১০০ valid row; partial job apply একাধিক persisted batch-এ চলে।
  - App process বন্ধ/পুনরায় খোলার পর category import history থেকে previewed/applying job load করে server-side next offset থেকে resume করা যায়।
  - Job cancel RPC ও UI action যোগ হয়েছে; ইতোমধ্যে commit হওয়া partial batch অপরিবর্তিত থাকে, পরবর্তী batch বন্ধ হয়।
  - Import job row result read RPC, import history list, open/resume/cancel UI এবং repository/controller integration যুক্ত হয়েছে।
  - Durable job API-তে job creator check, Own PIM permission, row ownership এবং server-side apply policy রাখা হয়েছে।
- **Changed/created files:**
  - `supabase/migrations/20261231290000_own_pim_durable_import_jobs.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `142ac4a320991cf5527462ca13515b5df4ad3ead`, `8a806b7637b4d6032c51dd33c317b3f44e5f020d`, `4664f49446fcac7cbe05657b61aa7f51c53ca87a`, `7188325172a694b80f2d7c2968ed31dbf137b130`, `742335dda16d7efef7374b848360bce38ee1fcb9`, `b2ffb9c0b4716af4ae57f26d31c67f905d0d56ab`, `13b27ffe278a0a4681017ac49f5e9a437413abaf`, `c09206301e96b4fc955b2ef736e81eb18c7c8232`, `5d13dc549c031e720e6348365a13c92f7835f2c2`, `45bd206669075993902613dba7ee9dac67271f53`, `227ed2ede7fb5bf6b6a4b865842434ad0d2c742e`, `2c9a49f0c9fe6846aace68618a830967d16b6f93`, `334d3393ed55ea4f6364a07f62b3ec04d6cc413f`, `3658005597b4638e96eff005f0916845acbec6d4`, `d0949defbf50dc94b2292e496f45c80c44084b44`, `2f9f7c2009db7cd9b00cccc1e5eeeba0c3276e3f`, `1c1e803983611681af793c214f6da679a8898dc6`, `9c5d64f92f923dbb39746fa2a32ac325256287de`.
- **UI/UX status:** PARTIAL_UI_UX. Durable job creation, preview, history, open/resume, cancellation and progress display are connected. User-reviewed custom column mapping, SKU/variant resolution, import result export and explicit compensation workflow remain incomplete.
- **Remaining work:** Add mapping wizard for arbitrary CSV headers to Own attribute keys; support SKU/barcode/variant lookup with duplicate/conflict review; add durable import job event timeline and downloadable row report; define compensation/undo for already committed partial batches; add import retention policy.
- **Blockers / approvals:** No blocker for product-ID based durable import. Cancellation stops future batches only and does not reverse previously committed partial batches. Atomic mode is capped at 100 rows. No import job was created or applied in production.
- **Next single task:** Implement Own PIM CSV mapping and identity resolution: SKU/barcode/variant-to-product mapping, user-reviewed column mapping, preview of duplicate/ambiguous product matches, downloadable category import template and explicit conflict policy.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 117. Own PIM CSV identity resolution foundation

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / CSV identity mapping and product resolution.
- **Blueprint alignment:** Own product catalogue ownership, variant registry, import traceability and three-business data isolation.
- **Implemented in this batch:**
  - Added a read-only, authenticated Own-scoped identity resolver RPC for canonical Own product ID, variant ID, SKU, barcode, variant SKU and variant barcode.
  - Resolver intersects all supplied identifiers per row; returns matched, ambiguous, conflict, not_found or missing_identifier without mutating product or variant records.
  - Product and variant candidates are constrained to the selected Own category and Own ownership; inactive variants are excluded.
  - Added typed Android identity-match result model and repository contract.
  - Connected the Supabase repository adapter to the new RPC with bounded 100-row requests and structured candidate/result mapping.
- **Changed/created files:**
  - `supabase/migrations/20261231300000_own_pim_import_identity_resolution.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `a8e7045226fd8a1aa8893bb3fb7707520430c155`, `d1c9866bd3bf08ea676ff602d9681c96f43687eb`, `45ea71ce4c56547e16609ead60548f232c45f6c0`, `edfc5451a18cd46a55126d331be92e74dce12ecd`, `1ecee9ebcf2b2dc241f844f6cdb5481d74a1e2a6`
- **UI/UX status:** BACKEND_CONTRACT_ONLY. Identity resolver is exposed to the Own PIM repository; no user-reviewed mapping screen or import flow wiring has been added in this batch.
- **Remaining work:** CSV parser still requires `product_id`; add arbitrary-header parsing, user-reviewed mapping of columns to product/variant identifiers and attribute keys, resolution preview with ambiguous/conflict row details, and durable job creation using resolved product IDs. Add category CSV template export.
- **Blockers / approvals:** None. No product, variant, stock, order or finance record was changed. No Supabase migration was executed.
- **Next single task:** Implement the Own PIM CSV mapping wizard end-to-end: parse arbitrary unique headers, map each header to one supported Own identity field or category attribute, preview identity resolution and row-level conflicts, then create/resume the existing durable import job only from reviewed mappings. Add category-specific template export. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 118. Own PIM CSV mapping wizard, identity preview ও category template export

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / durable CSV import mapping and identity resolution.
- **Blueprint alignment:** Own product attribute governance, variant SKU/barcode registry, category-specific PIM and durable import workflow.
- **Implemented in this batch:**
  - CSV reader now accepts arbitrary unique headers rather than requiring the first column to be `product_id`; existing byte, cell, row and column bounds remain.
  - Added a user-reviewed mapping surface for each CSV column. Columns can be skipped, mapped to Own product ID, variant ID, SKU/barcode identifiers, or an existing category attribute.
  - Added safe initial mapping suggestions for canonical identifier headers and exact category attribute keys; user confirmation remains required before preview/job creation.
  - Controller now stages parsed rows, headers and mapping choices, then resolves product identity in bounded 100-row requests through the Own-only resolver.
  - Multiple supplied identifiers are resolved together; ambiguous, conflicting and unmatched rows remain visible in the identity preview and are not silently assigned to a product.
  - Attribute columns are converted through the existing category definition/type contract and passed to the existing durable import preview/job workflow.
  - Fixed durable job payload encoding so job creation can carry the existing 1,000-row limit while direct preview/apply calls remain bounded to 100 rows.
  - Added category-specific CSV template export with product ID, variant ID, variant SKU, variant barcode and current category attribute keys.
  - Registered mapping, identity preview, conflict review and template export capabilities in the Own PIM screen contract.
  - Preserved the existing durable checkpoint, atomic/partial apply and cancel/resume workflow.
- **Changed/created files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/OwnProductPimCsvReader.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `7c94d6bad77981d3a97e39d993713ef67c54fcf9`, `db80201466e2ba83a22fc959e31794b3d33d48ed`, `88298e5eed1653a28e4b12c6d0047aec7f75d3da`, `7e221b174566b23e5061b8cccfbd901ee10aafcc`, `3d268aa8324d3a3c924b6dceb1f1505859d33832`, `dbc1c1199d806bb89b1ccc5cb132da3455f47764`, `63f5fbaef0c97ac84ce696ce65485f3161a9e2f8`, `49cdc6d3a0eceb35cd79db86f1166bec34922fc2`, `edcd63f57115087681a34e75c685bb37ff01d1be`, `1b3d92e45f50a2245909fe8fb46f1a3d8f4dcb50`, `0915deca4ac8edef49f60ca1905c3c0b4372266b`
- **UI/UX status:** PARTIAL_UI_UX. Mapping controls, identity status summary, row-level non-match details and template export entry/action are connected. Durable job history currently retains product resolution outcome through job row validation status, but the original identifier candidates and detailed identity match evidence are not persisted as a dedicated immutable mapping snapshot.
- **Remaining work:** Add durable import mapping snapshot and identity evidence to job history; provide row-level correction for ambiguous/conflicting/not-found rows before apply; export import result/error report; add explicit compensation workflow for already committed partial batches and import retention policy. SKU/variant match resolution does not change variant or product records.
- **Blockers / approvals:** None for current implementation. No production import, database migration, storage write or worker execution was performed. Existing import job remains Own-only and creator-scoped.
- **Next single task:** Implement durable CSV mapping snapshot and identity-evidence history, including row-level correction/re-resolution for ambiguous, conflicting and unmatched rows before the durable import job can be applied. Keep already committed partial batches immutable and do not invent automatic rollback. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 119. Own PIM durable mapping evidence ও pre-apply row correction

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / durable CSV import governance and correction.
- **Blueprint alignment:** Own-only product identity, creator-scoped import ownership, immutable import history and controlled data correction.
- **Implemented in this batch:**
  - Added durable import-job columns for the reviewed header mapping and complete per-row identity-resolution evidence.
  - Added identity status, match type and candidate Own product IDs to durable import row records.
  - Added an authenticated, creator-scoped RPC to attach mapping/evidence snapshots before any apply checkpoint advances; the RPC updates row identity status and job valid/invalid counts.
  - Added an authenticated pre-apply row correction RPC. It requires an active Own product in the same category, updates the persisted row payload, re-runs server-side attribute preview and records a row-corrected event.
  - Added typed job-level mapping/evidence and row-level identity fields to the Android domain model.
  - Repository now attaches the reviewed mapping/evidence snapshot during durable job creation and exposes row correction.
  - Controller reloads persisted evidence and supports correction of ambiguous, conflicting or unmatched rows before apply.
  - PIM UI shows saved mapping, identity status/candidate information and a manual Own product ID correction field for unresolved rows while the job is still untouched.
  - Registered durable mapping evidence and row correction in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231310000_own_pim_import_mapping_evidence_and_row_correction.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `abb830a469fc5190e1e06d2f5036b9cfd4979e46`, `c5524b78aa6a7a03094ef00a876e1167e2ae9c91`, `2071c9f115a17e5688127a7e3b9d013f131a648e`, `b6a99ef5c73f138425dc718fe09a8031d4184f59`, `b4018e0d205bb230eb2553dbab7ccb6c4c2b9943`, `8d366a82e54d3530becde7227964bd8d577a9c74`, `45195b1e674afc75f82700ba4135deeef381ffe0`, `ed7b9bc92722e62d7d31f4a9c68f76b014bc3b3c`, `0d2ae9e52535291281bc094b17c76b28104024e7`
- **UI/UX status:** PARTIAL_UI_UX. Mapping/evidence is visible and unresolved rows have a pre-apply manual correction path. A dedicated product search/picker is not yet provided; correction currently accepts a product ID and the server validates Own/category/active ownership. Identity evidence is stored as a job snapshot; correction updates row-level evidence and event history.
- **Remaining work:** Add a product search/picker to row correction; expose import job event timeline; export row-level success/error report; define explicit compensation for already committed partial batches and retention/archive policy. Correction is blocked after apply begins to preserve committed batch immutability.
- **Blockers / approvals:** No automatic rollback or financial/business policy was invented. Corrected rows are server-previewed before they become eligible for apply. No production import or database operation was performed.
- **Next single task:** Implement Own PIM import job event timeline and downloadable row-level result report, including durable mapping, identity corrections, per-batch apply counts and cancellation history. Keep partial batch commits immutable and expose compensation as a separate explicit workflow rather than an automatic rollback. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 120. Own PIM import event timeline ও downloadable row result report

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / durable CSV import observability and operator reporting.
- **Blueprint alignment:** Import audit trail, immutable job history, row-level outcomes and Own-only data ownership.
- **Implemented in this batch:**
  - Added a creator-scoped read-only RPC for the immutable Own PIM import job event timeline.
  - Added typed import event domain model and repository retrieval, preserving event type, JSON details, actor and timestamp.
  - Controller loads event history with active jobs and refreshes it after job open, apply and cancellation.
  - PIM UI displays chronological event history including mapping review, apply batch, row correction, cancellation and completion events.
  - Added a downloadable CSV result report with row number, product ID, apply status, identity status, match type, candidate IDs and row errors.
  - Connected Android document creation/storage flow for the report and registered timeline/report capabilities in the screen contract.
  - Existing creator-scoped RLS and job-owner RPC checks remain the access boundary.
- **Changed/created files:**
  - `supabase/migrations/20261231320000_own_pim_import_job_event_timeline.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `9926498346f138046570d3b93aeb5fe45a869e4c`, `87eb0623e3087f238e5693da3a7413db56df2bb1`, `cbfe969725a6d1f37a2c28c1b9b49f86fc386751`, `875cf5577d44d0158dd3bd2ccae27ee3d4a2e009`, `3c00dc4cee53cd030388c3db0bcea89090f358ab`, `b0e845040122e0d713eea282822c21916dd984d2`, `34451dc87cd286a9afbbf592668c3d9341b90f58`, `199e60e01b3b50128eef2ebc6485213a94573c67`, `cc0c9ee59e1701ec4889f52561cdb806bce67d4c`, `a098e9640243ceb88681eea64314efb7b9ae2174`
- **UI/UX status:** PARTIAL_UI_UX. Event timeline and downloadable row report are connected. The report is row-level; event details remain in the on-screen timeline and are not yet included as a second report section.
- **Remaining work:** Add a combined event + row export, import retention/archive policy, durable job cleanup with audit-preserving retention, product search/picker for manual correction, and explicit compensation workflow for already committed partial batches. No automatic reversal of committed rows is allowed.
- **Blockers / approvals:** No retention duration or compensation accounting policy was specified by the existing product contract; do not delete or reverse historical import data without a defined safe policy. No production import was executed.
- **Next single task:** Implement import job retention/archive lifecycle without destructive deletion: explicit archive state, owner-scoped archived history, configurable retention boundary and audit-preserving cleanup eligibility. Preserve immutable row results, event history and already committed partial batches. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 121. Own PIM import job non-destructive archive lifecycle

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / durable import history lifecycle.
- **Blueprint alignment:** Own PIM product lifecycle, import auditability and preservation of historical product/order snapshots.
- **Implemented in this batch:**
  - Added archive metadata to durable Own PIM import jobs without deleting payload rows, row outcomes, mapping evidence or event history.
  - Added creator-scoped archive RPC; only completed, cancelled or failed jobs can be archived, and an explicit 3–300 character reason is required.
  - Added creator-scoped restore RPC; archived jobs can be returned to active history without changing import status or row data.
  - Archive and restore actions append immutable events to the job timeline.
  - Added domain and repository support for archive metadata and archive/restore commands.
  - Added controller state refresh for archived jobs and event timeline.
  - Added archive reason input, terminal-job archive action, archived timestamp/reason display and restore action to Own PIM history.
  - Registered non-destructive archive/retention lifecycle in the screen contract.
  - No scheduled deletion, payload purge or automatic retention expiry was introduced; retention duration remains unconfigured.
- **Changed/created files:**
  - `supabase/migrations/20261231330000_own_pim_import_job_archive_lifecycle.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `e43230c4373131b0a6ca7347bd0e073dea7890c8`, `f5c5129155e65e6f618411f475297f4c0dec64b1`, `86b01ce91a9c0db2913ff7bdc52cda15b4869574`, `68356513ace6df3d346c4c904b75105f46823f01`, `10e118971c9d22bcb7aa0714f6f03e06c7c48494`, `d0ffc46f11157d1716d8f207510a58f52ad67820`, `9abcdef7ea8a74837a0b2c5468e8dd58f3bb531d`, `6fd2b1be8ebef90a38b6d42b3917f37b1f7cbc3a`
- **UI/UX status:** PARTIAL_UI_UX. Archive/restore controls and reason capture are available in import history. Archived rows remain visible in the current list with their status and can be restored.
- **Remaining work:** Add a product search/picker for row correction; add import result export with event timeline; implement explicit, permissioned compensation for partial batches using immutable before/after attribute history; define retention duration only when supported by an approved policy.
- **Blockers / approvals:** No automatic deletion or automatic rollback was added. No retention duration was assumed. Previously committed partial rows remain unchanged by archive/cancel.
- **Next single task:** Implement Own PIM partial-import compensation planning and execution from immutable attribute-value history: capture exact before/after state per imported row, preview affected products/attributes and conflicts, and expose a separate permissioned compensation action that restores only values still matching the import's recorded after-state. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 122. Own PIM partial-import guarded compensation

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / CSV partial import rollback plan and compensation.
- **Blueprint alignment:** PIM 3.13 bulk import dry-run, row-level errors, duplicate policy and rollback plan; immutable product attribute history.
- **Implemented in this batch:**
  - Added per-import-row before/after attribute snapshots, applied timestamp and compensation lifecycle state.
  - Replaced the durable import batch apply RPC with a snapshot-aware version. It captures current attribute values before each batch write and records exact resulting values only for rows actually saved.
  - Added a read-only compensation safety preview for saved rows with available snapshots.
  - Compensation preview compares every current attribute value with the exact recorded import after-state and blocks rows changed after import.
  - Compensation also blocks restoring a required attribute to a missing value, preventing a rollback from violating current required-field rules.
  - Added an explicit, creator-scoped compensation RPC that restores only selected safe rows through the existing validated Own PIM write path. Each row is isolated; failed/conflicting rows are not overwritten.
  - Compensation state and conflicts are retained in the import row; compensation completion/conflict events are added to the durable job timeline.
  - Added Android compensation domain/repository/controller support and an explicit safety-preview plus “safe rows only” action in the PIM UI.
  - Added category-scoped product picker for manual correction of unresolved import rows; server still validates active Own ownership and category.
  - Extended row report with compensation status and timestamp.
  - Registered compensation and product-picker actions in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231340000_own_pim_import_compensation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `8ab8ea560a171b282563bb80ec26f07f238d4bdf`, `7f13cc8db683c783bb2920dc5a5ba0c372b8d571`, `dfd9e25f57be25d215b577dd6ecfdc5f887adcda`, `46db5a82461e44309ab6c825057b6e8ba146d790`, `7549735bd44a3dac08b47948f7fc5a93fd5c6e15`, `8b50fc1f968406f9cb887189c48934d801928e5c`, `e5b29d8113772f4116fc02015f9befd95c91139a`, `0616145538be9a676994bad8233503f9d752fe3d`, `6e7de4ee52dfa37145f082d4ab1595efbc48466e`, `73c1ec14716d865ed50668dcbcb72d6f5d38fed0`, `1328846342de79e966d33b2a1074299df38a91af`, `59a5ca5db2085394d0090b1bffb56d1093e05cde`, `f384e14feda92048fe8ce574f7c09ecdfbc513e3`, `b29a24b2a23b922cce3e9bb8ed851d541aa1966b`, `9ef689951d2b66d2172692a299d1e7ef36ac5fa3`, `b32ff527c90515e656fe65638bbd2c739453abe5`
- **UI/UX status:** PARTIAL_UI_UX. Operator can preview compensation safety and apply only rows still matching the recorded after-state. The correction UI now offers category-scoped Own products instead of relying only on free-text IDs.
- **Remaining work:** Compensation is attribute-value scoped and does not reverse product/variant/stock/order changes. Add a combined event + row export, expose per-row before/after detail for audit review, and add product search filtering for large catalogues. Retention duration remains unset; archive is non-destructive.
- **Blockers / approvals:** No automatic rollback is performed. Rows without before/after snapshots (legacy jobs) are excluded. Required-field restoration and post-import edits produce conflicts rather than forced overwrite.
- **Next single task:** Implement a combined import audit export containing job metadata, saved mapping, row-level identity and before/after attribute snapshots, apply/cancel/compensation events, and conflicts. Ensure sensitive product data remains scoped to the authenticated Own PIM operator. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 123. Own PIM combined import audit export

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / import audit and compensation evidence.
- **Blueprint alignment:** Bulk import rollback plan, row-level errors, audit history and governed data export.
- **Implemented in this batch:**
  - Exposed per-row before/after attribute snapshots and compensation timestamp in the Android import row model.
  - Added a full audit CSV export alongside the existing concise row-level result export.
  - Combined export includes job metadata/status/archive details, saved header mapping, per-row identity resolution and candidates, row status/errors, before/after values, compensation state/timestamp, and immutable event timeline.
  - Export is generated from the creator-scoped Own PIM job data already loaded by the authenticated repository; no broad cross-business export path was introduced.
  - Registered the full audit export action in the Own PIM screen contract.
- **Changed/created files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `5cc7255aca15894c29b859182b3246a9081934a6`, `c0954369eb1adb897f3d6b6f9ea0d5db878fab60`, `f3edb62ddd633e0b071bcd08f526eb699c10f95f`, `557211994d1d0e8b1740ac44c9aebbf80329dbc2`
- **UI/UX status:** PARTIAL_UI_UX. Operator can download a compact row report or a combined audit report containing mapping, identity, before/after, compensation and event history.
- **Remaining work:** Add search/filter to the category-scoped product correction picker; expose audit export through a persistent job-detail screen; implement product duplicate/merge workflow from Blueprint PIM 3.12; no retention expiry is enabled.
- **Blockers / approvals:** Export includes PIM attribute snapshots and therefore remains creator-scoped and permission-gated. No production import or export was executed.
- **Next single task:** Improve the unresolved-row product picker with searchable category-scoped results and clearer candidate matching, keeping server-side Own/category/active validation authoritative. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 124. Own PIM searchable correction picker

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — PIM / unresolved CSV identity correction.
- **Blueprint alignment:** Own product master identity, category-scoped access and operator-safe bulk import correction.
- **Implemented in this batch:**
  - Added live name/ID filtering to the category-scoped product correction picker.
  - Search updates the available product choices without changing the selected durable import job or row payload.
  - Candidate identity matches are preselected when a single candidate exists; the server still validates active Own ownership and category on correction.
  - Kept the manual ID fallback only when no matching local product choice is available.
  - Registered searchable picker capability in the Own PIM screen contract.
- **Changed/created files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `e430b401b56168f4ece4b4e6022fb86dd4c0ba62`, `3a61ed92f8e09315c01a8ecb163fb1665e8ad2c5`
- **UI/UX status:** PARTIAL_UI_UX. Unresolved rows can be corrected using searchable Own product choices constrained to the import category.
- **Remaining work:** The current PIM import flow has identity resolution, reviewed mappings, durable evidence, row correction, apply/resume, archive, compensation and audit export. Next blueprint gap in this area is product duplicate detection/merge governance, including safe SKU/barcode collision handling and immutable merge audit.
- **Blockers / approvals:** No cross-category or non-Own product selection is offered. Server-side validation remains authoritative.
- **Next single task:** Implement Own product duplicate SKU/barcode detection and a preview-first merge workflow with explicit source/target selection, conflict reporting, preserved historical order-line references and immutable before/after audit. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 125. Own product duplicate detection ও dependency-aware soft merge

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — product master duplicate governance and merge audit.
- **Blueprint alignment:** PIM 3.12 duplicate SKU/barcode detection and merge process; PIM 3.20 historical order-line snapshot preservation.
- **Implemented in this batch:**
  - Added category-scoped duplicate candidate search using normalized product title, brand and category.
  - Added a server-side merge safety preview with explicit dependency counts and blockers for stock, variants, PIM attributes, media/assets, historical order items, inventory purchase/adjustment ledgers and active import rows.
  - Added an authenticated soft-merge operation for dependency-free duplicate source products only. Source is marked inactive; target remains unchanged; source row is not deleted and no historical order, stock or ledger references are rewritten.
  - Added an Own-only merge registry and append-only before/after merge history with operator reason, actor and timestamp.
  - Merge preview and execution both enforce same category, normalized title/brand match, active source/target, no previous merge mapping and zero unsupported source dependencies.
  - Existing global unique SKU and barcode indexes in the variant registry remain the write-time duplicate collision guard; this workflow does not bypass or weaken those constraints.
  - Added typed domain/repository APIs, controller workflow, candidate list, safety preview, blockers, explicit merge reason and merge action in the PIM UI.
  - Registered duplicate detection and dependency-aware merge capabilities in the Own PIM screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231350000_own_product_duplicate_detection_and_safe_merge.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `e5a7dda0889cc449a8286820fa3828c7509c1964`, `cd4415af077cac07818bf797ea7d3faf6e7fb798`, `51a2e3c752f6325b85d83d0f1f29a1fd52b06c8a`, `23a58665b3ed8a6b6ad1977c11292fb2b1dddcb5`, `8457b43e65047fdb861cbd5c1b9f377995720fc3`, `63a1e7f56b10250e5f7bdb397287ac9084897809`, `1d26f36c19fc7a89b484f306cde38423d26f6133`, `7ce0a43f80107b8772b4af961f30d833f3a58da7`
- **UI/UX status:** PARTIAL_UI_UX. Operators can find exact title/brand/category candidates, inspect dependency blockers and perform a reasoned soft merge only when no unsupported dependent records exist.
- **Remaining work:** Duplicate search currently uses exact normalized title/brand/category. Add candidate search by variant SKU/barcode and an explicit merge-history list. The current soft merge intentionally does not transfer dependent data; source products with dependencies require dedicated workflows. Existing SKU/barcode unique indexes prevent new collisions.
- **Blockers / approvals:** Product merge with stock, variants, PIM values, media, order items or inventory ledger history is blocked. This preserves historical order snapshots and avoids hidden stock/cost movement. No delete or automatic data transfer is performed.
- **Next single task:** Add variant SKU/barcode duplicate diagnostics and merge history browsing, while retaining unique-index collision prevention and keeping all dependent-record merges blocked pending a dedicated domain-specific workflow. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 126. Variant SKU/barcode diagnostics ও product merge history browsing

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business only — product duplicate governance and merge audit.
- **Blueprint alignment:** PIM 3.12 duplicate SKU/barcode detection and merge process, audit traceability.
- **Implemented in this batch:**
  - Added a category-scoped read-only diagnostic RPC for duplicate active variant SKU and barcode groups.
  - Existing unique SKU and barcode indexes remain the write-time guard; diagnostic reports any legacy/manual integrity collision if one exists.
  - Added a category-scoped merge-history RPC returning source/target names and IDs, reason, before/after snapshots, actor and timestamp.
  - Added typed Android diagnostics/history models and repository mapping.
  - Controller now loads duplicate product candidates, SKU/barcode diagnostics and merge history together; refreshes all three after a merge.
  - PIM UI displays SKU/barcode collision counts and detail rows plus recorded merge history.
  - Registered diagnostics and merge-history browsing in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231360000_own_product_merge_history_and_variant_identity_diagnostics.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `c125badadbaefb3c24dd3b124fb01a994d6ce526`, `6f7c83a177cb6a9da61d0bb3b4f7487bce83fa74`, `695cc45b417a6ac405a2fe536accf54692c7cf58`, `4a50da4a690ab5778dd3d9816b3657c8d7739b71`, `1ab958e2f16b64cc49f140b9eda9017f967b2a32`, `f9ba20b6bdc5ba3286759d4456bcc21339f9b7f4`, `2e232f51589581a1733109049c9255119fa163ea`
- **UI/UX status:** PARTIAL_UI_UX. Product duplicates, variant identity conflicts and prior soft merges are visible in the PIM governance section.
- **Remaining work:** Add SKU/barcode-specific duplicate candidate search when uniqueness constraints are relaxed or legacy conflicts exist; current diagnostic is read-only and reports only actual collisions. The safe merge workflow still blocks all source products with dependent records.
- **Blockers / approvals:** Dependent-record transfer is intentionally not supported. No product/variant/order/inventory history was reassigned or deleted.
- **Next single task:** Review the wider Own Business and Parent Admin Blueprint backlog after the PIM import/duplicate epic, identify the next unfinished coherent epic from the latest handoff, and continue implementation without running verification. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 127. Own OMS server-side search, status filters ও stable pagination

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Blueprint Section 8.20–8.24, order queue search and operational visibility.
- **Blueprint alignment:** Search by order ID/customer/phone/SKU/tracking/payment reference, status filters, stable pagination and Own-only order scope.
- **Implemented in this batch:**
  - Added authenticated Own-only server-side order search RPC over canonical `own_business.orders`.
  - Search supports order ID, customer name, phone, address, order-item snapshot text, variant SKU/barcode, shipment tracking reference/URL and recorded customer collection transaction reference.
  - Added status filtering and bounded offset/limit pagination with deterministic `created_at DESC, id DESC` ordering.
  - Added targeted indexes for status ordering, order-item lookup, shipment tracking reference and collection transaction reference.
  - Added repository query contract and Supabase adapter; existing unfiltered legacy list method remains source-compatible.
  - Controller now debounces text search, reloads from the server on query/status changes and requests further pages using the same filter snapshot.
  - Removed client-only filtering that would otherwise hide server matches found through SKU, tracking or payment reference.
  - Kept status filter choices stable across filtered pages.
  - Updated the search hint and Own Orders screen contract with supported search fields and pagination responsibilities.
- **Changed/created files:**
  - `supabase/migrations/20261231370000_own_oms_server_search_and_filters.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `2fc48ca266d7c91b0b4e6e443e7aa2a6f5fab6a2`, `7bacf12621f12c9753c145338112f97bce742259`, `222b965564c559f553f6086b2b80266309140982`, `aeb53c717d9b515cdf2a4c3d5ef7c374acc6deee`, `7747f3f0e17e60e9e1d5cc8d622d2cea8271329c`, `81d6f1c36723e6e3b398978bd92b9c25fec467ac`, `f99384083fd96fb530c170eea332f89672d0fc3c`, `dae257779cda91b342324e42a4120d2805cb1e0a`, `44656a252c0aaf5c186221f283fbd18885bdb4f4`
- **UI/UX status:** PARTIAL_UI_UX. Existing Own order list now searches/filter/paginates through the server; assignment, priority, tags, notes, attachments and saved views remain separate queue operations.
- **Remaining work:** Add order assignment/priority/tags and operator notes; add saved queue views and bulk dry-run operations; add PII-masked export; add SLA aging/escalation; complete partial/split fulfilment only when policy is approved.
- **Blockers / approvals:** Search is restricted to canonical Own orders and does not include mixed/unclassified baskets. It searches recorded customer collection transaction references; no payment provider reference or unverified external data source is inferred.
- **Next single task:** Implement Own OMS order assignment, priority, tags and internal note timeline with maker/actor audit, optimistic concurrency and role-scoped actions. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 128. Own OMS assignment, priority, tags ও internal note timeline

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Blueprint Section 8.21–8.22, queue operations and internal collaboration.
- **Blueprint alignment:** Assignment, priority, tags, internal notes, timeline, actor/reason audit and optimistic concurrency.
- **Implemented in this batch:**
  - Added Own-only order operation state for assignee, priority, tags and optimistic version.
  - Added append-only internal note records and append-only operation event history; internal notes are not added to customer-facing order projections.
  - Added read RPC for operation state, notes and event history.
  - Added version-checked update RPC for assignment, priority and tags with mandatory reason and normalized/bounded tags.
  - Assignment currently supports assign-to-self and unassign only; assigning to another staff member is fail-closed until an authorized staff eligibility lookup contract is available.
  - Added append-only internal note RPC with order scope and note length limits.
  - Added Android domain/repository/controller integration and per-order loading/error/success state.
  - Own Orders cards now load operation state, assign/unassign self, change priority, edit queue tags and append internal notes; note/event timeline is shown in the card.
  - Registered assignment, priority, tags, internal notes and optimistic version actions in the Own Orders screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231380000_own_oms_assignment_priority_tags_notes.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `d3bf29be9089e470a13db8f10553d77f4b1e79af`, `124b2dd7aa115e801946b7402cd0c69237410a1b`, `bc57ebe3240a9b6efaa0a87215d816843ff78429`, `32b77bb8f3d4f9d7e1809baef88e2e11eacf8787`, `f110439b78a1037e9f7f3403e21952c689ce2a2d`, `c2be83c45e64453a3acefba55701f046316c9415`, `1cab7575244476cb8e6a59a3f5909631f8e7edaa`, `91e3e5ca4372ea8c38e97ef99d4722f7c9b5bdf5`, `780902c6c9ac3b8983ed7a088bccd83e5da78b2c`, `94ee1a775fae0b63228a2fe420f74a0088ae8f9d`, `964c662f1ba9dd5dc50057cfa0f118ef7f2e035a`
- **UI/UX status:** PARTIAL_UI_UX. Assignment to self, unassignment, priority, tags and immutable internal notes are connected. Multi-staff assignment and attachment handling remain separate.
- **Remaining work:** Authorized staff directory/eligibility lookup for multi-user assignment; order attachments and secure evidence; bulk assignment/confirmation/print dry-run; SLA aging/escalation; saved views; PII-masked export.
- **Blockers / approvals:** Multi-user assignment is intentionally restricted to self/unassign because no staff-eligibility query contract was confirmed. No customer-visible note/message path is exposed.
- **Next single task:** Implement Own OMS SLA aging and escalation: define explicit operator-supplied SLA target per order (no invented global duration), persist due timestamp and escalation state, provide due/overdue queue projections, and append immutable escalation events with permission-checked actions. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 129. Own OMS operator-defined SLA ও manual escalation

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Blueprint Section 8.22–8.24, SLA aging and escalation.
- **Blueprint alignment:** Due/overdue queue, explicit SLA target, escalation levels, reasoned resolution and immutable event timeline.
- **Implemented in this batch:**
  - Added per-order SLA target state with operator-supplied due timestamp, open/resolved status, escalation level, optimistic version and last reason.
  - Added append-only SLA event history for target set/reopen, manual escalation and resolution.
  - Added RPCs for reading, setting/updating, manually escalating and resolving/reopening an SLA target with permission and version checks.
  - Added due, upcoming and overdue queue projections with bounded pagination, assignee/priority/customer context and deterministic ordering.
  - No global SLA duration or automatic escalation schedule was invented; an operator must explicitly set the due timestamp and click manual escalation.
  - Added Android SLA models, repository methods and controller state/actions.
  - Own Orders now shows a due/overdue SLA queue, per-order SLA state, target editor, manual escalation, resolve/reopen actions and SLA event history.
  - SLA changes require operator reasons and preserve append-only audit.
  - Registered SLA target, due/overdue queue and escalation timeline in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231390000_own_oms_sla_escalation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `fad23ecdd5c18b0e5dbdf51ed33331b841aed26d`, `5d070ae56f55314c19757b641b1581089627d781`, `9fa7d772abebaa4f947082474b432b7d3a7879f1`, `a08c5d481b1890963f0bc2e7f3f76d77781312ef`, `fafaf8336e78f047de065a10262e784a45ad1bc2`, `5cb7b4eb4c359ff9053bb6d58343413b8683d68a`, `74d4d0431de4ddf63f891be2d83ea31674b9f3be`, `1fffd1a65689fb399d876665f14ff36d6ba2a867`, `c573017203c7cbea43dc8f80ea39bd70ec125f04`
- **UI/UX status:** PARTIAL_UI_UX. Due/upcoming/overdue/resolved queue and per-order target/escalation controls are connected. The due timestamp is entered as an ISO-8601 timestamp with explicit offset to avoid device-local timezone ambiguity.
- **Remaining work:** Add a staff directory for multi-user assignment, SLA policy presets only after approval, notification delivery/escalation recipients, attachments and bulk operations. No automatic escalation/notification is scheduled.
- **Blockers / approvals:** SLA due dates are operator-defined. Escalation is manual and permission-gated; no default hours or automatic notification recipients are assumed.
- **Next single task:** Implement Own OMS bulk operations with a dry-run preview and explicit per-row outcomes for assignment-to-self, priority, tags and safe lifecycle actions; keep stock consumption, payment and delivery transitions out of bulk actions unless separately approved. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 130. Own OMS bulk metadata operations with durable dry-run

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Blueprint Section 8.23, safe bulk operations.
- **Blueprint alignment:** Bulk operation dry-run, per-row validation/outcomes, explicit operator confirmation, actor/reason audit.
- **Implemented in this batch:**
  - Added creator-scoped durable bulk operation job and row tables with preview, eligible, blocked, applied and failed states.
  - Added preview RPC for up to 100 unique Own order IDs and safe metadata actions: assign to current operator, set priority, replace tags and add tags.
  - Preview captures expected operation version and before/after metadata state for each eligible row; missing orders are reported as blocked rows.
  - Added explicit apply RPC with optimistic concurrency checks. Each row is isolated; changed rows fail without overwriting newer operator changes.
  - Applied actions append a bulk update event to the order operation timeline and preserve job row outcomes.
  - Operator reason is required at dry-run time and carried into the event audit.
  - Added Android bulk operation job/row models, repository preview/apply integration and controller selection state.
  - Order cards now support multi-select (maximum 100); UI offers dry-run for assign-to-self, priority and tag replacement, displays per-row outcomes, and requires explicit apply confirmation.
  - Bulk actions intentionally exclude lifecycle transitions, stock reservation/consumption, payment and delivery changes.
  - Registered selection, dry-run, row outcomes and explicit apply in the Own Orders screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231400000_own_oms_bulk_operation_dry_run.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `ae794c73db3dbe206f2870f99e05b3d233babaa5`, `50bfc44bdc5ad52aae6f23acef2b5e30d175aa02`, `7458167084883babe6e700be1cbca3005e458997`, `dbac47ca6d13069d3ea0c1c2bd53bc888d398308`, `f4d598dac9ada2b3b29b54c411fe485048fcdccf`, `de619bb1fccd98e3bf65db122813e3c63632c0e8`, `4c04e80a54e201ed2b492a5cd4792cc7d64d8f46`, `f6f1adde3b24c60afa6a88b9307587f1c022125e`, `c2c2785f26b3fdbfc4ad03afded4268daef5f191`, `08ee6b6fcf7930490b32ce577f3f027deea2194d`, `ed31aa542bd8b4138debb91a37292f53a3311476`
- **UI/UX status:** PARTIAL_UI_UX. Multi-select, dry-run preview and explicit apply are connected for safe metadata actions; no high-impact stock/payment/delivery action is exposed.
- **Remaining work:** Add bulk action history browsing and downloadable per-row report; add bulk cancel before apply; add authorized multi-staff assignment after staff eligibility lookup; add order attachments and PII-masked export.
- **Blockers / approvals:** Assignment is still self-only. Bulk operations do not change order lifecycle, inventory, stock, payment or delivery. No hidden batch execution or background apply is introduced.
- **Next single task:** Implement secure Own OMS order attachments/evidence metadata and storage workflow with private object access, MIME/size allowlist, checksum, uploader audit, order timeline event and download authorization. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 131. Own OMS private evidence attachments and secure storage

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Blueprint Section 8.24, order attachments and evidence.
- **Blueprint alignment:** Private object storage, order-scoped access, MIME/size allowlist, checksum, uploader audit and secure download.
- **Implemented in this batch:**
  - Added private `own-order-evidence` storage bucket with 10 MB object limit and JPEG/PNG/PDF/plain-text allowlist.
  - Added order attachment metadata and append-only attachment event tables with uploader, file name, MIME, byte size, client-computed SHA-256, status and timestamps.
  - Storage upload policy requires order-management permission and a prepared pending attachment row for the exact Own order/object path.
  - Storage read policy requires authenticated order-management permission and available attachment metadata; no public object access is enabled.
  - Added prepare/complete/list/download-metadata/download-event RPCs. Completion checks that the object exists and validates stored size/MIME metadata where available.
  - Added authenticated binary upload/download through the existing Supabase REST gateway. The transport now preserves raw response bytes for secure file downloads while retaining text response compatibility.
  - Repository computes SHA-256 before upload and verifies downloaded size/checksum against immutable metadata before returning bytes.
  - Android file picker accepts only the allowlisted MIME types, reads uploads with a 10 MB bound and saves authorized downloads through the document provider.
  - Own Orders cards can list evidence, upload a new attachment and download through authenticated storage; upload adds an order operation timeline event.
  - Registered private evidence upload, authorized download and checksum audit in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231410000_own_oms_private_order_attachments.sql`
  - `app/src/main/java/com/mmbazaar/admin/core/auth/SupabaseAuthClient.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `dcb35eba613c7194916e6cbb7d3304f7fff011fc`, `738908c4d03d6abffa6d52f894a167b1fd6cf072`, `a29233e6f59b35884fcbffc73d71f2e2e7d070ff`, `3b89f3315e8439564f2e43ecc3d966bc0941956b`, `7d850035b1fb8c6d0c1013f69638442c4a746dc0`, `2d7b365b6f270964926e7e9cecb207c0b0d4b1c7`, `6352fd6f8493f670d4861338995ad20140b9d36f`, `eaf60a9bad1c3d36f169e50ba164f378d886baf6`, `281d94762ac43d2dbfa1cdccd8b78d55bdf91b17`, `830873c4af40d041baf60ab2bfb6185f5cdc218a`
- **UI/UX status:** PARTIAL_UI_UX. Operator can upload/list/download evidence from the order card. File access is private and checksum-verified; object deletion is not exposed.
- **Remaining work:** Add attachment event history detail and optional scanner integration; add attachment download audit to combined order export; add multi-staff assignment, saved queue views and PII-masked export. No automatic file purge or public link is created.
- **Blockers / approvals:** MIME allowlist is JPEG, PNG, PDF and plain text, maximum 10 MB. SHA-256 is computed client-side and checked again after download against the stored value; storage server-side scanning is not configured.
- **Next single task:** Implement PII-masked Own OMS export with role-scoped fields, explicit column selection, date/status filters and audit logging; keep customer phone/address and internal notes excluded by default and require an explicit permission path for any sensitive export. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 132. Own OMS PII-masked export and explicit sensitive-data grant

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Blueprint Section 8.24, governed order export.
- **Blueprint alignment:** Explicit column selection, date/status filters, PII masking, export reason and audit trail.
- **Implemented in this batch:**
  - Replaced client-side export of the currently loaded order page (which included customer phone/address) with a server-authorized export RPC.
  - Added explicit column selection and optional ISO-8601 from/to timestamps plus status filter.
  - Default export fields are non-PII: order ID, status, created time, total amount and item count; payment method is optional.
  - Customer name, phone and address are marked sensitive and require an explicit operator-level PII export grant stored in a private, non-API-accessible grant table.
  - Added append-only export audit with actor, selected columns, filters, PII inclusion, row count, reason and timestamp.
  - Export is limited to 1,000 rows and reports truncation; server enforces order-management permission, column allowlist and PII grant before returning data.
  - Internal notes and attachment contents are never included in this export.
  - Added repository/controller CSV generation from server-filtered rows and a UI dialog for column/date/status/reason selection.
  - CSV is saved through Android document provider instead of placing customer data in a share-intent text payload.
  - Registered PII masking, explicit grant and append-only export audit in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231420000_own_oms_pii_masked_export.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `49bdb9ca8c2773c8c470a0a2f994a5335156d74e`, `d41031eb835110a0a65840f8e7328f6052cc35e8`, `5c14dca7851470bbc1eb9ec60f33a5e0871ddbd4`, `add6019897bae9ab2debd78da223ef761a89dd99`, `1313fce4991b2245fb3aa29c6142b1a204b35b28`, `a48365edcb509a6838222082e1edddca4951af90`, `5f2fab8336e72acaaf3f58601b3f8f0b5d80632e`, `1ff9336e553e3c912af9ed126042d070cbab9aba`, `b5277ca556f0a284913c121d14e3be3b1884c218`
- **UI/UX status:** PARTIAL_UI_UX. Export requires explicit field selection and reason; sensitive fields remain unavailable unless the user has an explicit database-level PII grant.
- **Remaining work:** Add export audit history browsing and secure grant-management workflow for authorized privacy administrators; add search query filter to export; consider encrypted local temporary file handling for large exports.
- **Blockers / approvals:** No PII grant is created by this implementation. A trusted database administrator must explicitly insert or revoke the per-user grant; customer name/phone/address export fails closed without it.
- **Next single task:** Review remaining Own Business OMS backlog after export and evidence, then implement the next dependency-ready gap: saved queue views and operator-defined filter presets, preserving user scope and avoiding storage of sensitive search terms. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 133. Own OMS user-scoped saved queue views

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Blueprint Section 8.20–8.24, queue presets and operator workflow.
- **Blueprint alignment:** Saved views, server-side filters, user-scoped preferences and privacy-safe preset persistence.
- **Implemented in this batch:**
  - Added user-scoped saved queue view records with name, status, priority, SLA filter and assigned-to-me filter.
  - Saved view persistence intentionally excludes free-text search terms and customer PII.
  - Added authenticated list/save/delete RPCs; rows are scoped to the current operator and Own order permission.
  - Added expanded server-side order search/filter RPC supporting status, priority, assigned-to-me and due/upcoming/overdue/resolved SLA filters alongside ID/customer/phone/SKU/barcode/tracking/payment-reference search.
  - Added repository overload for expanded server-side filter pagination and typed saved-view model.
  - Controller now supports priority/SLA/assignment filters, saved-view loading, create/update, delete and apply.
  - Own Orders UI exposes priority and SLA filters, assigned-to-me toggle, save-current-view and per-user saved view apply/delete.
  - Registered saved views and advanced queue filters in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231430000_own_oms_saved_queue_views.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `582611e356befc0d193857ad95643df89f066d77`, `60b96ef6aa57a4a7abd7c9e1e7b3207cb77a78ab`, `7d9485014dda3a305140727cefdb9c0da93e1a6e`, `3d90e2fd71771b4133fbbdef83ea6584ad6344a8`, `a1d3118efc6a6aee759e0aa33f5ee34f641613fc`, `92ceca263581c1c9adf5865f9d8c8426a3992376`, `35613bd3e81fc6fa7d6dc9359ea8a0a9a6d09c70`
- **UI/UX status:** PARTIAL_UI_UX. Operators can save and apply status/priority/SLA/assignment presets; free-text search is not persisted to avoid accidentally storing customer identifiers.
- **Remaining work:** Add saved-view usage history and shareable team views only if policy approves; add priority/tag chips to compact order cards; add export search query support; add attachment and bulk audit export history.
- **Blockers / approvals:** Saved views are private to the creator. No team-shared presets or sensitive search-term persistence is enabled.
- **Next single task:** Continue Own Business OMS backlog with order bulk job history and export, then review the wider Own Business blueprint for remaining dependency-ready epics before entering Supplier scope. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 134. Own OMS bulk job history ও per-row audit export

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / bulk operation audit and traceability.
- **Blueprint alignment:** Durable bulk job history, explicit row outcomes, audit export and operator accountability.
- **Implemented in this batch:**
  - Added creator-scoped bulk operation history RPC, returning job action/status/counts and created/completed timestamps.
  - Added a secure job-detail retrieval path for historical per-row outcomes.
  - Added an audited bulk job outcome export RPC with immutable export event containing actor, job ID, row count and timestamp.
  - CSV report includes row number, order ID, status, reason, error and before/after metadata snapshots; no customer PII is included.
  - Added typed repository history listing and audit CSV generation.
  - Controller loads the latest 50 jobs, opens historical job detail and exports selected job outcomes.
  - Own Orders UI shows bulk job history with open-detail and CSV actions.
  - Registered bulk history browsing and audit export in the screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231440000_own_oms_bulk_operation_history_export.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `b89f1a0326c6f2a799838c1ac319eb0d23e417ce`, `52f4585af97e9f5e0131e9e83dfe4aeff59590eb`, `ce86448955fdc80cad3d4bda851586eb388c8771`, `f81d21069456fc4647399781ce42b56a1a5ad7d7`, `fe1f8d468c7017959d81838965419f7e024c5e60`, `8c8ccb90f8ea6b7ab0d68dbf5c2ab791121ec1c4`, `be65c95c4354486316948b6f79a534399e4116b6`, `ae3aaa1b8d64f11bb9db6654a5b235c3151663cb`
- **UI/UX status:** PARTIAL_UI_UX. Bulk job history can be opened and exported as a per-row audit CSV; exports are creator-scoped and do not include customer PII.
- **Remaining work:** Add bulk job cancellation before apply, richer row-level error drill-down and export retention policy. Saved queue views are private to each operator; team sharing is not enabled.
- **Blockers / approvals:** Bulk operation history and export are creator-scoped. No bulk operation job deletion or mutation is exposed.
- **Next single task:** Review remaining Own Business blueprint sections and the latest handoff, then continue the next dependency-ready Own Business feature epic before Supplier/Reseller scope. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 135. Own Finance statement dispute queue, assignment ও manual escalation

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Finance / Blueprint statement reconciliation and dispute governance.
- **Blueprint alignment:** Statement dispute/chargeback queue search, filters, pagination, assignment, priority, SLA target and escalation audit.
- **Implemented in this batch:**
  - Added a dedicated server-side statement dispute queue with query, status, dispute type, priority and SLA filters.
  - Queue search covers dispute subject/description/type, dispute ID, import ID, statement row ID and linked collection ID.
  - Added bounded offset pagination and total count with stable `opened_at DESC, dispute_id DESC` ordering.
  - Added separate workflow metadata for assignment, priority, operator-defined SLA due timestamp, escalation level and optimistic version; original dispute case records and status events remain immutable.
  - Assignment is restricted to assign-to-self until an authorized staff eligibility lookup exists.
  - Added permission-checked workflow update RPC for assignment, priority, SLA target and manual escalation; resolved/rejected cases cannot be changed through this workflow.
  - Added append-only workflow events with actor, reason and before/after snapshots.
  - Added workflow detail RPC for event timeline retrieval.
  - Android repository/domain/controller now expose queue pages and workflow snapshots/actions.
  - Statement Import UI now has dedicated dispute work queue filters, search, load-more, assignment, priority, SLA target and manual escalation controls, plus workflow event timeline.
  - Registered dispute queue, filters, pagination, self-assignment, SLA and escalation responsibilities in the Own Finance screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231450000_own_statement_dispute_queue_workflow.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `7a88112e8c521cdc44517bd01db26550593995f9`, `9ca650af50716297dc5e8e686aef4986019c9e4c`, `2529ebef2cf35e184d9bcbfc3541cd54519fa5e8`, `7e4270442899b75c978774fe6ba450a0aab774a4`, `2907989dd6d887a95e39c64c39465f7f9d7ca5b9`, `a08d18bf7f3c1b479a69e2c641bea124031512e3`, `4561a9eab319456e5a77a40fc6e283a1a712b46b`, `50fafc403c1a3642f609630a6fc9c19e4952a0dc`, `193735367dbb498bc867aa54b735ca9ca29bde12`, `b55b9c2c0513146397057dc629e7229ab3127dc6`
- **UI/UX status:** PARTIAL_UI_UX. Dispute queue and workflow controls are available from Statement Import; case status remains separate from settlement/payment mutation.
- **Remaining work:** Evidence manifest/export bundle, multi-staff assignment, notification delivery and saved dispute queue presets. No settlement reversal, collection mutation or automatic escalation is performed.
- **Blockers / approvals:** Assignment remains self-only. SLA due timestamps are operator-supplied; escalation is manual and requires a reason. Workflow actions do not change dispute case status or payment/settlement ledgers.
- **Next single task:** Implement a dispute evidence export manifest with case events, linked evidence metadata, SHA-256 references and workflow audit; keep raw private files behind existing signed URL/download authorization and record export actor/reason. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 136. Own statement dispute evidence manifest export

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Finance / dispute evidence governance.
- **Blueprint alignment:** Evidence export bundle, case history, linked evidence metadata, SHA-256 references and export audit.
- **Implemented in this batch:**
  - Added append-only dispute evidence manifest export audit with actor, dispute ID, evidence count, reason and timestamp.
  - Added permission-checked manifest RPC containing immutable dispute details, current status, case status events, workflow snapshot, workflow events and linked evidence metadata.
  - Manifest includes file name, MIME, byte size, SHA-256, evidence type, verification timestamp, uploader, status, archive timestamp and link audit metadata.
  - Raw private evidence files and storage object paths are not embedded; existing signed URL/download authorization remains the only raw-file access path.
  - Added Android repository/controller export flow and a case-level UI action requiring an operator reason.
  - Manifest is saved as JSON through Android document provider.
  - Registered audited evidence manifest export in the Own Finance screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231460000_own_statement_dispute_evidence_manifest.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `29330216f7f981b2eb5afc38ba08354479d7979d`, `cde56bd2946740cf5e1e2a7a5276d965c630d8da`, `fef3ddb5570eeab91f0c9345e45f5a0087f444bb`, `4616c9d30590b580fb214105cc9da8174341bc01`, `7d634959da85abe1da09ef0bfcd913017a8dd192`, `f51f044c7844ef0551644c46bc03dfbf4ee963ac`, `799dd5917180bb144177df43d11f33b9b3f57ac3`
- **UI/UX status:** PARTIAL_UI_UX. Dispute evidence manifest can be exported as JSON with audit; raw evidence files remain private and are not silently embedded.
- **Remaining work:** Add optional full ZIP bundle only if secure multi-object download and local encryption policy are approved; add dispute export history browsing; multi-staff assignment and notification delivery remain blocked on staff eligibility/notification policy.
- **Blockers / approvals:** Manifest exports metadata only. No public object URL, raw file attachment or automatic distribution is created.
- **Next single task:** Review remaining Own Business feature backlog and Master Blueprint sections for any unfinished P0/P1 work, then choose the next dependency-ready Own feature. Do not enter Supplier/Reseller scope until the Own Business gate is met. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 137. Own PIM variant SKU/barcode candidate search

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / PIM / duplicate identity investigation.
- **Blueprint alignment:** Variant SKU/barcode candidate search and merge-history visibility.
- **Implemented in this batch:**
  - Added category-scoped server-side variant identity search for active Own products by partial SKU or barcode.
  - Search requires 2–80 characters, limits results to 100 and returns product/variant IDs, title, brand, SKU, barcode, match type and matched value.
  - Added a read-only RPC; no uniqueness constraint is relaxed and no variant is mutated by candidate search.
  - Added typed variant identity candidate model, repository integration and controller loading/error state.
  - Own PIM now exposes a SKU/barcode search field and displays matching product/variant identity records alongside existing duplicate candidates and conflict diagnostics.
  - Existing merge preview remains the only path to a merge; variant-bearing source products continue to be blocked by the safe merge dependency guard.
  - Existing category-scoped merge history list remains visible and is refreshed with duplicate candidate loading.
  - Registered variant SKU/barcode candidate search in the PIM screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231470000_own_product_variant_identity_search.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPim.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `83baebeca176b4ee3f70e5f9a049c0f142581744`, `731c784d1b3e1b684f6377db23a86915dbd146a9`, `4083d77e2b65ad944fd72eaf9136289ea7d5a14f`, `373585e1dd36b31cb0138d805d788503ad91fea7`, `e8db68c4418a17c18dcc14d8409d5761afb0edb8`, `aee7483cf58643d8e1cd1af3edaadb1514ce0559`, `ad51323bfb84eecbb12b4bdec4388a1529003543`, `aa1cdf39e90a10ea80d19499730b4a5a771eebef`
- **UI/UX status:** PARTIAL_UI_UX. Variant identity search is read-only and category-scoped; merge remains preview-first and dependency-guarded.
- **Remaining work:** Merge-history pagination and export; candidate search can be expanded to exact identifier matching and barcode checksum validation. Variant merge remains intentionally blocked until a dedicated variant/stock/order history transfer policy is approved.
- **Blockers / approvals:** Existing global SKU/barcode uniqueness remains authoritative. This search does not merge variants or rewrite stock/order references.
- **Next single task:** Review Own Business inventory, delivery and payment backlogs for remaining dependency-ready P0/P1 items; implement only policy-approved transitions and avoid automatic stock/payment/delivery mutation. Do not enter Supplier/Reseller scope until the Own Business gate is met. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 138. Own OMS typed POD evidence attachment integration

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Delivery / Proof of Delivery.
- **Blueprint alignment:** Delivery attempt ledger, private evidence storage, order-scoped proof and delivered-state evidence requirement.
- **Implemented in this batch:**
  - Added typed `evidence_attachment_id` to delivery attempts and `delivery_proof_attachment_id` to shipment records, both referencing private Own order attachment metadata.
  - Added a dedicated delivery-attempt RPC that validates the evidence attachment is available and belongs to the same order before linking it.
  - Delivered outcome now requires an uploaded private order evidence attachment; free-text reference alone cannot confirm delivery.
  - Failed/recipient-unavailable/address-issue/refused/return-to-origin attempts retain existing non-delivered semantics and may continue to use a text reference or linked attachment.
  - Delivery attempt records remain immutable except for a one-time controlled evidence attachment linkage; all linkage is recorded in the shipment event ledger.
  - Shipment detail RPC now returns typed shipment/attempt evidence attachment IDs.
  - Repository sends the typed attachment reference and maps it into shipment/attempt models.
  - Order detail loads private evidence metadata, displays attachment IDs and lets the operator select one as POD evidence before recording a delivery attempt.
  - Registered typed POD evidence and order-scoped evidence linkage in the Own Orders screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231480000_own_order_delivery_typed_evidence_link.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `f2edcf26e60a6f3d5f6a4a63d6e9d2f0a7ed9ef0`, `fd6056971bb8327ac6a4f0728168c13c68141690`, `8fcd00719f0a231176d45f0d0d166d3dba6194b3`, `8c292a68a3f2edfc1ed8e23cef36cf2002291284`, `bf48fc77a86e62c3df3e5cb5c8c209164015e608`, `5c866e6519cc951c42f78e27bcb0724756500aed`
- **UI/UX status:** PARTIAL_UI_UX. Operators can select a private order evidence attachment as POD; delivery completion remains blocked without a valid order-scoped attachment.
- **Remaining work:** Add evidence thumbnail preview for image/PDF, attachment expiry/retention policy and courier-side POD capture. Multi-partial delivery and split fulfilment remain blocked until business policy is approved.
- **Blockers / approvals:** No automated courier callback, geolocation proof or biometric receiver confirmation is added. Existing shipment and order lifecycle version checks remain authoritative.
- **Next single task:** Review Own delivery, return, payment and inventory remaining gaps; implement the next policy-approved read-only or evidence-backed improvement. Do not invent partial/split fulfilment, payment reversal or stock movement rules. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 139. Own Inventory typed variant identity reference contract

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Inventory / Variant registry integration.
- **Blueprint alignment:** Typed Own Inventory-to-Own PIM variant reference contract before any stock-by-variant behavior.
- **Implemented in this batch:**
  - Added a permission-checked, read-only RPC returning active/inactive Own PIM variant identities for one Own inventory product.
  - Added typed domain reference with variant ID, product ID, SKU, barcode, option values, unit, active state, version and update timestamp.
  - Repository maps variant identity metadata from the dedicated RPC.
  - Inventory controller stores per-product variant reference state and loading/error status.
  - Own Inventory product cards can load and display SKU/barcode/option identities with an explicit note that stock remains product-level.
  - Existing stock adjustment, purchase cost, reservation and movement logic remain unchanged; no per-variant stock quantity or stock mutation was introduced.
  - Registered typed variant identity reference and product-level stock guard in the Own Inventory screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231490000_own_inventory_variant_reference_contract.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `bd1cd0fb394cdb1462643f2dc2c316d570ddc2e1`, `713ab99d0b985229e7a841a73b53d918fe030ceb`, `d731680df07d893aac751c1e6af65b890d615309`, `105023e57264a0bee2e910de9525e917e3d4bb46`, `675868ea7280c9ca588b84ce9970a696e5236dc7`, `b565c1f30a288e6363cf242e8f0ed4921a232d0c`, `dfe65a7df21657f782f3f19e7633ebe4b14149d9`
- **UI/UX status:** PARTIAL_UI_UX. Inventory cards expose variant identity references without implying variant-level stock or purchase cost.
- **Remaining work:** Stock-by-variant reservation/movement remains blocked until product/variant stock policy and order allocation rules are approved; add barcode checksum validation and inventory movement pagination export.
- **Blockers / approvals:** No stock-by-variant behavior, per-variant quantity, or variant-level cost is introduced. Existing product-level stock remains the only authoritative quantity.
- **Next single task:** Review the remaining Own inventory/delivery/payment backlog and implement a policy-safe read-only or reconciliation improvement. Keep COD, bank/mobile settlement and payment-provider callbacks separate until provider contracts and reconciliation policy are approved. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 140. Own Inventory audited movement history CSV export

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Inventory / movement history and reporting.
- **Blueprint alignment:** Inventory movement pagination/export and auditable operational reporting.
- **Implemented in this batch:**
  - Added a permission-checked server-side export RPC for Own inventory purchase and adjustment movements.
  - Export supports the current product/vendor/invoice/reason/product-ID search query and caps the result at 1,000 rows.
  - Added append-only export audit with actor, row count, reason and a digest of the search query; raw search text is not persisted in the audit table.
  - CSV includes movement identity, product, movement type, quantity, unit/total cost, stock before/after, vendor, invoice reference, reason and timestamp.
  - Repository builds CSV from server-filtered rows; controller enforces export reason and loading/error state.
  - Own Inventory UI now creates an audited CSV export through Android document provider instead of sharing only the currently loaded local page.
  - Registered audited movement export in the Own Inventory screen contract.
- **Changed/created files:**
  - `supabase/migrations/20261231500000_own_inventory_movement_export_audit.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `b0b5967ddaf025010855426abf5b1779ef7c2adb`, `ef911998b6d62dc30358d88c609a95e0e095ad8d`, `cc61a57d04e8f4fa011ed421bc40ab62ad0895bd`, `d66c3f25992f21ce35e8d3c1fc0c8ce811277107`, `f78e6bfb9d2752eef949e98e50ac3b8a3f59f36c`, `d48e25edc9482a0379873b6282cc0814df848e1b`, `1e3399c50c7b00cfd401a076df591f1155233360`
- **UI/UX status:** PARTIAL_UI_UX. Inventory movement export is server-side and reason-audited; CSV is saved locally rather than placed in a share-intent payload.
- **Remaining work:** Export truncation/next-page bundling beyond 1,000 rows, inventory movement filters by date/type and product-level stock reconciliation dashboard. Variant stock quantities remain intentionally absent.
- **Blockers / approvals:** No inventory stock mutation is performed by export. The product-level ledger remains authoritative; variant references remain identity-only.
- **Next single task:** Review Own delivery/payment reconciliation backlog for a read-only improvement that does not invent provider or settlement rules; then continue Own Business localization and remaining P1 UX gaps. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 141. Own Finance cash drawer manual cash-in / cash-out UI

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / physical cash drawer.
- **Blueprint alignment:** Manual cash-in/cash-out movement entry, daily close and physical cash separation.
- **Implemented in this batch:**
  - Exposed the existing permission-checked, idempotent cash movement controller action in the Own Finance UI.
  - Added separate Cash In and Cash Out controls.
  - Dialog validates a positive decimal amount and a 3–500 character reason before calling the controller.
  - UI explicitly states that only physical cash drawer movements are recorded; bank/mobile/card receipts are not added to physical cash.
  - Existing open-session, expected-cash, daily close and variance rules remain authoritative; no settlement or payment ledger mutation was added.
- **Changed/created files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit:** `6bcfb54b5cf5285543dd9f73aea23c18274cd3f5`
- **UI/UX status:** PARTIAL_UI_UX. Cash-in and cash-out forms are now accessible from the physical cash drawer section.
- **Remaining work:** Drawer assignment, supervisor variance approval, cash session export and COD remittance matching. These require role/approval policy and settlement allocation rules before mutation paths are added.
- **Blockers / approvals:** Cash movement still requires an open drawer and the existing backend idempotency/permission guard; no automatic bank/mobile/card/courier settlement is performed.
- **Next single task:** Review the Own delivery/payment backlog for a read-only reconciliation view or provider-neutral callback contract that does not post settlement automatically. Keep external provider callbacks and COD remittance posting blocked until provider credentials and reconciliation rules are available. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 142. Own OMS delivery exception search queue

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Delivery / exception handling.
- **Blueprint alignment:** Failed delivery attempt queue, return-to-origin visibility and operator follow-up.
- **Implemented in this batch:**
  - Added a read-only, permission-checked server-side delivery exception queue.
  - Queue includes latest non-delivered attempts and return-to-origin shipments; dispatched shipments without any attempt are excluded.
  - Supports query by order ID, carrier, tracking reference, shipment status and latest attempt note.
  - Supports outcome filters for failed, recipient unavailable, address issue, refused and return-to-origin.
  - Adds stable pagination and total count; queue returns latest outcome, attempt number, last attempt timestamp and linked POD attachment ID.
  - Repository/domain/controller support exception page retrieval and pagination.
  - Own Orders UI now shows delivery exception queue with search, outcome filter, load-more and navigation to the relevant order detail.
  - Registered delivery exception search and pagination in the Own Orders screen contract.
  - Queue is read-only; it does not retry delivery, change order status or mutate shipment state.
- **Changed/created files:**
  - `supabase/migrations/20261231510000_own_delivery_exception_queue.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `4986c567d4602d9e5cd45372c46ceb24b2398537`, `b73e5e9a8f53920c932356a68a1aec4a9fa0d3de`, `510830472571700be11a59a3b4e57a5d9e791a0c`, `c62bd004c862b54d6908e8be8295093eb504efc8`, `d740c1cb230f953995a4815c91cff112cd1d16ee`, `25393529597b4cc4ce9b02cabff1fce6e0550b4b`, `031aecfe2db5c353021720e9813f6823cf291943`, `2f9aff9911f84a611a20eaf26f683300a24cb4d6`
- **UI/UX status:** PARTIAL_UI_UX. Operators can locate failed delivery attempts and open the order detail for evidence review; retry/return workflows remain separate.
- **Remaining work:** Courier callback adapter and automatic event ingestion require provider contracts/signature credentials; retry scheduling and multi-attempt assignment remain future policy work.
- **Blockers / approvals:** No external courier callback or automatic status transition is enabled. Manual operator confirmation remains required.
- **Next single task:** Review Own payment/settlement and localization backlogs. Implement a provider-neutral read-only reconciliation improvement where data is already available; keep callback ingestion and automatic settlement blocked until provider credentials and business rules are approved. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 143. Own Finance statement import idempotency survives process death

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / statement import retry safety.
- **Blueprint alignment:** Retry-safe statement import request ID and payload fingerprint persistence.
- **Implemented in this batch:**
  - Added a small domain retry-store contract for pending statement import request ID and payload fingerprint.
  - Added an Android SharedPreferences adapter that persists only the request ID and SHA-256 payload fingerprint; it never stores raw statement rows, account metadata, filenames or PII.
  - Controller computes a stable payload fingerprint from source SHA-256, settlement channel, provider, account reference, filename and MIME type.
  - Identical retry payloads reuse the persisted request ID across process recreation; changed payload metadata generates a new request ID.
  - Pending request identity is stored before the network call and cleared only after a successful/idempotent import response; failures preserve it for safe retry.
  - The same source file with changed provider/account/channel metadata does not reuse an old request ID.
  - Activity injects the app-private retry store into Own Finance controller.
- **Changed/created files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SharedPreferencesOwnStatementImportRetryStore.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `8a506fb7b7eabc1e454ce8bffeb6b17b39306b04`, `6aa39d1c4169cdc5dc4f625e03d6bfb06b5f4627`, `6bed64361ea43f9c6f0b13cafbf524d979e61ee3`, `09f2e696bbf10556b8f550c55d07c55fdb6b1b44`, `82be09d76b83445e9f25cbca775cf370e467af37`
- **UI/UX status:** PARTIAL_UI_UX. Retry uses the same file and metadata after process recreation; no raw statement data is persisted locally.
- **Remaining work:** Retry affordance could surface the stored pending request state more clearly; process-death restoration of partially selected settlement allocations is not implemented.
- **Blockers / approvals:** The operator must reselect the same CSV and re-enter the same provider/account/channel metadata after process death. Only the idempotency identity is persisted.
- **Next single task:** Review remaining Own Business P0/P1 backlog and Master Blueprint acceptance criteria. Prioritize policy-safe read-only or evidence-backed improvements; external payment/courier callbacks and automatic settlement remain blocked by provider credentials/contracts. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 144. Own Finance statement post-settlement allocation projection

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P0 — Own Business / Finance / statement reconciliation.
- **Blueprint alignment:** Statement row review, explicit settlement allocation and post-settlement reconciliation visibility.
- **Implemented in this batch:**
  - Updated the finance-only statement import detail projection while preserving the existing collision-resolution/canonical-row logic.
  - Candidate collection remaining amount is now dynamically recalculated from actual collection amount minus immutable settlement item allocations.
  - Each candidate row now includes total settlement allocated amount, current remaining amount, settlement status (unsettled, partially settled, settled, or not applicable) and settlement batch IDs.
  - Repository/domain mapping exposes the new settlement projection fields.
  - Statement review UI displays settlement allocation status and batch IDs beside each candidate.
  - Fully settled or zero-remaining candidates are no longer offered for a new allocation selection; partial balances remain selectable only up to the live remaining amount.
  - No source statement row or settlement item is mutated by the projection; the existing explicit settlement RPC remains authoritative.
- **Changed/created files:**
  - `supabase/migrations/20261231520000_own_statement_post_settlement_projection.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `fbbcc4df79064872fbc9529e8c2a7dbf456490aa`, `8bec9290a8fbc482d52f13f88cee89f33a415069`, `6cba213aa8bf2021458877577989ef8458887b02`, `aa7c2103270ce84c30092b924d59bb030f6092d2`
- **UI/UX status:** PARTIAL_UI_UX. Statement review now reflects actual allocations and blocks fully settled candidates from being selected again.
- **Remaining work:** Statement source evidence storage and raw file retention policy; explicit import retry affordance; multi-provider parser schemas; statement export history; reversal and settlement dispute compensation remain.
- **Blockers / approvals:** No bank/mobile provider callback or fee schedule is inferred. A candidate row is not a settlement; only immutable actual settlement allocations affect this projection.
- **Next single task:** Continue Own Business P0/P1 work by adding statement import source-file evidence storage with private bucket, checksum, metadata and audit, while keeping CSV parser output and source rows immutable. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 145. Own Finance statement import retry affordance and handoff correction

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / import recovery UX.
- **Blueprint alignment:** Retry-safe statement import after uncertain network outcome and process recreation.
- **Implemented in this batch:**
  - Added visible same-file retry control when a pending idempotent import request exists.
  - The retry action reopens the CSV picker; operator must reselect the same file and preserve provider/account/channel metadata so the stored payload fingerprint matches.
  - Controller exposes retry availability after process recreation and after a failed/uncertain import; clears the state only after successful/idempotent response.
  - No raw CSV bytes or statement rows are persisted locally.
  - **Handoff correction:** Private statement evidence storage, checksum metadata, authorized access and retention policy were already implemented in the earlier statement evidence batches (see progress sections 52–54). The next agent must not create a duplicate source-evidence bucket/table; continue from the existing evidence subsystem.
- **Changed/created files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit:** `5efc60bae5bae2f8ee754a6d27727b2bbb9e5579`
- **UI/UX status:** PARTIAL_UI_UX. Retry is explicit and reuses durable idempotency identity without local source-file persistence.
- **Remaining work:** Import source evidence metadata should be surfaced in the import detail/history UI; export history browsing and reversal compensation remain.
- **Blockers / approvals:** Retry requires same source bytes and same import metadata. Changed provider/account/channel values intentionally produce a new request ID and remain subject to server-side duplicate-file protection.
- **Next single task:** Surface the already-existing private source-evidence metadata in statement import detail/history and add an authorized download action; do not duplicate storage or retention infrastructure. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 146. Own Business নতুন UI copy-এর resource-backed English/Bengali localization

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Localization / UI consistency.
- **Blueprint alignment:** Resource-backed English/Bengali strings for Own Product, Inventory, Finance, Orders and POD evidence flows.
- **Implemented in this batch:**
  - Added matching English and Bengali resource keys for newly introduced variant identity search, inventory variant references and audited export controls.
  - Added matching English/Bengali resource keys for cash-in/cash-out, statement import retry, delivery exception queue and POD evidence selection.
  - Updated Own Inventory and Own PIM to render new labels/status/error text through Android resources.
  - Updated Own Finance cash movement controls and statement retry affordance to use localized resources.
  - Updated Own Orders delivery exception queue and Own Order Detail POD evidence labels/details to use localized resources.
  - No business logic, backend permission or ledger behavior changed in this localization batch.
- **Changed/created files:**
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `ecd75c02e7a7cf178570818b0b710bac4fc08c18`, `62a113aa90ee246b14f6af6f51e5fc17733384a8`, `a0334e88df34eaabbec4223ff7ac61d03db25d2b`, `57d7671cbceb54ece0a1ccb968fac01c7986ca8f`, `8ea9a55aac75ea2ccfe248abfe4d2b6e5b5e8fef`, `f1a50e58c07df8dd27e747acb0c3eb75cea151e5`, `ee1c32763063a7d9ebd86fe47415a601b342ed0a`, `da2d7fcee42108fa06fc4b152665f8a13618c4c0`, `3201a92c0b959c19c53f5255d78d4b8249c5cc2a`, `ebf1e57e9783d8214796acb0b3b0317ae7a72cf7`, `d1ddaedefac822c1aa8ff506cbcf176cc9ae848a`, `7808a787a9b0a674eaafc482e83a9efaa4a5eaae`, `71746da9732aaf50fde7e150e4feab667c1f48c7`, `60dabb42ddff696c3d2413049a2d073cc406d152`
- **UI/UX status:** PARTIAL_UI_UX. Newly introduced Own Business controls use matching resource-backed English/Bengali copy; legacy Purchase/Order/Finance screens still contain untranslated strings.
- **Remaining work:** Complete full Own Purchase/Order/Finance localization, migrate validation/error messages to typed resource IDs, and verify plural/format placeholders only when the user authorizes verification.
- **Blockers / approvals:** No build/resource merge/lint/verification was performed. Resource additions are code-written only.
- **Next single task:** Continue Own Business localization through the remaining Purchase/Order screens, then migrate Finance error/notice messages; do not enter Supplier/Reseller scope until the Own P0/P1 acceptance gate is met. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.


## 147. Own Order Intake screen localization

- **Updated at:** 2026-12-31 17:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Orders / localization.
- **Blueprint alignment:** Resource-backed bilingual Own order intake and explicit server-side price snapshot messaging.
- **Implemented in this batch:**
  - Added English and Bengali resources for the Own Order Intake header, description, customer fields, product selection, payment instruction, preview subtotal, submit/cancel and state messages.
  - Updated the intake view to use resource-backed labels, hints, loading/error/empty copy and line/result formats.
  - Preserved machine payment method values and server-side canonical price calculation; only presentation copy changed.
- **Changed/created files:**
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderIntakeView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commits:** `53f91aec71662e64dbf9452519514a43f5e3f818`, `d1e0c91f92ae6adbaab4dc5374372dab61c62d9e`, `471a64dbbb72e82f13ec58c5ca2f359e898c4705`, `1759fa907672f318c35e5095007c31be2d807c55`, `346d3381d6a00d7cedc49e86437cced5b958bf87`
- **UI/UX status:** PARTIAL_UI_UX. Order intake copy is now resource-backed in English/Bengali; payment method codes remain unchanged for backend compatibility.
- **Remaining work:** Own Orders list and Order Detail still contain legacy hardcoded copy; finish those screens and then complete Finance error/notice localization.
- **Blockers / approvals:** No build/resource merge/verification was performed.
- **Next single task:** Localize Own Order Detail lifecycle, picking/packing, shipment/POD, return, collection/refund and stock reservation dialogs with matching English/Bengali resources. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed. Status remains CODE_WRITTEN_NOT_TESTED.

 
## 148. Own Order Detail lifecycle and operational UI localization
 
- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Orders / Order Detail localization.
- **Blueprint alignment:** Own order lifecycle, fulfilment, shipment, stock recovery, returns, refund and collection detail with bilingual resource-backed UI copy.
- **Implemented in this batch:**
  - Replaced hardcoded section headings across customer/delivery, immutable item snapshot, finance summary, cancellation recovery, lifecycle, fulfilment, shipment, stock recovery, returns/refunds, reconciliation and operations with Android string resources.
  - Migrated common dialog actions (cancel, back, save, confirm, OK) and reservation/consumption/return/QC/collection/stock receipt/cancellation/delivery attempt/dispatch actions to resource-backed copy.
  - Migrated shipment assignment titles and key operational form hints to matching English/Bengali resources.
  - Preserved machine-readable status, payment-channel and QC condition values, lifecycle transitions, repository calls, financial behavior and server authorization boundaries.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHA:** pending
- **UI/UX status:** PARTIAL_UI_UX. Core detail sections and primary operational dialog copy are resource-backed; remaining inline field labels, validation messages and dynamic event text still need localization.
- **Remaining work:** Finish Own Orders list/detail localization, then complete Own Finance error/notice and Purchase screen localization. Existing English/Bengali resource files remain the canonical presentation source.
- **Blockers / approvals:** None. No business or financial policy changed.
- **Next single task:** Continue Own Business localization by converting remaining Own Order Detail inline labels, lifecycle/stock/shipment/return/collection row labels and dynamic dialog copy to English/Bengali resources. Do not enter Supplier or Reseller scope before Own P0/P1 acceptance criteria are met. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

 
## 149. Own Order Detail operational row-label localization
 
- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Orders / Order Detail localization.
- **Implemented in this batch:**
  - Migrated customer/contact/address/timestamps and item price labels to Android resources.
  - Migrated stock reservation, availability, shipment, dispatch evidence, delivery attempt, return receiving and inventory adjustment row labels.
  - Migrated collection/refund reconciliation labels, including the explicit non-calculation note for outstanding due; no settlement formula was introduced.
  - Added matching English and Bengali resource entries.
  - Preserved machine codes, data mapping, ledger calculations and server-side action boundaries.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHA:** pending
- **UI/UX status:** PARTIAL_UI_UX. Primary sections, actions and many detail row labels are resource-backed; inline dialogs, dynamic status/event labels and remaining hardcoded copy are still pending.
- **Remaining work:** Finish remaining Own Order Detail dialog field labels/validation and Own Orders list localization, then Finance and Purchase localization.
- **Blockers / approvals:** None. No business/financial policy changed.
- **Next single task:** Continue Own Order Detail localization by migrating remaining inline dialog labels, dynamic event strings and recovery/return quantity formats to English/Bengali resources. Do not enter Supplier or Reseller scope before Own P0/P1 acceptance criteria are met. Do not run build/test/check/audit/verification.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 150. Own Order Detail inline dialog, event and quantity-format localization

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Orders / Order Detail localization.
- **Blueprint alignment:** Own order lifecycle, stock reservation/recovery, fulfilment, shipment, customer return, collection/refund and POD detail presentation.
- **Implemented in this batch:**
  - Completed bilingual resource-backed section headings and primary detail-row labels for customer/delivery, immutable item snapshot, pricing summary, cancellation, lifecycle, stock reservation, fulfilment, shipment, delivery attempts, stock recovery, returns, collection and refund reconciliation.
  - Migrated inline operational dialog titles, common actions, validation hints, reservation release, return/QC, actual collection/refund, stock receiving, cancellation, delivery attempt, shipment assignment, dispatch, picking and packing copy to English/Bengali resources.
  - Migrated dynamic event actor/reason suffixes, attachment metadata, quantity summaries, recovery action labels and lifecycle event formatting.
  - Corrected the attachment detail presentation to use the actual attachment metadata values through a localized format resource rather than rendering escaped interpolation text.
  - Preserved machine-readable order/shipment status, payment channel, carrier type, QC condition and source identifiers; no domain transition, ledger calculation, stock mutation, authorization or repository behavior changed.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** `5de4266083f5b365ed91ab7dc13fe43870228a98`, `d0e0fb77748a7488826d3b12a43a2790de67c029`, `17be1817427ef6b9b36fbba5fde000931153e799`, `81ea43b07f766d7b958a15c96b5eca972aca607c`, `38416392df6aa36cd779662a0eca65abe7ba9f3b`, `904ea6ab6c43ec3968c2ae429719d967cd02b739`, `e543b5c30e88e2f16520311d7118cec8149e3011`, `4077a1c16875f66fcbcbc3ad2ff92c15f4ec17ea`, `7cdd0af9a52bc33cf6a7be4353a842d57922fc58`.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. The Order Detail presentation's static and dynamic operational copy is now resource-backed for English/Bengali; machine state codes remain intact for backend compatibility.
- **Remaining work:** Own Orders list still needs complete localization of filter labels, saved views, SLA/priority controls, bulk operation dialogs, export options, attachment controls and delivery-exception presentation. Own Finance error/notice localization and remaining Own Purchase localization are also pending.
- **Blockers / approvals:** None. No business or financial policy changed. No build, resource merge, test or verification was performed.
- **Next single task:** Localize the remaining Own Orders list screen end-to-end, including filters, saved views, SLA/priority, bulk actions, export and delivery-exception UI; keep all backend machine values unchanged and do not enter Supplier/Reseller scope before the Own completion gate.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 151. Own Orders list filter, bulk operations, SLA, export and queue localization

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Orders / Own Orders list localization.
- **Blueprint alignment:** Own order queue, saved views, assignment/priority, SLA, bulk operations, order lifecycle, stock snapshot, evidence, delivery exception and audited export presentation.
- **Implemented in this batch:**
  - Added matching English/Bengali resources for Own Orders list headings, search, filters, saved queue views, SLA controls, bulk operation actions/history, order cards, evidence controls, order lifecycle, stock timeline and audited CSV export.
  - Added localized display-label mapping for canonical order statuses, priorities, SLA filters/statuses and delivery exception outcomes. Backend action payloads continue to receive the original machine values.
  - Delivery exception outcome spinner now displays localized labels while preserving its underlying outcome code when requesting the queue.
  - Localized bulk preview/history status/action labels, row summaries, SLA queue summaries, order lifecycle events and stock reservation timeline presentation.
  - Localized status transition, reservation release, stock deduction, SLA target/escalation/resolution, internal order operation and export dialogs.
  - Kept explicit PII export checkbox opt-in and existing server-side permission/authorization behavior unchanged.
  - Corrected escaped interpolation in delivery exception details by switching to localized format resources with actual attachment/attempt values.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** `1dc05f375b09769c1a8d0ffc5284e64459cdd3a5`, `0a2a01df624ed4ebc19e6fd3c86e9a340d3751c3`, `6861d3f8e216e7ea53ef313f2c1e4d386169dc72`, `6c73f7a15556e09c9aaf8ab475b3aa5998e4ee8b`, `d38bca60a2e9bc6c8bc1b1cd4c2f9f072c6ad60b`, `f00fd2b3b60592fb9ca46817af4a88c42b05822d`, `b8a263a6b2bef05c376a408805af73cf0947a0d8`, `daa91dc5af40eac44d9af87344250a6cc1732d54`, `6c9bd98110edd6afddb82d30cf0a3ce006b45882`, `86c0486c7d9f730f1f0df0b5ffebe90ec3f0f7b1`, `0fd71dfde8425af7616cf322f47d573045368ccf`, `e254a031742cd536310d71f91be2dbf91f9f8166`, `04090f9c98babaadb036f1ad79b0f7f508349371`, `c11dbe93b64c085bd0cd8316ac1db09cf270250d`, `a73b315a906b362c46cc07d275210a92d1c99402`, `299f97aeacaeb174c93a660543fef8dec0a47bb3`, `1743d048995d2191d8de2b0bf8a9a55c57727439`, `239693aa703b17a87b59aa2f6925f65075b21d7c`.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Core Own Orders queue and operational controls now use English/Bengali resources. Backend machine values and CSV column identifiers remain stable.
- **Remaining work:** Complete Own Finance validation/error/notice localization and Own Purchase screen localization. Continue reviewing remaining Own feature UI states and Blueprint retrofit gaps before considering the Own completion gate. Do not enter Supplier or Reseller scope.
- **Blockers / approvals:** None. No order, inventory, SLA, finance, PII or export business policy was changed.
- **Next single task:** Localize Own Finance error, validation and notice messages end-to-end, including statement import, settlement, cash movement, expense and reconciliation dialogs; preserve all ledger and idempotency behavior.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 152. Own Finance এবং Bank/Wallet Statement Import bilingual operational localization

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Collections / Settlement / Cash Drawer / Statement Import & Reconciliation.
- **Blueprint alignment:** Own-only finance ledger separation, actual customer collection, supplier payable, cash drawer, COD/bank/wallet settlement, delivery expense, immutable statement import, collision review, evidence retention and dispute/chargeback workflow.
- **Implemented in this batch:**
  - Added English/Bengali resources across Own Finance dashboard, expense ledger, customer collections, supplier payables, actual delivery expenses, cash drawer and settlement reconciliation.
  - Localized Finance summary, loading/saving/unknown-outcome notices, empty states, collection and settlement summaries, supplier payable details, cash drawer reconciliation labels and all primary operation buttons.
  - Localized cash-in/cash-out, drawer open/close, supplier payable payment, actual customer collection, delivery expense and business expense dialog fields, confirmation copy and validation messages.
  - Localized settlement allocation labels and payment channel selector labels. Spinner selections map back to original machine channel identifiers before repository calls.
  - Reworked cash drawer summary formatting to use resource-backed labels and actual values; removed the duplicate legacy cash-movement dialog implementation while retaining the resource-backed dialog and its existing action flow.
  - Added bilingual resources for statement import, provider/account selection, CSV metadata, import row review, allocation candidates, settlement batch review and import history.
  - Localized statement duplicate-reference collision review/reversal, evidence upload/SHA-256, evidence acceptance/rejection/archive/restore, retention policy and statement dispute/chargeback queue and detail dialogs.
  - Localized dispute status/type/priority/SLA filters and evidence types while preserving the original machine values in queue requests and workflow actions.
  - Localized import/dispute/retention/evidence status notices, reason validation, settlement allocation validation and workflow history.
  - Corrected escaped dynamic interpolation in statement dispute queue metadata so the displayed subject, status, SLA, assignment and workflow values render as actual data.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** `9167e89ecca6ad4dccca09c2a57e916760b34eec`, `02898fbc0ed3bfdc722c55a0f09b449f0ac9fd69`, `2cfbe45cb6a5803422b1bebcacc28bd8e6316726`, `6a067ee6c7c003936b178c39ca42b9f63685ad55`, `feff422c34a649c0025667da96f41cc7870fdc1c`, `f1223d63dad39aed5aa35b5fe8435092dfe06fd0`, `686a1ecf0f1f0f34d66dc0a129919a692cbc0d1b`, `8e21de60792b51ec82e43ed2bf1516b3bbd600cf`, `b879464c11061cb4eda7929c5b767a2e495785c3`, `11367e1b6bebd9d312c1117c7e33fca3e06e677a`, `3cd3c331c4442d8075facb902b3e1e7d1736f4a9`, `b1cde71ca57e220a24cb03d31f0da522c0ad67b4`, `d6e74fda03edf0ca308407bd1b7f447423aa704c`, `e707f04fc9cd39ad2d2e26ce89c6036b876469bd`, `ff762a386df168bac84dc02934325ba0f06509e0`, `9c6e8bbd74eaa9ecb669d4ccb88b275ea67fc34e`, `2af5e511daad1683ef327252be9ea82bf821b92a`, `0a5d71a92a1a472772c22899d9636fd2f43c441b`, `c16dedc9c996afb763e5633bd1ce0e36b4ca7ac2`, `065db8e6e18dc1523cdfe14cf96788ba618bbf0f`.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Own Finance and Statement Import operational copy is resource-backed for English/Bengali; payment channel, dispute type/status, priority, SLA and evidence type selectors retain stable machine values for backend calls.
- **Remaining work:** Own Purchase and remaining Own feature localization/Blueprint gaps remain. Continue Own-only scope until its completion gate. Finance/statement resources and Android code have not been built or compiled.
- **Blockers / approvals:** None. No finance policy, settlement calculation, cash drawer arithmetic, ledger write, statement matching, dispute transition, evidence retention or PII rule was changed.
- **Next single task:** Implement the remaining Own Purchase bilingual localization batch, covering purchase order list/detail, supplier invoice and payable status, goods receiving, QC, purchase return, payment allocation, validation/error/notice dialogs and all operational controls; preserve the Own-only ledger boundary.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 153. Own Purchase Ledger এবং Procurement Control Center bilingual implementation

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Purchase / Procurement / Supplier Invoice / Goods Receiving / Inspection.
- **Blueprint alignment:** Own-only procurement workflow, vendor registry, purchase requisition, RFQ/quotation, purchase order, GRN, quality inspection, supplier invoice three-way match and payable visibility.
- **Implemented in this batch:**
  - Added English/Bengali resource-backed copy for the Own Purchase Ledger, product purchase entry, search, history, CSV share, loading, empty and outcome-unknown states.
  - Localized purchase quantity/unit cost/vendor/invoice/note input hints and purchase dialog title/actions.
  - Added bilingual Procurement Control Center overview, vendor list, requisition, RFQ, quotation, PO, GRN, inspection, supplier invoice and payable summary labels.
  - Localized vendor registration, requisition creation, RFQ vendor selection, goods receipt, quotation, invoice registration, inspection and invoice review dialogs and their field hints/actions.
  - Added localized display mapping for procurement statuses while preserving original status values for business conditions and repository actions.
  - Added Own Purchase and Procurement controller fallback/validation/success message localization at the presentation boundary; unknown backend error messages remain visible without being fabricated or rewritten.
  - Kept Own Purchase, Own Procurement and Own Finance scope boundaries unchanged.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnPurchaseView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnPurchaseController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** `b4cd062b43c137a10ff03dce8504118108b0765d`, `d2193c71594bfff12efbd76b47447a26642f6d16`, `cd469d136e46679eb3ba38d0ecf5dc8ae68d4a1a`, `cd46dd2efa59d4f8c0b293d2d2756d2e2024ca11`, `1cc00d80f7976ea1e91bb60453a03afdcd463e38`, `0ae32006605fcf27bd8cb6e963eca1d903e00dc1`, `99af314c57755feb9dee9b5cdebd819b0e35c07e`, `09917a1462f91d7f91e20053308f86eb6d735e86`, `2fa8175495ec799c1a554e809cbe8738101e687a`, `e679200247ac5a5ed6a4f9fa148f11568d4c7e6a`, `b7e62941ada4dc270d9c18dd553bb8a79b95faee`, `76f5b1fa00acbdcad9d7c3b8bdecbe107e2a34f3`, `cedb37994d417c30634c05f681a9590f06d67385`, `cf673aa2ab66c36bb60869063a3bc97d1374d3f5`.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Own Purchase and Procurement Control Center copy uses English/Bengali resources, with status codes preserved for backend workflow.
- **Remaining work:** Continue Own-only Blueprint completion and remaining screens. Supplier/Reseller work must remain blocked until Own Business completion gate.
- **Blockers / approvals:** None. No procurement, supplier payable, invoice matching, inventory receipt, QC or purchase ledger business logic was intentionally changed.
- **Next single task:** Continue Own Business remaining implementation by inspecting the handoff's outstanding Own feature list and completing the next unimplemented high-value workflow, not repeating the localization already completed in Sections 148–153.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 154. Own Business Profile Settings — secure backend, versioned audit and full-page editor

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Settings / Business Profile.
- **Blueprint alignment:** Master Blueprint Sections 23.1 and 38.4 — business identity, profile/contact settings, typed settings registry, full-page detail/edit experience and immutable change history.
- **Implemented in this batch:**
  - Added a dedicated private Own Business profile settings table; no generic key-value store was introduced. Existing scoped language/timezone/theme preferences remain in their separate contract.
  - Added profile fields for display name, legal business name, support email, support phone, business address and HTTPS website URL with database constraints.
  - Added immutable profile change events, actor/reason history, optimistic version checking and request-ID idempotency.
  - Added owner/permission-checked admin_get_own_business_profile_settings and admin_upsert_own_business_profile_settings RPCs. Direct authenticated table access is revoked; writes go through the server-side permission boundary.
  - Added Own Business profile domain models, repository contract, Supabase repository adapter and coroutine state controller.
  - Registered the Own profile category as available in the Settings Category Registry with typed definitions for all six fields and bilingual category/definition/validation resources.
  - Wired the profile repository into the application composition root and added the full-page editor to the existing Own Settings Control Center.
  - Added validation for display name, email, phone, address, HTTPS URL and mandatory change reason; the backend repeats all critical validation.
  - Added profile version display and immutable history showing actor, reason and field-level changes.
  - Added optimistic-conflict messaging and preserved unsaved form draft values when a save request fails. Successful profile writes remain successful even if the subsequent history refresh is unavailable.
  - Profile scope is strictly Own Business; Parent brand presence and Supplier/Reseller profiles are not mutated.
- **Changed files:**
  - supabase/migrations/20261231530000_own_business_profile_settings.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/settings/domain/OwnBusinessProfileSettings.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/settings/data/SupabaseOwnBusinessProfileSettingsRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/settings/presentation/OwnBusinessProfileSettingsController.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryLocalizer.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 19d2ecc6c01579965417d1f7261cc8ebc578aff0, fe5a464a09b54c0133f1961539809c7c0ef4524d, ae2021d9db6183bfec38d2ef48f6ee30bcb37468, ff886d97b4666379ac27dcab818029c5d5a00e1c, 5be16eac7215a6ecdf32b02b163caf355fca78bb, fb8f5e727e41af6c922217c3f0e13f43eb759d46, e21ce9bef0f62400c999d054c3d930a045ab3c53, 36dec614db950892182f3c55386da16c60e5f22a, ecf027b46c68c8c98273a75c1cc9dd21e87877b8, df9759afd69e4a1acf52529a2f49e516f4eb0530, b0dbbd9133bfe0334e77b80081d1c4959761ec66, 3e3f7a398d2c40e7ff352491ad28bb76a6200476, 4053104022138608675d6e188420dc1311113dad, 1a1dc1191bc6f392672be840dbf92741fc6004ef, 0339e650a3811c44eaef501a0af47aa6e57650f9, bb9ec0597cf296afad9be0fd9c53df36577f8f16, c73e72dcc10874398d90fd7997699d020ae92dfb, 2c9a137828b5d9fb042dc9cbb3d26a96650c4099, 8260b393b1feca27a22c1ceaa29b05ea9b70bfa2, 79f9fdd8c15d7dd81ce04a772fd536df287def4a.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Own profile category is available in the existing Settings Control Center; profile editing and audit history are presented within the full-page category detail.
- **Blockers / approvals:** No blocker for Own profile identity/contact fields. Locale/timezone/theme remain in the existing preference subsystem. No currency, tax, payment provider, warehouse valuation or approval policy was inferred or modified.
- **Next single task:** Implement the next Own Business Settings category that has a policy-safe data contract, beginning with Own Product & Catalogue operational settings; keep SKU generation/uniqueness policy marked unavailable until an explicit business rule is approved.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 155. Own Product & Catalogue Settings category and PIM navigation integration

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Settings / Product & Catalogue.
- **Blueprint alignment:** Master Blueprint Sections 23.2 and 38.4 — product catalogue configuration, category attribute templates, media validation, SKU policy and bulk edit guardrails.
- **Implemented in this batch:**
  - Registered Own Product & Catalogue as an available typed Settings category.
  - Connected the category to the existing Own PIM Product Catalogue workspace through a dedicated permission-gated route and deep-link extra.
  - Exposed category attribute templates and media validation as available operational definitions, because the corresponding versioned PIM templates, quarantine and scanner workflows already exist.
  - Kept SKU generation/uniqueness and bulk-edit guardrails individually marked NEEDS_POLICY. No default SKU format, uniqueness scope, conflict resolution or bulk edit approval threshold was invented.
  - Added English/Bengali category title, description, status reason, typed definition names/descriptions and validation summaries.
  - Own Settings route now opens the Own Product Catalogue workspace; route and activity both require Own product/order permissions.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/feature/settings/SettingsCategoryLocalizer.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/SettingsControlCenterActivity.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 99baaeb4a96641323866bd9e5f034a31ce08c9eb, d19fcd28cd2ea2b8bd1d39cefd0429d22fff8a72, 85f56d6d23522c70bb54a2be1979a241d8e1294f, 7c613d612fbcc1ab06fcccaf168a82e5a556178b, 94da40b2c8fae7ad5fcc47722cabdab1db7c7d1f, 87419c282142e5573d27adcedcabfb63146e75e9, 3181f9db8b49ab6872e6c9be6378f4e8e73daddb, 29de27a6fdebf61c41a9b5acfef7e985ddf8f55c.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Settings detail shows available PIM operations and separately displays policy-gated SKU/bulk-edit definitions.
- **Blockers / approvals:** SKU generation/uniqueness and bulk edit policies require explicit business approval. Existing PIM data, validation and media backend were not modified in this batch.
- **Next single task:** Implement an Own Business read-only Reports & Analytics workspace using isolated Own orders, inventory, customer and finance read models; clearly label loaded-period totals and do not infer profit, recognized revenue or cash balance from order totals.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 156. Own Business Reports & Analytics — bounded read-only operational reporting

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics.
- **Blueprint alignment:** Master Blueprint Sections 18, 19 and 38.5 — report period filters, operational KPI, source freshness, report methodology and role-gated read-only reporting.
- **Implemented in this batch:**
  - Added an Own Reports domain snapshot and repository contract, with a composite read model built only from existing Own Orders, Own Inventory and Own Finance repositories.
  - Added bounded pagination for Own orders, business expenses, customer collections and actual delivery expenses; each source is capped at 5,000 rows and reports identify capped sources as partial.
  - Added date-range filtering using each source record's own timestamp: order created time, expense created time, collection received time and delivery expense incurred time.
  - Added order count, delivered/cancelled counts, stored order value, actual customer collections, business expenses, actual delivery costs and current inventory product/stock snapshot metrics.
  - Added order status breakdown, loaded source row counts, report generation timestamp and truncation warnings.
  - Added explicit methodology boundaries: stored order value is not recognized revenue; actual collections and expense ledgers remain separate; inventory value is a current snapshot; no profit or cash balance is inferred.
  - Added Own Reports controller and a native date-filtered read-only reporting screen.
  - Registered a permission-gated Own Reports route requiring Own Orders, Inventory and Finance permissions, and integrated it into the Own Business navigation drawer.
  - No customer PII is included in report projections. No report export or accounting journal mutation is performed.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReports.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/CompositeOwnReportsRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 1e0f844decc25fb85351a56150b3e1e1e457e42b, d35fa42781c31d818fcb079daf8fe53bacc8e93a, f12f05d5d9efb0188918a46f63169f46630b9cd7, db1413f15a0d4b792fa37e9512ee5c3771d5415e, 657ebc9ed8db1a7690f4ed61c3bcf890346003f8, 1d546b5636cfff895cf76557bf72a302104235bd, 2c2e6ea1f272803a6b1fafa4843eabc6a9cd2ca6, e54478370ea3488b8d8a0b158605103a596dc911, c002b4cd0256390968e003df8d2fea6fde536fd2, 2fec227d1c5871839bcf36ab434abdeb051137d7, f395751c6a0b2a37f7530bb3b6b5c5bd0bd5e419, bcb6dab7debb0153c100e3f894c0deaa0115256e, 452c8762419f5d2a53cda394ba25ae6a7881eb2f, cc8846af0098d2ab836384f845fc8686fec054f2, d26fd8d432bbad48807d17b98a7a5f71cd7c4576, 28c86a1f2be2223df65592e5eb5388c6e0ff8612.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Reports are read-only, period-filtered, and display source coverage/freshness boundaries. Reports intentionally do not present an inferred profit figure.
- **Blockers / approvals:** No blocker for read-only operational reporting. Accounting revenue recognition, profit calculation and cash-balance reporting remain outside this report until the relevant accounting definitions and reconciliation rules are approved.
- **Next single task:** Expand Own Reports with inventory movement and customer support SLA/feedback read models, keeping source permissions separate, excluding customer PII and preserving the same bounded-pagination/partial-source disclosure.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 157. Own Reports extension — inventory movement, customer support SLA and feedback aggregates

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Inventory and Customer Experience.
- **Blueprint alignment:** Master Blueprint Sections 18, 19 and 21 — inventory movement reporting, support SLA and feedback trend reporting.
- **Implemented in this batch:**
  - Extended the Own Reports snapshot with bounded Own inventory movement records and movement type counts.
  - Added absolute moved-unit count without inferring stock valuation or accounting impact from movement labels.
  - Added bounded Own support ticket read models with total/open/resolved/overdue aggregates based on the ticket's stored SLA target and status.
  - Added Own customer feedback aggregate counts for total, approved and pending/pending-review records, plus average rating from approved feedback only.
  - Customer names, phone numbers, addresses, ticket descriptions and feedback comments are not copied into the report snapshot or shown in the Reports UI.
  - Added 5,000-row source caps and explicit partial-source warnings for inventory movements, support tickets and feedback, consistent with the first Reports batch.
  - Updated source row coverage and report methodology copy to explain privacy and accounting boundaries.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReports.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/CompositeOwnReportsRepository.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 281fdc5bff015031ad12b6b033d9887a7cdfe648, 602660d39002151ebf7a784bb506181a03a0915c, 6a9154e9fd49ba055ae7b5a720ee5a14a752703c, e4bd61cb4d77e70ada1c1cbad05141017e5793f1, 91a6ae8fc39bbb60319fc083c954d12d448fc4f9, 6dcfec19c99f289c5164e18475935d9693c13635, be9b31c3292b3fa1c6ca7e4e0c24955f17eefd5b, 7d624e44eb29ef4bc94a60e682fcd7e10c2fe6df, 8f5408f6a747c483b47db0894437eae855606f91.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Reports now includes aggregate inventory movement, support SLA and feedback measures without customer PII.
- **Blockers / approvals:** No blocker for aggregate operational reporting. No profit, recognized revenue, customer segmentation, lifetime value or cash balance metric was inferred.
- **Next single task:** Add Own Reports inventory ageing and fulfilment/return analytics using existing Own inventory and order read models; keep cost snapshots, customer PII and return/refund accounting clearly separated.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 158. Own Reports privacy hardening and fulfilment/stock activity analytics

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Privacy-safe customer experience aggregates.
- **Blueprint alignment:** Master Blueprint Sections 18, 19 and 21 — inventory activity, order fulfilment, support SLA and feedback aggregate reporting.
- **Implemented in this batch:**
  - Added average order-to-delivered-event lead time using only orders with a stored delivered status event; sample count is displayed so incomplete history is visible.
  - Added order-level refund-status counts without presenting them as a physical return count or a complete refund ledger.
  - Added current stock-bearing product movement-inactivity proxy: average days since last recorded movement and products with no movement record in the loaded movement history. UI and methodology explicitly state that this is not batch/lot inventory age.
  - Replaced raw support-ticket and feedback list reads in the report with a dedicated server-side aggregate RPC.
  - Added admin_get_own_reports_customer_experience with Bangladesh-local date boundaries, a bounded date range and only aggregate support status/SLA and feedback rating/count results.
  - The aggregate RPC does not return customer keys, names, phone numbers, addresses, ticket subjects/descriptions, feedback comments or other free-text PII.
  - Added the customer experience report domain contract and Supabase RPC adapter; Own Reports now consumes the aggregate instead of loading raw customer records.
  - Added customer-management permission to the Own Reports route because the support/feedback aggregate is sourced from Own customer service data.
  - Updated report source coverage and methodology to disclose that support/feedback are server-aggregated and that return/refund and inventory-age proxies have explicit limits.
- **Changed files:**
  - supabase/migrations/20261231540000_own_reports_customer_experience_aggregate.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/domain/OwnCustomer.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReports.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/CompositeOwnReportsRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 76a35363bc65070abfc96ebde0469bd2268e5433, 7915ac0dfa8c46b4a8d5580ac4f106bb8d37ebb9, c77cd9aa6a24245e84cfd90eba5360fb5a6f1453, 80ad60325406c6fd99e6d0f7c308f31e02a776a8, 17384d15f9e9228eabe2b163b26c0fea6d94ec5a, fe4eb78959e686f45199dde4325e12eeadfb5e74, e3cdf50bb61f6f87069cb1cb33353a33db5ca2b6, 1ad59937686fe8f868cb2d17c574a576973741bf, 0562da497b3e5b46bea1844559c897bdc595e6e0, 5562963cab090bfe5682cc7f79d0757f668517e4, 7666587f025d2876d61137f535816fce37cbb7e5, 6932de40e254fd2733d0ea2e1671fc971ca622e6, aa40ddf29e06defaf41fe0282841c2048c2781d2, 5f8100fb73183a005384a60232c3b6dd2e5589e3, 0130cb8d93a29f094ba8f9275c94fc42d6c6b014, 569a0521e94f45e8175e490cb14e87a9dd6054cd, b3f8822e1b7de752b13749e8d6b75cbe88184d02, 00f2cafa1d804eb1452ef306eeb3edfb8d9a836f, 971f62ef6b876fcebf735831e67e00f55981283e.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Reports display aggregate-only support/feedback measures, movement inactivity proxy and stored order refund flags with explicit methodology notes.
- **Blockers / approvals:** No blocker for aggregate support and feedback reporting. A complete physical return report requires a dedicated return aggregate/read model; true inventory ageing requires batch/lot receipt provenance. Neither is inferred from order refund flags or product movement timestamps.
- **Next single task:** Implement a dedicated Own physical return/refund report aggregate from the existing Own return/QC/restock tables, including returned, inspected, accepted, rejected, restocked and refunded states; do not treat order-level refundStatus as the return ledger.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 159. Own physical return, QC, actual refund and stock-restock reporting

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Returns, Refunds and Inventory Recovery.
- **Blueprint alignment:** Master Blueprint Sections 18 and 21 — return intake, return QC, actual refund, accepted inventory recovery and report traceability.
- **Implemented in this batch:**
  - Added a server-side Own return/refund aggregate RPC using the existing Own customer return, return item, return QC, actual refund and stock recovery tables.
  - Added return receipt count, return item count, returned units and pending QC units for return records created in the selected period.
  - Added QC-reviewed item count and accepted/rejected quantities by QC event timestamp.
  - Added actual refund record count and amount by refund processed timestamp. Refund amount is sourced only from the immutable actual refund ledger linked to customer collection records.
  - Added customer-return stock recovery receipt count and accepted restocked units by stock recovery receipt timestamp. QC-accepted quantity is not assumed to be restocked until a recovery receipt/item exists.
  - Added Own customer return report domain contract and authenticated RPC adapter, then integrated the aggregate into Own Reports.
  - The return/refund aggregate returns only counts and amounts; customer identity, reason, evidence reference, order details and free text are not returned.
  - Backend enforces both Own order-management and finance permissions, a maximum 367-day date range and Asia/Dhaka local date boundaries.
  - Updated report UI and methodology to distinguish return intake, QC, actual refund and restock event timelines.
- **Changed files:**
  - supabase/migrations/20261231550000_own_reports_return_refund_aggregate.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/domain/OwnCustomer.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReports.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/CompositeOwnReportsRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** c8dde258bf448996357da4d23e5043f07c35297d, b5f8cffb99504cc607e4f63d20dd5468eab53fb1, b42c2c97e87f4f6fa979ff7a0805b53e96bbfcc4, 4d5234fffcfedacf9fd5081442409298104d4fd1, 523b6fbeaeff91d0af6b012c81a48cbca5dbcbec, eefd3e4fcd46bee1e5cf87b9987c14d7a01af6ab, fd6ddf57715ff00d32d121fa1038157c5a212b58, 21a030c63c2e6c5f52543f2163ada80cfeb9bbe2, 2bc6319369ca67df3996d45309480f0e78ac2e5e, 516828f7f9769546cbb3c904f5a5ee72bc2617a8.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Physical return, QC, actual refund and restock measures are separate and each is tied to its event ledger.
- **Blockers / approvals:** No blocker for aggregate reporting. The report does not calculate refundable balance, recognize refund expense, or infer inventory value adjustment from QC acceptance alone.
- **Next single task:** Implement audited Own Reports CSV export with explicit date range, report type, requester/reason, immutable export event and bounded server-side data projection; keep customer PII excluded and preserve the report's accounting caveats in the exported file.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 160. Own Reports audited CSV export — immutable export event and scoped file sharing

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Audited Export.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — report export, actor/reason traceability, bounded report scope and secure file delivery.
- **Implemented in this batch:**
  - Added private own_reports_export_events with immutable update/delete protection, request idempotency, actor, report type, date range, mandatory reason, CSV SHA-256 and row count.
  - Added permission-gated admin_create_own_reports_export_audit RPC. Backend enforces Own order, product and finance access, a maximum 367-day period, a 3–500 character reason, a 64-character SHA-256 and a bounded CSV row count.
  - Added Own Reports export audit domain contract and Supabase repository adapter.
  - Added CSV generation from the already-loaded aggregate-only Own Reports snapshot. Export includes operational metrics, source status counts and explicit accounting/privacy caveats; customer PII and free-text fields are excluded.
  - Added formula-injection-safe CSV cell escaping and SHA-256 content hashing before audit submission.
  - Added a mandatory export reason dialog and audit ID feedback in the Reports UI.
  - Added a cache-scoped FileProvider path and share intent for the generated CSV. The CSV is shared only after the server confirms the immutable audit event.
  - Export event records the report hash and row count; it does not claim the server generated or independently validated the client file contents.
- **Changed files:**
  - supabase/migrations/20261231560000_own_reports_export_audit.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/AdminApplication.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/AndroidManifest.xml
  - app/src/main/res/xml/file_paths.xml
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 0e0de13f418db261ed42e79b93ba16d9e3409dcf, 9a3f384aae3f5c8fa3c0bae486f15b79f112321b, 95d8b9f83dc5ac6a75bf69ed077d0ecb1eac9846, 624d872d2290cbdc1cc32029596881566b3e4e3e, 54ae7181b5a783fbdcd68eee84c7957eb18a4014, 93c677ad4e6788b17b605bc6f15e3cb5af773bbf, 3a038fc221affecd46343e1acbd2a5de59a89d6a, 00ca0483d154d72c8084b9b07fbf5511774c3bfe, 76a731244cce7a6063cd2847fbf5f724861594a1, 4c3406645761db4303722a74573c79db6c21b11b, f30f788844c4f0b21bb6f1147fca87ce119b0e5e, aa72c1ae2373033b0b983f745a7bd1365b1ffd00.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. CSV export requires a user-entered reason and displays the audit ID; file sharing uses a non-exported cache-scoped FileProvider.
- **Blockers / approvals:** No blocker for aggregate-only export. Server records the supplied file hash and metadata but does not independently recompute the CSV. A future server-rendered export can replace client generation if required.
- **Next single task:** Add an Own Reports export audit history screen with actor, reason, period, report type, hash prefix and timestamp; keep access admin-only and provide no edit/delete operation.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 161. Own Reports export audit history — admin-only immutable event viewer

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Audit Governance.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — audit traceability, admin-only history, actor/reason metadata and read-only evidence.
- **Implemented in this batch:**
  - Added admin_list_own_reports_export_events RPC, restricted by private.can_manage_staff() and a bounded 1–100 event limit.
  - Export audit history returns only export ID, report type, date range, reason, SHA-256, CSV row count, actor ID and created timestamp.
  - Added Own Reports export audit history domain fields and repository reader.
  - Added a read-only history section in Own Reports, visible only when the authenticated principal has Settings administration permission.
  - Added event cards with report type, date range, row count, actor suffix, timestamp, reason and hash prefix.
  - No edit/delete action exists; the underlying export event table remains immutable and inaccessible for direct authenticated table reads.
- **Changed files:**
  - supabase/migrations/20261231570000_own_reports_export_audit_history.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 8560709d637c6b746d31b758518df4e224968581, 6d42c783297a2e01738b2fb27a1e566e3a40878f, b60e01e625291edc1b95e8faa2da1237bef37316, 3f802ad97b38dac949f5c50234a35bef19fed9f9, b0873aaf3a723cc91eb057970621bf33bb847b76, b4a12cc24fe497eabc8d13fdc633b21e2e46ff29, 94bea1e425d9d80c4b47abaf82e61bd32f2be5fd, 64ce8492468f32fedb74e1593f55136556d7aca1.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Audit history is read-only, admin-gated and shows the reason and content hash prefix for traceability.
- **Blockers / approvals:** No blocker for export audit history. History is limited to the latest 100 server-side records; no retention/delete policy has been introduced.
- **Next single task:** Implement a server-backed Own Reports export projection so the backend can produce and hash the exact export payload instead of trusting a client-supplied content hash; preserve the current PII-free projection and immutable audit history.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 162. Own Reports server-generated CSV projection — server hash and atomic audit payload

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Server-side export generation.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — authoritative report projection, secure export, immutable audit and reproducible payload.
- **Implemented in this batch:**
  - Added admin_generate_own_reports_csv_export RPC. The server now builds the CSV from Own canonical orders, customer collections, expenses, delivery expenses, inventory products/purchase/adjustment ledgers and the existing privacy-safe support/feedback and return/refund aggregates.
  - Added a server-side CSV cell function with spreadsheet formula-injection escaping.
  - Added pgcrypto SHA-256 calculation on the exact server-generated CSV content.
  - Added csv_content to the private export audit table; the exact server payload, content hash, row count, requester, reason and period are committed together in one transaction.
  - Added request-ID idempotency that replays the same stored server-generated payload and rejects request-ID reuse with different request metadata.
  - Disabled the legacy client-supplied hash audit RPC for new calls. Android no longer creates or hashes the export CSV.
  - Updated the export repository and controller to request the server-generated payload, then share the returned CSV only after the server confirms the audit event.
  - Added a UI note explaining that the server export is a core ledger projection and does not include the on-screen stock movement inactivity proxy.
  - The server projection excludes customer PII and free text, does not infer profit/revenue/cash balance and keeps actual collections, expenses, delivery cost, return QC, actual refunds and accepted stock recovery separate.
- **Changed files:**
  - supabase/migrations/20261231580000_own_reports_server_generated_csv.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 7ab98266188ad972c01788b3b5a29a09af55f39b, 292d8d4a3b0c8590e06dfec3a5ac5c64ffe0cd23, 986030c02722a5192e20612c98d3bf1eb70496e1, 58f9800a8ed9b7d52845db8004752ddddb5e2bc3, 1942364261166a95ee548a34c0c7bcd291a1737c, 1b4f26fa00a9c3feca992eb08190785ae282de3c, ffd11f78802435de8975f8a90ad90765b707072a, 25f6627b9576f8b59414f30d3d1b1bb4023c59b, 063eb424dcd6df84f546b37a33c255eb7b5d5aba, 2aed5bcb32cc9c0ade786b0c4add1deffcd7a0f1, feedb9a33868543f966074c8627844a0811b2d84.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. The server-generated file is shared via the scoped cache FileProvider only after the immutable audit event and SHA-256 are returned.
- **Blockers / approvals:** No blocker for the server-generated core projection. Current movement inactivity proxy remains screen-only; export projection intentionally includes purchase and adjustment ledger aggregates instead of claiming complete movement ageing.
- **Next single task:** Add a server-side export payload retrieval endpoint keyed by audit ID, with admin-only access, immutable hash re-check and short-lived signed download URL; preserve no-edit/no-delete audit semantics.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 163. Own Reports export payload verification and five-minute signed download delivery

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Secure Export Delivery.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — private export payload, integrity verification, access-scoped download and immutable delivery trace.
- **Implemented in this batch:**
  - Added a private Own Reports export storage bucket with CSV-only MIME and a 1 MB size limit.
  - Added owner/admin-scoped storage object insert/select policies. No authenticated update/delete policy is provided.
  - Added admin_get_own_reports_export_payload, keyed by immutable export audit ID, returning only the stored PII-free CSV and metadata after server-side SHA-256 re-check.
  - Added immutable own_reports_export_deliveries records for export ID, object path, verified hash, actor, request ID and five-minute expiry.
  - Added admin_record_own_reports_export_delivery RPC. It verifies the audit hash, exact export object path and existence of the uploaded storage object before recording delivery.
  - Added own-reports-export-download Edge Function with JWT verification. It retrieves the payload through the user-JWT RPC, verifies SHA-256, uploads the exact bytes to private storage, reads the object back and verifies its hash again, records the delivery event, then issues a 300-second signed URL using the service role.
  - Android now requests the signed URL through the Edge Function and exposes an explicit Share secure download link action; local CSV generation and FileProvider sharing were removed.
  - Added no-store response headers and CORS handling to the Edge Function.
- **Changed files:**
  - supabase/migrations/20261231590000_own_reports_signed_downloads.sql
  - supabase/functions/own-reports-export-download/index.ts
  - supabase/config.toml
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/AndroidManifest.xml
  - app/src/main/res/xml/file_paths.xml (removed; no longer needed)
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 04b4e81a81458f57d0e9b683567df95c8e8a72ec, 89b20500c0916e97cf74b6b68bf208287b6ffd7b, cbffe86ae778928f3812efdf2ff4262fee83b853, 5dcb72bac0da34ccb1b3468883f17ec544ebed4f, d383174dba6596b225fd6a7f715918313c021c58, 1d99dd45b821d2f6f10496ebb3c89bf52bef5c05, 4b2b5d5295671bf876bc6dace76cc01329427d87, 54a3c25ac341dfeba96045a8ff03ac390a616b12, 28bee2c4ef39d7c3dd3f2c46dd9b2abd14517e1a, 82e49320440973de443d3977d6fefe6d1aed0b68, 50ee35cbbd3a170be7aee16638f040f5cf524e42, c197ddbfa7d219706d341697a42af51fcf45fa06, 2d672610c9d050d6baaaddfaa3b320f944e5e980.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. The report screen shares a short-lived signed URL only after payload and storage-byte hash verification. The signed URL expires after five minutes.
- **Blockers / approvals:** No blocker for secure signed download. Edge Function requires SUPABASE_URL, SUPABASE_ANON_KEY and SUPABASE_SERVICE_ROLE_KEY in the Supabase environment; no deployment or runtime validation was performed.
- **Next single task:** Add admin-only Own Reports delivery history with export ID, delivery actor, object path, verified hash, created time and expiry; add a refresh-link action that reuses the existing export audit ID without generating a second report event.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 164. Own Reports signed delivery history and same-export link refresh

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Secure Export Delivery Governance.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — delivery traceability, signed URL expiry, admin-only audit and immutable evidence.
- **Implemented in this batch:**
  - Added admin_list_own_reports_export_deliveries RPC, restricted to staff-management administrators and bounded to 100 events.
  - Delivery history returns export ID, delivery ID, object path, verified SHA-256, actor, creation timestamp and signed-link expiry.
  - Added OwnReportsExportDeliveryAudit model and authenticated repository adapter.
  - Added admin-only delivery history drill-down from each export event in the Own Reports audit history.
  - Added refreshDownloadLink action. It reuses the existing immutable export audit ID and requests a new verified five-minute signed URL without generating a second report/export audit event.
  - Each refresh passes through the Edge Function payload hash check, storage byte read-back verification and a new immutable delivery event.
  - Added explicit UI labels for refresh, delivery history, actor, object path, hash prefix and expiry.
- **Changed files:**
  - supabase/migrations/20261231600000_own_reports_delivery_history.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 9f1683f6e497c8fee1177d75111bc09a3883d512, eac0a25b2ecfb97b463ad34916703fe5586a7d81, 42da1cfc87b0fb53d7df1d57188fde87f771f828, bdde10c0899fce148de5dd5186cbe19b58bf6113, 3bb4c0fbbc42a437f5a854cd8fcb4ce37bb261d7, 1559d8536e0cd7d1126f670679ab6124f791f011, b482ec9a855807ae02752f2b0b06e077c258e6a8, 2adbe46222f7370936cbfd05d09af5d2656a27ec, 7dc475a64ce5c8dabbf4a693e7f13902dae9c2ff, 06b89bdd87699f538ec03df3aabad3d8b73cb886, 6ab5d9c4321ca40105edf81a124778532cdb0a3d, 1039bf54de643365b65674bf91edb9d86c98e47b, 0b09bfd2717318081e681df4910ad86669668c27, dde9443038f2582eaa317a6777e7bd804a72d870, 3036e6716b254485dac95ec3969a02ffa1175d69.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Admins can inspect export and delivery events; the export creator can refresh the signed link without creating a duplicate export event.
- **Blockers / approvals:** No blocker for delivery history. Storage object cleanup after signed URL expiry is not yet automated; immutable audit/delivery records must remain available if object cleanup is introduced.
- **Next single task:** Implement scheduled cleanup of expired Own Reports storage objects while retaining immutable export and delivery audit events; cleanup must never delete audit records and must not remove an object while a newer delivery window remains active.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 165. Scheduled cleanup of expired Own Reports storage objects

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Retention and Storage Hygiene.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — secure temporary export delivery, storage lifecycle and immutable audit retention.
- **Implemented in this batch:**
  - Added immutable own_reports_export_cleanup_events table for cleanup evidence; it does not modify or delete export audit or delivery audit records.
  - Added admin_cleanup_expired_own_reports_export_objects with trusted-worker-only execution and a bounded batch size.
  - Cleanup selects only private storage objects whose latest delivery expiry is in the past and for which no newer delivery window remains active.
  - The cleanup deletes only the storage object from own-report-exports; export event, CSV hash, reason, actor and delivery event rows remain immutable and retained.
  - Each deleted object produces an immutable cleanup event with export ID, object path, content hash and latest delivery expiry.
  - Added pg_cron schedule to run cleanup every 15 minutes in batches of up to 100 objects.
  - Expired export links can still be refreshed: the Edge Function can re-upload the immutable server-stored CSV payload, verify its bytes and issue a new five-minute signed URL.
- **Changed files:**
  - supabase/migrations/20261231610000_own_reports_export_cleanup_schedule.sql
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** e4ea183b048253b5abb33b4f5da180daea8787c6.
- **UI/UX status:** BACKEND_CODE_WRITTEN_NOT_TESTED. Cleanup runs in scheduled backend batches; no end-user cleanup controls are exposed.
- **Blockers / approvals:** Supabase pg_cron and Storage delete-trigger behavior are assumed from the project's Supabase environment. No schedule execution or object deletion was run or verified.
- **Next single task:** Add an admin-only Own Reports storage cleanup history panel and include orphaned uploads with no delivery event in the cleanup candidate policy after a safe age threshold; never delete an object with an active signed delivery window.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 166. Own Reports cleanup history and orphaned upload cleanup

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Storage Lifecycle.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — secure temporary storage, orphan cleanup, immutable audit and administrator observability.
- **Implemented in this batch:**
  - Extended scheduled cleanup candidate selection to include orphaned report objects that have no delivery event and are at least 15 minutes old.
  - Expired-delivery objects are eligible only when every delivery window for the export/object is expired; a newer active delivery window blocks cleanup.
  - Cleanup still deletes only storage objects. Export audit, delivery audit and cleanup audit rows remain immutable.
  - Added cleanup_reason to cleanup audit events, distinguishing expired_delivery from orphaned_upload.
  - Added admin_list_own_reports_export_cleanup_events RPC, restricted to staff-management administrators and bounded to 100 records.
  - Added OwnReportsExportCleanupAudit model and authenticated cleanup-history repository reader.
  - Added an admin-only storage cleanup history panel showing reason, object path, cleanup time, latest delivery expiry and hash prefix.
  - Added controller/workspace actions for loading cleanup history; no manual delete or mutation control is exposed.
- **Changed files:**
  - supabase/migrations/20261231620000_own_reports_cleanup_orphans_and_history.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 519636cb470318ea1b0f0c9f079e76f225ce005d, 4ef69f021a26646069abb48d38a963fb8bb6eecd, 85de58ab8e75b2682b8875692d7b827c2dee96d9, 3098d418fda1946dd700eee0e72db40715f11bbc, 778ca95b43838b783946d5433ef1ba342ca1c045, 56739a9e7fa441e2bd764856c7c040ffc07ac07b, 7cb86cd09f0f75127b55a9a8b7dc4a46dc917f64, b03b64730a7c5e2fb70fe943e9c5fb6a8548e412.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Cleanup history is admin-only and read-only. No manual storage deletion control is exposed.
- **Blockers / approvals:** No blocker for cleanup policy. Scheduled pg_cron execution and Storage deletion trigger behavior have not been run or verified.
- **Next single task:** Add an admin-only Own Reports cleanup worker health panel with last successful cleanup time, last batch counts, failure state and pending expired-object count; preserve immutable cleanup event history.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 167. Own Reports cleanup worker health and scheduled-run telemetry

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Storage Operations.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — scheduled process observability, operational health and immutable audit evidence.
- **Implemented in this batch:**
  - Added immutable own_reports_export_cleanup_runs with completed/failed status, run source, start/end time, deleted/orphaned counts, pending count and bounded error metadata.
  - Reworked the scheduled cleanup function to persist a completed run even when no objects are eligible, and persist a failed run before rethrowing worker errors.
  - Added admin_get_own_reports_cleanup_worker_health, returning schedule active state, last run, last success/failure, last batch counts, current expired/orphaned pending count and health status (healthy/stale/failed/never_run).
  - Added cleanup worker health domain model and repository RPC adapter.
  - Added an admin-only Own Reports cleanup worker health panel with manual read-only refresh, schedule state, last run counts, pending objects, last success/failure and error details.
  - No manual cleanup trigger was added; the panel observes the scheduled worker only.
- **Changed files:**
  - supabase/migrations/20261231630000_own_reports_cleanup_worker_health.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 515e61b051d7e34b3246509d4c49e0a771efa704, c8f60210964716a876dd25419ab0607c52d5c2e1, 81306806a3a859e0dc4a06178ca0960b2402ef8d, cb9f150e55139d2903331162a30abc357f21bd48, 978d54068873999123cf69feeaf7be92db8673eb, bb4f53d9204cdc1460c7fa6a37622ce07d223b29, fbfa3b350eea13df61c6cf14fbd65cd95711b77d, 0134382b1e17b7f06e48ff2accfe9ee2d30141a6.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Health panel is admin-only and read-only; no manual destructive cleanup control exists.
- **Blockers / approvals:** No blocker for health telemetry. pg_cron scheduling and run telemetry have not been executed or verified.
- **Next single task:** Add cleanup worker alerting for failed or stale status with deduplicated immutable alert events and an admin-visible alert history; do not send customer-facing notifications.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 168. Own Reports cleanup worker alerting and admin alert history

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Worker Operations.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — background worker observability, deduplicated alerts and admin-only audit.
- **Implemented in this batch:**
  - Added immutable own_reports_export_cleanup_alert_events with unique alert fingerprints, severity, alert type, run reference, details and created timestamp.
  - Added admin_emit_own_reports_cleanup_health_alerts. It creates one deduplicated critical alert for each failed cleanup run and one warning alert for each stale/no-run incident.
  - Added a separate pg_cron alert monitor every 15 minutes so alert detection does not depend on the cleanup worker succeeding.
  - Added admin_list_own_reports_cleanup_alert_events RPC restricted to staff-management administrators and bounded to 100 alerts.
  - Added OwnReportsCleanupAlertAudit model and authenticated alert history repository reader.
  - Added admin-only alert history UI showing severity, type, run ID, time and bounded operational details.
  - Alerts remain internal to the admin app; no customer-facing push, email or SMS notification was added.
- **Changed files:**
  - supabase/migrations/20261231640000_own_reports_cleanup_alerts.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 850e35aac16936e72a91a09c9db99564551334f6, 5cfc7df373b667de7a20507cc7d3280b1294aa70, eb6cd512353d60eab109e0e5fc12f6512c2ef98a, 8966e43f743aea656aaa3dcb5d589dcaa63231fc, e60b0e27613607094cf76e74f7b0681632fde4da, 7d2c0f4b62dd91eba8824c90e00a85710523dff9, 9c0a38f0ee44719b3c7aa17cb50e8ef0704004fa, 55513945532b137eeb6e352fb5c5b6e58ca371cf.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Alert history is admin-only and read-only; no customer notification or manual alert mutation action exists.
- **Blockers / approvals:** No blocker for internal alert events. Cron schedule execution and alert deduplication have not been run or verified.
- **Next single task:** Add append-only admin acknowledgement events for cleanup alerts, with alert ID, acknowledging admin, reason and timestamp; do not mutate or delete the original alert event.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 169. Own Reports cleanup alert acknowledgement — append-only admin evidence

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Governance.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — administrator accountability, immutable alert handling and operational traceability.
- **Implemented in this batch:**
  - Added private own_reports_export_cleanup_alert_ack_events with alert ID, request ID, request fingerprint, acknowledging admin, mandatory reason and timestamp.
  - Added immutable update/delete protection and unique per-alert/per-admin acknowledgement constraint.
  - Added admin_acknowledge_own_reports_cleanup_alert RPC with staff-management permission, mandatory 3–500 character reason, request idempotency and duplicate acknowledgement handling.
  - Extended the admin cleanup alert history projection with acknowledgement count and latest acknowledgement event details, without mutating the original alert event.
  - Added acknowledgement domain model and Supabase repository method.
  - Added controller action that appends an acknowledgement and refreshes the alert history.
  - Added admin-only UI acknowledgement dialog, reason validation, acknowledgement count and latest acknowledgement details.
  - No customer-facing notification, alert deletion or alert mutation was introduced.
- **Changed files:**
  - supabase/migrations/20261231650000_own_reports_cleanup_alert_acknowledgements.sql
  - supabase/migrations/20261231660000_own_reports_cleanup_ack_history_ids.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** d362937d9a1205ee147296af36cfddd0c1141526, c00d9f0b4a80498b3a42bb88d691022bc592c16b, bca8ff4e29df1e4b65c04bac9b1420969509a94f, 3f34eb926ab2b1c0357e3d6391526930531bb67d, d73e08d3d811d2c028269dd1fc7ad5f3abc1d878, 06f5174c4c4aa1bcf0e9f400cfb396c9aebbf386, 00b9ad1b39f6970c278ecc6d4cfda09f4d2e1336, 042d26ca83056bd6ca6db8dcac05646762b24d73, 57e48de15bbc949ee508b54091eba79ca48d51c8, 46ab55265b605af535c5e0712cb48f5c144e372c.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Acknowledgement requires a reason and creates an immutable event; the original alert remains unchanged.
- **Blockers / approvals:** No blocker for append-only acknowledgement. No alert acknowledgement was performed in production.
- **Next single task:** Add an admin-only cleanup alert triage summary with open/unacknowledged counts, severity grouping and direct navigation to the associated cleanup run; keep alert and acknowledgement records append-only.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 170. Own Reports cleanup alert triage and cleanup-run drill-down

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Operations.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — severity triage, acknowledgement visibility and direct operational evidence.
- **Implemented in this batch:**
  - Added admin_get_own_reports_cleanup_alert_triage RPC with total, acknowledged, unacknowledged, critical-open and warning-open counts plus unacknowledged counts grouped by alert type.
  - Added latest unacknowledged alert/run reference to the triage projection.
  - Added admin_get_own_reports_cleanup_run RPC for read-only run detail retrieval with status, source, timestamps, deleted/orphaned/pending counts and bounded error details.
  - Added triage and cleanup-run domain models and repository RPC adapters.
  - Added admin-only triage summary panel and severity-grouped counts.
  - Added direct cleanup-run detail actions from the latest unacknowledged alert and each alert card.
  - Added a read-only cleanup run detail card; no run mutation or manual worker execution control was added.
- **Changed files:**
  - supabase/migrations/20261231670000_own_reports_cleanup_alert_triage.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 442d2a3703de41a586093d0e87328a7acf98227a, 53094eca5a0f2b280c5a052852634786885a58cc, d9547762083a89b3f73161898d5545498c6f4c9b, 3fc85fcae1b8c5aef72940851654260e7f794d7b, 86cf57567eaab93db8e392b8cace701e3cd3c0f7, 820eb0b351104782fed22b05ba2165e52b78e98c, 388c0c190694082708395d658ea1c4049b654050, 800944dac770e9f5e7085b7e5df83554897677e7.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Admins can see severity counts, open-alert totals and drill into the associated immutable cleanup run details.
- **Blockers / approvals:** No blocker for triage. No alert was acknowledged or run detail queried against a live Supabase environment.
- **Next single task:** Add an admin navigation badge for unacknowledged Own Reports cleanup alerts and a deep link into the triage panel; badge count must be server-derived and must not expose Own alerts in Supplier or Reseller workspaces.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 171. Own-only navigation badge for unacknowledged cleanup alerts

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Navigation / Cleanup Alert Awareness.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — role-scoped operational alert visibility and direct triage navigation.
- **Implemented in this batch:**
  - OwnBusinessWorkspaceActivity now loads server-derived cleanup alert triage for Settings administrators during workspace startup.
  - Added an Own Reports drawer badge showing the current unacknowledged cleanup alert count, capped visually at 99+.
  - Badge count is sourced from admin_get_own_reports_cleanup_alert_triage; no local guessed count or Supplier/Reseller state is used.
  - Added an accessible navigation content description that announces the unacknowledged alert count.
  - Selecting Own Reports from the drawer opens the report page and scrolls directly to the cleanup alert triage panel.
  - Badge and triage navigation remain scoped to Own Business; Supplier and Reseller navigation are not changed.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** f2e04688565e4ad89012f9a25abbef4c31cd7202, df94b0ecac50152f200a836287fd3c0445c0ba4a, 7c608b6832a4aa63e487d88a0d0ffa683caa1b98, bafd0d7ff6a9d93d5646d8454abbb4a9c7e616b0, 141e1a2a82095236fcd313d057f870af9859762d.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Badge is server-derived, accessible and visible only in the Own workspace reports navigation item.
- **Blockers / approvals:** No blocker. Badge refresh is performed when the Own workspace loads; it is not a real-time subscription.
- **Next single task:** Add admin-only cleanup alert filters for all/open/acknowledged and critical/warning severity, keeping the badge count tied to the unacknowledged server aggregate.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 172. Own Reports cleanup alert filters — server-side acknowledgement and severity scope

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — actionable alert filtering, role-gated operational views and consistent server-derived counts.
- **Implemented in this batch:**
  - Added admin_list_own_reports_cleanup_alert_events_filtered RPC with server-side acknowledgement filters (all/open/acknowledged) and severity filters (all/critical/warning).
  - Filter inputs are validated on the server and list results remain bounded to 100 events.
  - Updated export repository to pass filter scope to the filtered RPC; acknowledgement refresh preserves the current selected filters.
  - Added filter state to OwnReportsController and filter actions to the report view/workspace.
  - Added acknowledgement-state and severity filter controls in the admin-only cleanup alert panel.
  - The Own Reports navigation badge continues to use the unacknowledged server aggregate, independent of the selected list filters.
- **Changed files:**
  - supabase/migrations/20261231680000_own_reports_cleanup_alert_filters.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 29dace771692d0bbc405b00be6a9a674a53f3631, 9d1cf2b0a82071f764a8e10857defe47f402b67a, 5d44c1e2c2fa639efcc919eeb9dcd2a342db03b7, 7c5d5eec0f882a534ca233338840b027847a5afc, 55e4fc9701fed35758dcc512bea8e810eeeb2f54, 87caedc5ef1e678cf77f7663d96020231af4ed66, df009d536c3be0c485b892787e36fa815a5c3c56, 009d44e337ac9c0f444db10f9eb1890c4eebd4eb, a8124a5dbf0fef73327a4bf5087299d8f83d6324.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Admins can filter cleanup alerts by acknowledgement state and severity without changing the unacknowledged navigation badge count.
- **Blockers / approvals:** No blocker for server-side filters. No filter query was executed against live Supabase.
- **Next single task:** Add a critical-vs-warning visual treatment to the Own Reports navigation badge and expose a one-tap "open critical alerts" deep link without changing Supplier or Reseller navigation.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 173. Critical-vs-warning Own alert badge and one-tap critical triage navigation

- **Updated at:** 2026-12-31 22:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Navigation / Cleanup Alert Triage.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — severity-aware alert visibility and direct operational triage.
- **Implemented in this batch:**
  - Added a distinct critical cleanup alert drawer item with its own server-derived critical-unacknowledged count.
  - The standard Own Reports badge uses warning color when only warning alerts are open and error color when at least one critical alert is unacknowledged.
  - Added one-tap Critical cleanup alerts navigation that opens Own Reports, scrolls to the triage panel and requests the server-filtered open+critical alert list.
  - Added server-derived badge refresh when the Own workspace resumes.
  - Preserved cleanup triage state across report-period reloads so the badge and critical deep link are not cleared by report snapshot refresh.
  - Acknowledging an alert refreshes the triage aggregate, keeping the navigation badge current.
  - Added accessible badge description and Bengali critical-alert navigation label.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** a2727808619d0d3bd664980f1e1205c91fa7faf6, ef3c3919f0ae5f1835ef9cb04197250ce456df1f, 1ec4edd407f4233c1fba62f494ac68abf766c983, 8cd0929d76f4a80e51401fefadb7ddc37168d8af, f2e04688565e4ad89012f9a25abbef4c31cd7202, df94b0ecac50152f200a836287fd3c0445c0ba4a, 7c608b6832a4aa63e487d88a0d0ffa683caa1b98, bafd0d7ff6a9d93d5646d8454abbb4a9c7e616b0, 141e1a2a82095236fcd313d057f870af9859762d, c51e4a140309027b4709fc5b099a5b2c18afe19f, ca58181d42b43dc758379b17174fa1645f78a764, 8111d02472d389b6c0b6194d49897dd8fc89462f, c51aaa7851019d9131e42e7f38b45ba05ce31e1b, 71800c811d64407edb630f06958a0f43040a3a9e.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Critical alerts have a distinct red badge and direct filtered entry point; warning-only state uses amber.
- **Blockers / approvals:** No blocker. Badge refresh is on workspace resume and acknowledgement, not a real-time subscription.
- **Next single task:** Add a bounded in-app alert search/filter by date and run status, and preserve the current critical/open filter when returning from cleanup run details.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

 
## 173. Own Reports critical alert navigation and severity badge
 
- **Updated at:** 2026-12-31 23:52 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Navigation / Cleanup Alert Awareness.
- **Implemented on current main branch:**
  - Own Reports navigation badge uses server-derived unacknowledged alert count and changes to the critical semantic color when critical alerts are open.
  - Added a separate critical-alert navigation entry with critical count and direct navigation to Own Reports.
  - Critical entry opens the report screen, focuses cleanup triage and requests the server-side open + critical alert filter.
  - Alert acknowledgement refreshes the triage aggregate while retaining the last known badge aggregate if the optional refresh fails.
  - This records the current main-branch implementation discovered during resume; no duplicate implementation was added.
- **Changed files already present on main:** OwnBusinessWorkspaceActivity.kt, OwnReportsController.kt, values/strings.xml, values-bn/strings.xml.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Critical badge and deep-link behavior are implemented in source; no visual/runtime verification performed.
- **Blockers:** None.
- **Next task:** Localize Own Reports cleanup worker health status, alert severity/type, and cleanup run status/source labels using the authoritative English/Bengali resources.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

 
## 174. Own Reports cleanup operational state localization
 
- **Updated at:** 2026-12-31 23:52 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage UI.
- **Implemented in this batch:**
  - Replaced raw cleanup worker health codes with localized healthy, stale, failed, never-run and unknown labels.
  - Replaced raw cleanup alert severity and alert-type codes with localized critical/warning and failed/stale labels.
  - Replaced raw cleanup run status and source codes with localized completed/failed and scheduled/service-role labels.
  - Added English and Bengali string resources with safe unknown-code fallbacks, preserving the raw unknown value for operational diagnosis.
  - Preserved server-owned enum values, filtering behavior, alert severity logic, immutable event records and Own-only navigation scope.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** pending
- **UI/UX status:** PARTIAL_UI_UX. Cleanup operational codes are localized; JSON diagnostic details and remaining Own Reports screen copy still require localization and broader UI state coverage.
- **Blockers:** None.
- **Next single task:** Localize structured cleanup alert diagnostic details (reason, pending object count, error code/message, last completion time) instead of displaying raw JSON in the alert card, while retaining a bounded raw diagnostic fallback for unknown fields.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

 
## 175. Own Reports structured cleanup alert diagnostics
 
- **Updated at:** 2026-12-31 23:52 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage UI.
- **Implemented in this batch:**
  - Replaced raw JSON in cleanup alert cards with a structured, readable diagnostic summary.
  - Localized known diagnostic fields: reason, pending expired-object count, error code/message and last completed timestamp.
  - Added a bounded 600-character fallback for unknown/malformed diagnostic payloads so operational evidence is not silently discarded.
  - Localized severity/type labels and cleanup run status/source labels at their actual display call sites.
  - Replaced raw alert-type map output in triage summary with readable localized type/count pairs.
  - Preserved immutable server diagnostics, alert IDs, acknowledgement evidence, filter values and severity decision logic.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** pending
- **UI/UX status:** PARTIAL_UI_UX. Known cleanup diagnostics and operational codes are localized; other Own Reports export/delivery/cleanup history copy and complete responsive/accessibility state treatment remain unfinished.
- **Blockers:** None.
- **Next single task:** Add alert-list presentation states for filter-specific empty results, loading, recoverable failure and acknowledgement-in-progress with actionable retry/refresh copy; keep acknowledgement and alert history append-only.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

 
## 176. Own Reports cleanup alert list state handling
 
- **Updated at:** 2026-12-31 23:52 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage UI.
- **Implemented in this batch:**
  - Added filter-aware loading copy that identifies the active acknowledgement and severity scope.
  - Added filter-specific empty-state copy rather than showing a generic empty message for every filter combination.
  - Added an explicit retry action when alert retrieval fails; retry reuses the current controller filter state and existing server-side filtered RPC.
  - Kept acknowledgement-in-progress feedback and duplicate-action disabling on alert acknowledgement controls.
  - Added matching English and Bengali resources.
  - Preserved server-derived alert data, append-only acknowledgement events and immutable alert history.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** pending
- **UI/UX status:** PARTIAL_UI_UX. Cleanup alert list loading, filtered empty, retry and acknowledgement progress states are implemented; broader Own Reports state and responsive/accessibility work remains.
- **Blockers:** None.
- **Next single task:** Improve cleanup alert acknowledgement interaction with inline field label, character counter, retained dialog input on validation failure and explicit success/failure feedback; keep append-only server acknowledgement semantics and idempotency.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

 
## 177. Own Reports cleanup alert acknowledgement interaction
 
- **Updated at:** 2026-12-31 23:52 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Governance UI.
- **Implemented in this batch:**
  - Added an explicit inline field label and live 0–500 character counter to the acknowledgement reason form.
  - Added multi-line sentence-capitalized text input and field-level validation without dismissing the dialog on invalid input, preserving the entered reason.
  - Added explicit acknowledgement success feedback in the Own Reports alert panel.
  - Separated acknowledgement RPC success from follow-up alert-list/triage refresh. A successful immutable acknowledgement is now reported as saved even if a subsequent refresh fails; refresh failure is surfaced independently.
  - Preserved mandatory 3–500 character validation, request UUID idempotency, append-only server acknowledgement and duplicate-submit guard.
  - Added English and Bengali resources.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** pending
- **UI/UX status:** PARTIAL_UI_UX. Acknowledgement form validation, character count and action result feedback are implemented; remaining Own Reports panels still require complete responsive/accessibility and localization treatment.
- **Blockers:** None.
- **Next single task:** Localize Own Reports cleanup history and export delivery history reason/source/status labels while retaining immutable audit IDs, hashes and timestamps.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 178. Own Reports cleanup and export delivery history localization

- **Updated at:** 2026-12-31 23:52 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup and Export Audit UI.
- **Blueprint alignment:** Master Blueprint Sections 18 and 38.5 — readable operational audit history with immutable evidence.
- **Implemented in this batch:**
  - Added server-derived delivery_source and delivery_status fields to the admin delivery-history projection. Status is computed from the delivery event's expiry timestamp; source is explicitly signed_url.
  - Extended OwnReportsExportDeliveryAudit and its repository mapping with source/status.
  - Localized the Own operational summary report type instead of displaying own_operational_summary.
  - Localized cleanup reason values expired_delivery/orphaned_upload and cleanup outcome deleted with safe unknown-value fallbacks.
  - Localized delivery source signed_url and delivery status active/expired with safe unknown-value fallbacks.
  - Updated cleanup and delivery history cards to display localized reason/source/status labels while retaining object path, actor suffix, export/cleanup timestamps, expiry timestamps and SHA-256 prefixes unchanged.
  - Preserved user-entered export reason as original audit text while keeping its field label localized.
- **Changed files:**
  - supabase/migrations/20261231700000_own_reports_delivery_status_projection.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 79625af3c9634770a44943f718c97e74546393d0, ad397fe38be7454c6e46cc22a74388c8bc23e1fe, 4902b4cd3b7e9d514270695c83d637b3195bfe82, 6a19fbc1696678ce7723d5e21b139f59fc128cae, 5b6ece6701a1bc87f34c566efc62b10aecca7c6e, c95a4c8d2672d32e447044f8427bfd55a5cc1dc3.
- **UI/UX status:** PARTIAL_UI_UX. Cleanup reason, outcome, report type, delivery source and expiry status labels are localized; immutable evidence values remain unchanged.
- **Blockers:** None.
- **Next single task:** Localize export reason dialog and the remaining Own Reports audit/cleanup diagnostic copy, including timestamp presentation, without translating or modifying immutable user-entered reason text, IDs, hashes or raw unknown enum values.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

## 179. Own Reports export reason form and audit timestamp presentation

- **Updated at:** 2026-12-31 23:59 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export and Cleanup Audit UX.
- **Blueprint alignment:** Master Blueprint Sections 18 and 19.12–19.13 — export history, delivery log, generation timestamps and source lineage; Section 36.17–36.18 — form validation and actionable UI states.
- **Implemented in this batch:**
  - Reworked the export-reason dialog with a visible field label, live character counter, multi-line sentence-capitalized input and inline 3–500 character validation.
  - Kept the dialog open and preserved the entered reason when validation fails; valid user-entered reason text is passed unchanged to the existing export action and remains immutable audit content.
  - Added a shared audit timestamp presentation helper for ISO instant, offset timestamp, local timestamp and date-only values. Recognized timestamps are rendered in the device locale/timezone; unparseable source values remain visible unchanged instead of being discarded.
  - Applied the timestamp presentation to export audit events, delivery creation/expiry, cleanup history, cleanup worker health, cleanup alerts/acknowledgements, cleanup-run details and structured diagnostic last-completed time.
  - Localized known cleanup diagnostic reason values through the existing reason-label mapping while preserving unknown values, error codes/messages, actor suffixes, IDs, object paths and SHA-256 evidence.
  - Added English and Bengali export reason label/counter resources.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** b1587c756f755062052b95498d3c488ca05bf23a, 5226868d92e6465e5da5f591b03fb2d860b0b9c8, 75b94605d84e20cc3b726d738f9edf1049b342f3.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Export reason input and timestamp presentation code are updated; visual/runtime behavior was not checked.
- **Blockers:** None.
- **Next single task:** Add contextual retry actions for failed export audit, delivery history and cleanup history loads, preserving the selected export ID and existing immutable history semantics.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

## 180. Own Reports audit history contextual retry and recovery states

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export, Delivery and Cleanup Audit UI.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — immutable audit history, delivery lineage and actionable recoverable-error states.
- **Implemented in this batch:**
  - Added a dedicated contextual retry action to the Export Audit History load-error state.
  - Added a dedicated retry action to the Delivery History load-error state. Retry uses the currently selected export ID from state; it does not clear or replace the selected export context.
  - Added a dedicated retry action to the Cleanup History load-error state.
  - Replaced generic failure cards with localized, contextual copy that distinguishes each history surface and explains that retry does not modify immutable audit records.
  - Suppressed the empty-history message while a load error is active, preventing a failed request from being misrepresented as a genuine empty result.
  - Retry controls remain disabled during their corresponding in-flight request and reuse existing repository/controller actions; no new RPC, mutation or audit-write path was introduced.
  - Added English and Bengali resources.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** f6acf5ec94ee30bf011b9a6afe9ae70c2bebfd21, 583137bd93e23b99664e60d27a0e5b466daa9061, be8d3266c2d1da3452fbcfa1efc8cbe808389e51.
- **UI/UX status:** PARTIAL_UI_UX. Contextual retry and error/empty-state separation are implemented for the three history panels; complete responsive, accessibility, loading skeleton and partial-data treatments remain open.
- **Blockers:** None.
- **Next single task:** Improve Own Reports history loading and partial-data states so previously loaded immutable rows remain clearly identified as stale while refresh is in progress or fails, without presenting stale data as current or clearing the selected delivery export context.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.

## 181. Own Reports audit history stale snapshot visibility

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export, Delivery and Cleanup Audit UI.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — audit lineage and explicit stale/partial/recoverable data states.
- **Implemented in this batch:**
  - Added independent stale-snapshot state to export audit, delivery and cleanup history.
  - Existing export and cleanup history rows remain visible during refresh and after a recoverable refresh failure, but are explicitly labelled as the last loaded snapshot and potentially out of date.
  - Delivery history retains previously loaded rows only when retrying/reloading the same selected export ID. Switching to another export clears the previous export's delivery rows and stale marker to prevent cross-export context leakage.
  - Successful history retrieval replaces the snapshot and clears its stale marker.
  - Main report-period reload clears delivery selection, delivery rows and stale marker as before, preventing stale history from surviving a changed report context.
  - Added English and Bengali stale-snapshot notices; no audit event, delivery or cleanup record is mutated.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** eb45f6754b1b7c026b88dfc19f66d552862b9040, abe782a92acc8588a14d9f3a14c9da42d36afcdd, 325e087d32761eef8a17616a27d9159f6089b2c2, 59683b01c80b8f6720fa94489baddd8c84aef020.
- **UI/UX status:** PARTIAL_UI_UX. Explicit stale-state labelling and cross-export isolation are implemented for the three history surfaces; remaining responsive/accessibility and richer loading/partial-state composition remain unfinished.
- **Blockers:** None.
- **Next single task:** Improve Own Reports history panel loading feedback with non-blocking inline progress and retained-row context, and expose explicit initial-load versus refresh semantics without obscuring already loaded audit evidence.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 182. Own Reports non-blocking audit history refresh feedback

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export, Delivery and Cleanup Audit UI.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — immutable audit history, retained snapshot clarity and explicit loading/partial-data states.
- **Implemented in this batch:**
  - Replaced blocking-style history loading cards with compact inline progress copy for export audit, delivery and cleanup history.
  - Distinguished initial load from refresh: initial load retains the existing loading message; refresh with previously loaded rows explicitly says the last loaded records remain visible while the new snapshot is fetched.
  - Preserved existing stale-snapshot notices and contextual retry/error states, so a failed refresh continues to label retained records as potentially outdated.
  - Delivery refresh copy is scoped to the selected export; existing controller behavior still clears old delivery rows when the selected export changes and retains rows only for the same export ID.
  - Added matching English and Bengali resources. No audit, delivery or cleanup records are mutated.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** pending
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Inline initial-load/refresh distinction is written; no build, runtime or visual verification was performed.
- **Blockers:** None.
- **Next single task:** Add explicit partial-data context to Own Reports export, delivery and cleanup history panels when a server response is capped at 50 rows, including a clear bounded-history notice and safe continuation contract without silently implying that the displayed rows are the complete audit history.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 183. Own Reports bounded history scope disclosure

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export, Delivery and Cleanup Audit UI.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — complete audit lineage, bounded query disclosure and truthful partial-data presentation.
- **Implemented in this batch:**
  - Added a visible bounded-history notice to export audit, selected-export delivery and cleanup history panels whenever the existing 50-row response limit is reached.
  - The notice explicitly says that more history may exist and older records are not currently pageable from these screens; it does not falsely claim that 50 rows prove additional records exist.
  - Added matching English and Bengali resources.
  - Preserved server-side limit, ordering, selected export context, immutable audit records and existing retry/stale snapshot behavior.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** pending
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Bounded-result disclosure is written; no build, runtime or visual verification was performed.
- **Blockers:** Existing Supabase RPC contracts expose a limit but no cursor/offset continuation metadata. Safe pagination requires coordinated server RPC contract and migration changes; no client-only offset was invented.
- **Next single task:** Introduce cursor-based pagination for Own Reports export, delivery and cleanup history through owner-scoped Supabase RPC contracts, preserving stable timestamp/ID ordering, RLS authorization and selected-export isolation.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 184. Own Reports cursor-based audit history pagination

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export, Delivery and Cleanup Audit UI.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — complete owner-scoped audit lineage, stable ordering, bounded reads and truthful continuation.
- **Implemented in this batch:**
  - Added typed `OwnReportsHistoryCursor` and generic `OwnReportsHistoryPage<T>` contracts. Existing repository list methods remain available for compatibility; page methods have safe defaults and the Supabase implementation overrides them.
  - Added three authenticated Supabase RPC page endpoints for export events, selected-export delivery events and cleanup events.
  - Each server endpoint enforces staff-management authorization, validates the limit and requires cursor timestamp/UUID fields together.
  - Pagination uses stable descending timestamp + UUID tuple ordering and fetches one extra row to determine whether another page exists. The returned cursor is the last visible row, not the look-ahead row.
  - Delivery page queries are constrained to the requested export ID before applying the cursor, preventing cross-export leakage.
  - Android repository parses the server cursor; controller appends pages and deduplicates by immutable event ID; existing selected-export isolation is retained.
  - Added Load More controls that appear only when the server returns a continuation cursor, replacing the previous ambiguous 50-row warning.
  - Added English and Bengali button labels.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - supabase/migrations/20270101000000_own_reports_audit_history_cursor_pagination.sql
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 2bc717da076f30bd8c12fc7f81d472eb7a5257ff, 65d7331e5214fee560ba92ee0ec818bb99e3902f, e37543b3aa8e0929ad1a22f9625464767a021d83, 99bc6f1633136fee0fe0cf7b83b8f50c618cba6d, 7126f413262a171abebc69dd497e51cf3739ec7f, 8c7724887500665ad414ac0ba6d4f7321c970c2f, 060ac1bd39787a60f75735cc2edff8cb77c316e1.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Load More controls and cursor-backed append behavior are written; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded. The new SQL migration must be applied by the project's normal deployment process before the new RPC endpoints are available in a live Supabase environment.
- **Next single task:** Add cursor-based pagination to filtered Own Reports cleanup alerts, preserving all active filters in the cursor request, stable created_at + alert UUID ordering, acknowledgement refresh behavior and server-side authorization.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 185. Filter-preserving cursor pagination for cleanup alerts

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — bounded alert history, owner-scoped authorization, reliable acknowledgement triage and stable audit ordering.
- **Implemented in this batch:**
  - Added a page contract for filtered cleanup alert history using the shared timestamp/UUID cursor.
  - Added a new authenticated Supabase RPC endpoint that retains acknowledgement, severity, Dhaka-local date-window and cleanup-run-status filters on every page.
  - The server applies filters before cursor ordering, uses stable descending created_at + alert UUID ordering, fetches one look-ahead row and returns a cursor for the last visible alert.
  - The repository verifies the returned filter scope before accepting the page and parses the continuation cursor.
  - Controller distinguishes a filter change from a same-filter continuation request, clears results/cursor when filters change, appends and deduplicates subsequent pages, and resets pagination after successful acknowledgement refresh.
  - Added a Load More control that only appears when the server supplies a next cursor. Existing acknowledgement actions and retry feedback remain available.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/domain/OwnReportsExport.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/data/SupabaseOwnReportsExportRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - supabase/migrations/20270101010000_own_reports_cleanup_alert_cursor_pagination.sql
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 782b1bca02c4d25119eae48aa67998eb9b65f63e, 56daee6475d4657ba80183d7ae79a8359ff6eea1, 9b0182eacf95e46140ddc0538d910ff6b643183e, 55b10e80a92388476a5c3c086f58f51d452e2c6d, 5a78c72042244f1235746845392a242c9b99710b.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Filter-preserving Load More flow is written; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded. The new Supabase migration must be applied before the v3 page RPC is available in a live environment.
- **Next single task:** Improve Own Reports history consistency after creating a new export and after cleanup alert acknowledgements: refresh the first page without discarding visible history on transient failure, prevent stale continuation cursors from being reused after a data mutation, and keep each history panel's stale-state disclosure accurate.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 186. Cleanup alert stale snapshot consistency after acknowledgement

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — acknowledgement audit integrity, truthful stale-state disclosure and cursor safety after mutation.
- **Implemented in this batch:**
  - Added explicit stale-snapshot state for filtered cleanup alerts.
  - A failed first-page refresh keeps the previously loaded alert rows visible and marks them as potentially out of date; a failed continuation request does not incorrectly label already loaded pages stale.
  - Successful alert page retrieval clears the stale marker.
  - After a cleanup alert acknowledgement succeeds, the alert list's old continuation cursor is invalidated regardless of whether the subsequent refresh succeeds. If refresh fails, retained rows are visibly marked stale and the next same-filter load starts from page one rather than continuing from a cursor based on the pre-acknowledgement result set.
  - Added matching English and Bengali stale-state copy.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** aef039aefe188e64d9056378ec8bee4f131ce23e, 6290f790649cde9baea4c8661cb3c6fd1626365e, c8ce07eb88130eda42c0e803c2542831b8d2c449, 4a5d172730f8b05dfa2b08d94be78499d1e82e30.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Retained alert data now carries an explicit stale warning after a failed post-acknowledgement refresh; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Ensure newly created Own Reports exports are immediately reflected in the export audit list and selected-export delivery panel, while invalidating only the affected panel's continuation cursor and retaining an accurate stale marker if refresh fails.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 187. New export audit and delivery panel synchronization

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export and Delivery Audit UI.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — export event lineage, delivery audit linkage and strict selected-export isolation.
- **Implemented in this batch:**
  - As soon as the server confirms export creation, the new immutable export audit record is inserted at the top of the currently displayed export history, deduplicated by export ID. This update happens before signed-link creation, so an export remains visible even if download-link preparation fails.
  - The selected delivery panel is switched to the newly created export, and its previous export rows, cursor and stale marker are cleared.
  - The new export's delivery history is requested immediately after export creation rather than waiting for a separate manual selection.
  - Delivery history responses and failures are ignored when their captured export ID no longer matches the currently selected export. An older in-flight request therefore cannot overwrite a newer export's delivery context.
  - Existing export-history continuation cursor is retained when a new newest audit row is prepended; delivery cursor is always invalidated when the selected export changes.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 9461079b4ed69870b3bac4af44178f20e9b5bc2d, pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. New-export audit visibility and delivery selection synchronization are written; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Add equivalent mutation-safe refresh handling for cleanup history after cleanup acknowledgement/worker activity, including cursor invalidation and clear stale-state messaging without mutating immutable cleanup audit records.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 188. Mutation-safe cleanup audit history refresh

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Cleanup Audit.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — immutable cleanup audit lineage, worker-run visibility, cursor safety, retained stale snapshot disclosure.
- **Implemented in this batch:**
  - Added a cleanup-history request generation so an older in-flight page response cannot overwrite a newer refresh triggered by a cleanup-related mutation or worker run.
  - Cleanup-history pagination now captures its cursor and request generation before launching the request; it no longer reads a potentially changed cursor after the coroutine starts.
  - A successful cleanup-alert acknowledgement triggers a first-page cleanup audit refresh. Audit records are only re-read from the server; the client does not mutate or synthesize immutable cleanup audit rows.
  - A worker-health refresh compares the last-run identity/status/completion/count fingerprint. When a new worker run is observed, the newest cleanup audit page is refreshed automatically.
  - Mutation refresh immediately invalidates the old continuation cursor. If refresh fails, existing audit rows remain visible, the stale indicator is retained, and retry starts from the newest page rather than a pre-mutation cursor.
  - Superseded success, failure and cancellation responses cannot clear or overwrite the active refresh state.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** c1b4941bc4d083e3cdf9655e4732cecfc020ac98 (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing loading, retry and stale-state components are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Continue Own Reports cleanup operational consistency by making selected cleanup-run detail requests identity-safe, so an older in-flight run detail response cannot replace a more recently selected run, and ensure loading/error state remains scoped to the selected run.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 189. Selected cleanup-run detail request isolation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Run Audit Detail.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — immutable run detail, explicit selection context, truthful asynchronous loading/error states.
- **Implemented in this batch:**
  - Added an explicit selected cleanup-run ID to presentation state.
  - Replaced the global loading guard with a monotonically increasing request generation, allowing the user to select a different run while an earlier detail request is still in flight.
  - A response is applied only when both its request generation and selected run ID still match the active selection.
  - Superseded success, failure and cancellation responses cannot replace the selected run or clear the newer request's loading state.
  - Selecting a new run clears the previous detail and error while presenting loading state for the newly selected run.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** b35b8454a242e5da7ad8d6edf09c02b740abebac (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing cleanup-run loading/error/detail components are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Apply the same selection-generation and stale-response isolation to Own Reports delivery history so selecting a different export during an in-flight delivery page request cannot be blocked or leave the delivery panel in a stuck loading state.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 190. Export-scoped delivery history request isolation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Delivery Audit.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — selected-export isolation, immutable delivery audit lineage, cursor-safe pagination and explicit stale state.
- **Implemented in this batch:**
  - Added a delivery-history request generation and captured the selected export ID plus continuation cursor before starting each request.
  - Selecting a different export now supersedes an in-flight request instead of being blocked by its loading flag.
  - Responses are accepted only when both request generation and selected export ID still match the active panel.
  - Same-export duplicate page requests remain suppressed while loading, preserving Load More behavior.
  - Superseded success, failure and cancellation responses cannot overwrite the selected export or leave the current panel stuck in loading.
  - A failed request retains existing delivery rows and marks them stale; a new-export selection starts with isolated empty rows and a reset cursor.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 56612c38cee6006818ae9d371759b0280d612fd1 (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing delivery loading/error/stale states are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Apply mutation-safe request generation and cursor capture to Own Reports export history, preserving the newly prepended immutable export audit row when an older in-flight page request completes.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 191. Export audit pagination safety during concurrent export creation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export Audit History.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — immutable export audit lineage, stable cursor pagination and consistent mutation snapshots.
- **Implemented in this batch:**
  - Export-history requests now capture their cursor and request generation before coroutine execution.
  - Creating a new export increments the export-history generation, invalidating any older in-flight page response before it can replace or append to the current snapshot.
  - The newly created immutable audit row remains prepended and deduplicated; the existing continuation cursor is intentionally retained because the new row is newer than the older cursor window.
  - Superseding export creation clears the obsolete loading flag/error so the history panel can continue pagination without waiting for a discarded request.
  - Stale success, failure and cancellation responses cannot overwrite the newer export-history state.
  - Failed first-page loads retain visible rows and disclose staleness; continuation failures do not incorrectly mark already-loaded pages as stale.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 1e3cb426ae8385b05f9efc5d6725d05944ea5610 (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing export-history loading/error/stale controls are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Apply request-generation and cursor-snapshot isolation to filtered cleanup-alert pagination so changing filters or acknowledging an alert cannot allow an older in-flight page to overwrite the current alert result set.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 192. Filter-scoped cleanup alert pagination and acknowledgement refresh

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — filter isolation, immutable alert/acknowledgement audit, cursor invalidation and truthful asynchronous state.
- **Implemented in this batch:**
  - Added a cleanup-alert request generation and captured the continuation cursor before starting each page request.
  - A user can change alert filters while an older filter request is in flight; the newer request supersedes it, and responses are additionally checked against the active filter tuple.
  - Duplicate requests for the same filter/page remain suppressed while loading.
  - Successful acknowledgement invalidates all pre-acknowledgement alert requests before refreshing the first page.
  - The acknowledgement refresh only updates alert rows/cursor/loading state if its captured filter tuple and request generation are still current. A newer filter request cannot be overwritten by the acknowledgement's delayed response.
  - Failed first-page refresh retains rows with stale disclosure; failed continuation refresh does not incorrectly mark prior pages stale.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** eefd54c34c69625c950101a3b2418a776208c39d (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing filter, pagination, loading, error and stale-state controls are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Review and isolate the cleanup alert triage summary refresh so an older triage response cannot replace newer summary data after a filter change or acknowledgement.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 193. Cleanup alert triage summary request isolation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Alert Triage Summary.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — current summary snapshot, acknowledgement lineage and explicit recoverable error state.
- **Implemented in this batch:**
  - Added a dedicated triage-summary request generation so superseded summary responses cannot replace newer data.
  - Manual triage refresh now reports repository failures instead of silently converting them to a successful null result.
  - Cancellation and failure only clear loading or update error state when the request still owns the active generation.
  - Cleanup-alert acknowledgement refreshes the summary under its own generation; a later manual refresh can supersede it without being overwritten by the acknowledgement response.
  - Summary data remains retained when a refresh fails, with an explicit error state for retry.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 55afd2467fc3f0427f66755f70b924994f3f34f0 (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing triage loading/error and summary components are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Make cleanup-run detail refresh consistent with the selected run's immutable audit snapshot when cleanup worker health reports a newly completed run, without changing or fabricating audit records.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 194. Selected cleanup-run detail refresh after worker completion

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Worker and Run Audit.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — worker/run audit consistency, immutable record ownership and selected-detail isolation.
- **Implemented in this batch:**
  - When a worker-health refresh detects a changed latest run, cleanup history is refreshed from the newest server page.
  - The selected run detail is refreshed only when its selected run ID matches the newly reported latest worker run ID.
  - A different previously selected run remains unchanged; the client does not synthesize completion state or mutate immutable run audit records.
  - Existing run-detail request generation continues to reject any superseded response.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** ca0a61aa945a1914f423ec053450b2f6d7189662 (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing worker, history and selected-run detail UI is reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Inspect the remaining Own Reports export/cleanup panel state transitions for stale loading flags when selection changes or a mutation supersedes an in-flight request, then implement the next isolated correction.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 195. Delivery panel reset when report snapshot changes

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Report Snapshot and Delivery Audit Context.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — selected-export isolation, stale request rejection and accurate panel state.
- **Implemented in this batch:**
  - A new report date-range snapshot now increments the delivery-history request generation before clearing the previously selected export context.
  - The reset explicitly clears delivery loading, error, continuation cursor, selected export ID, rows and stale marker.
  - Any older in-flight delivery response is rejected by its obsolete generation and cannot leave the newly loaded report snapshot with a stuck loading state or stale export detail.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** c67d474d4b5709d3dcccb5cdc7b1dc56d152b322 (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing report and delivery panel states are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Review report snapshot loading and export preparation for late asynchronous responses that can write into a newer date-range selection, then isolate the active report snapshot from superseded requests.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 196. Report snapshot and export preparation request isolation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Snapshot and Export Lifecycle.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — date-range snapshot consistency, export audit retention, signed-link context and stale-response isolation.
- **Implemented in this batch:**
  - Added independent request generations for report snapshots and export/link preparation.
  - A newer date-range load supersedes an older snapshot request rather than being ignored while the old request is loading; only the newest snapshot response can update the report state.
  - Changing the report snapshot invalidates outstanding export preparation/signed-link requests and resets delivery context/loading/error/cursor.
  - Export creation retains its immutable server-created audit row even if the user changes report range while the export request is in flight, but it does not switch the new report's selected delivery context or publish a stale download link.
  - Signed-link refresh and export preparation responses are applied only when their request generation and export ID remain current.
  - Superseded cancellation/failure responses cannot clear a newer request's loading state or attach an old report's result to the current snapshot.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 2ecec9bac4d32c9d7f4267025a434e75a5eb5a26 (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing report/export/delivery UI states are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Review export-history first-page refresh and pagination failure semantics after the recent request-generation changes, ensuring a failed refresh never discards visible immutable audit rows and does not expose an obsolete cursor as if it were current.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 197. First-page-only stale disclosure for export and delivery audit pagination

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Export and Delivery Audit History.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — accurate stale-state semantics, immutable audit retention and cursor pagination.
- **Implemented in this batch:**
  - Export and delivery history now mark retained rows stale only during a first-page refresh, not during ordinary continuation-page loading.
  - A failed first-page refresh retains the visible rows and keeps the stale warning.
  - A failed continuation request preserves the prior stale marker instead of incorrectly declaring the already-loaded history stale.
  - Existing export/delivery rows and continuation cursors remain intact on a failed continuation request, allowing a safe retry of the same page.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** ce9cb07fd490cb44ae3846189cd0136a2f70e0ff (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing stale disclosure and pagination controls are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Inspect Own Reports controller's request generations and state reset paths for any request that can be superseded without clearing its own loading state, then implement the remaining scoped correction.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 198. Prevent stale-snapshot export actions during report loading

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Snapshot Transition and Export Actions.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — date-range snapshot consistency, action-state correctness and prevention of stale report exports.
- **Implemented in this batch:**
  - Signed-download refresh now exits while a new report snapshot is loading.
  - New export creation now exits while a report snapshot transition is active, even though the previous snapshot remains visible during loading.
  - This prevents the user from accidentally creating or refreshing an export against the previous date range while a newer range is being requested.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 814b38ad3c809e58e275b8b1a8937154794caf5d (controller); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing loading/action controls are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Continue Own Reports export lifecycle consistency by isolating the currently selected export download-link response from changes to the selected export, including all success, failure and cancellation paths.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 199. Delivery export switching remains available during loading

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Delivery Audit Interaction.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — selected-export isolation, responsive action state and non-blocking full-page audit interaction.
- **Implemented in this batch:**
  - Delivery-history selection actions remain enabled for a different export while the currently selected export's history is loading.
  - The currently selected export's own action remains disabled during its active request, avoiding duplicate same-page requests.
  - This aligns the view-level control state with the controller's request-generation behavior from Batch 190, allowing a new selection to supersede an older in-flight request.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** d9e7ea6321601053893f14f80d34fd1ea159db10 (view); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing selection button styling and loading indicators are retained; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Review the cleanup-run detail selection controls for the same mismatch between controller supersession support and view-level loading disablement, then align the UI interaction.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 200. Cleanup-run selection controls aligned with request isolation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Own Business / Reports & Analytics / Cleanup Run Audit Interaction.
- **Blueprint alignment:** Master Blueprint Sections 18, 19.12–19.13 and 40.5 — selected-run isolation, duplicate-action prevention and consistent loading affordance.
- **Implemented in this batch:**
  - Both cleanup-run entry points (triage latest-run and alert-linked run detail) now disable only the action for the currently selected run while its request is loading.
  - A different run remains selectable during loading, allowing the controller's request generation to supersede the previous detail request.
  - This prevents duplicate same-run requests while preserving responsive switching between immutable run records.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/reports/presentation/OwnReportsView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 29cfb962dacc7bd9eae1b11ca6a0b29b204ba04d (view); progress handoff commit pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Existing button styling and run-detail loading feedback are reused; no build, runtime, visual or automated verification was performed.
- **Blockers:** None recorded.
- **Next single task:** Move beyond the current Own Reports audit race-condition series and identify the next unfinished P0/P1 item from the Master Blueprint and latest handoff, then begin its implementation without a repository-wide audit.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 201. Own Inventory movement date/type filters with bounded-scope disclosure

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Inventory / Movement History.
- **Blueprint alignment:** Own product-level inventory ledger, read-only movement filtering, bounded source disclosure and bilingual operational UI.
- **Implemented in this batch:**
  - Added movement-type filters for all, purchase and stock adjustment records.
  - Added inclusive ISO date-range filters with validation for invalid dates and reversed ranges.
  - Filters compose with the existing search query and operate only on movement rows already loaded into the screen; the UI explicitly discloses this scope and keeps Load More available to expand the result set.
  - Invalid date drafts are retained in the input fields so the operator can correct them without losing the entered value.
  - Added matching English/Bengali filter labels, scope disclosure and validation copy.
  - Clarified that the current CSV export applies the server-side search query only; screen-only date/type filters are not silently represented as export filters.
  - No inventory quantity, valuation, variant-stock or ledger mutation behavior changed.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 5040dc17e01ca8661a31329065d2665f734ceb6b (controller), 7c5283f0d37f8d8771d7583a17c75c0c542090b9 (typed validation state), ae762c9244eea4789b2d3664111865a18266a176 (view), f82ad0d37c0fb7236b239d463dca984c57e4fe31 (Activity wiring), 7ee0ac5404db59eb1d107a67d609450176809235 and 426813e208630f3ac5789218e19548e9c5027f4e (localized resources), cb00c688bff2e2ee1e80c6700d8dc414a352d14a (draft retention), 3ec9b089b3cb5c6bb214f0fb07ed4e622ef9ef9a and 529d456b7e3411a17bdf792aa7429eb3cdb4201d (CSV scope copy).
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Filter controls and bounded-scope disclosure are implemented; no build, runtime, visual or automated verification was performed.
- **Blockers:** Server-side date/type filters and CSV filter parity remain separate future work; current screen filters are intentionally limited to loaded movement rows.
- **Next single task:** Correct Own Inventory movement CSV truncation disclosure and audit row-count semantics so exports over the 1,000-row server limit cannot be silently represented as complete.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 202. Truthful Own Inventory CSV export truncation metadata

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Inventory / Audited Movement Export.
- **Blueprint alignment:** Own-only inventory movement export, append-only export audit, truthful bounded-result disclosure and immutable product-level stock ledger.
- **Implemented in this batch:**
  - Added a Supabase migration that computes the total number of matching movement records separately from the bounded CSV page and returns row_count, total_count and an accurate truncated flag.
  - The immutable inventory export event continues to record the number of rows actually included in the CSV; its existing 1,000-row constraint remains intact.
  - Added a typed OwnInventoryMovementExport result and mapped the server completeness metadata in the repository.
  - Controller captures the search query at export start and exposes exported/total row counts and truncation state.
  - UI now displays a localized success count or an explicit warning when only the newest 1,000 matching rows were included.
  - Export dialog copy now states that date/type screen filters are not included in the CSV and explains the 1,000-row cap.
- **Changed files:**
  - supabase/migrations/20270101020000_own_inventory_export_truncation_truth.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** 7767f3b878c4a354ca103dd0364743d8d7044376 (migration), 081b2ae2d38b0d09abdadd44c911cb24f5a7daa6 (domain), 945c10cbd58732080eec44932f28ab46d8d4afb3 (repository), 844e7c11c8ffc971cf1f516fa0343276f135141b (controller), cce4b7b388fd54394656e814f1c9daad883a6e53 (view), 2127f0166a4bcf7f458e35527f15e3ba56b64b82 and 4453f5040c96030ed80a9a649e4be54fce9d4e26 (English/Bengali resources).
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Export count/truncation disclosure is implemented; no build, migration execution, database query, runtime, visual or automated verification was performed.
- **Blockers:** Exports remain bounded to 1,000 rows. Multi-page CSV bundling and server-side date/type export filters remain future work.
- **Next single task:** Add an explicit product-level stock reconciliation read model that compares current product stock with the available purchase/adjustment ledger projection, clearly marks missing/incomplete source coverage, and performs no stock mutation or valuation inference.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 203. Own Order Detail private POD evidence download action

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Orders / Proof of Delivery Evidence.
- **Blueprint alignment:** Order-scoped private evidence, authorized attachment access, delivery-attempt evidence lineage and operator recovery.
- **Implemented in this batch:**
  - Added a download action beside each private order evidence attachment in the full-page Order Detail POD section.
  - Reused the existing permission-checked repository/controller download path and Android document-creation flow; no public URL or storage path is exposed.
  - Attachment-specific download failures are displayed beside the affected evidence record.
  - Added matching English/Bengali action labels.
  - Existing attachment selection for POD linkage and immutable delivery-attempt evidence references remain unchanged.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** ff63deb23cec2433f9c108fa6f0824d0f462c7ea (view), d10db6f148641b755d4294296c58a912e35c7d09 (Activity), aa27dc5a232d8b03746ee8313e125b5c2a68d0d1 and c6ec06b47bc30536ea28269cfe9dd348e480df1e (English/Bengali resources).
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Detail-level private attachment download and inline error feedback are implemented; thumbnail/PDF preview remains outstanding. No build, runtime, visual or automated verification was performed.
- **Blockers:** Image thumbnail and PDF first-page preview require a bounded preview path and memory-safe rendering; this batch intentionally adds only the existing authorized download flow.
- **Next single task:** Add safe image thumbnail and PDF first-page preview for private Own Order evidence attachments, reusing authenticated download authorization and enforcing a strict byte-size limit before rendering.
- **Validation:** No build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.


## 204. Own Order private POD image and PDF preview

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Orders / Proof of Delivery Evidence.
- **Blueprint alignment:** Own Order-scoped private evidence, authorized attachment access, operator evidence review, bounded media handling and bilingual full-page detail UI.
- **Implemented in this batch:**
  - Added a preview action for each private order evidence attachment while preserving the existing separate download action.
  - Preview fetch reuses the existing permission-checked downloadOrderAttachment repository/controller path; no public URL, storage path or alternate unauthenticated fetch was introduced.
  - Added JPEG, PNG and WebP image preview with bounds-first decoding and power-of-two sampling to cap the decoded image edge.
  - Added PDF first-page preview using Android PdfRenderer, a cache-only temporary file, bounded page rendering and cleanup on dialog dismissal.
  - Enforced an 8 MB hard limit using attachment metadata before fetching and actual downloaded byte count before rendering.
  - Media decoding, temporary PDF writing and first-page rendering run off the main thread; dialog presentation and bitmap disposal are returned to the UI thread.
  - Unsupported MIME types, oversized files and rendering failures receive explicit localized feedback.
  - Added matching English/Bengali preview labels, image/PDF titles and failure/limit messages.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - 90bf61948129b2d83a0e3f66da91a8d9f791feae (initial preview UI/render path)
  - 1a2b5de6481b038d560e5121c1c37c474a50162f (authenticated Activity callback)
  - a897d7e1a1f40adceb9d14999e167db77522955b (English strings)
  - 9c317a57e41cfdb61c781eb6448c6c5fc545860b (Bengali strings)
  - ea30b4cff69ba5d6a81800f0f4a303cd6f9ac1dc (off-main-thread rendering and cleanup)
  - Progress handoff commit: pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Preview and fallback/download actions are implemented; no build, compile, test, lint, audit, check, verification, CI/workflow or runtime execution was performed.
- **Blockers:** No external business policy blocker recorded. Preview intentionally supports only JPEG, PNG, WebP and PDF up to 8 MB; other evidence remains downloadable.
- **Next single task:** Inspect the Own Inventory product-level current-stock and purchase/adjustment ledger source contracts, then implement a read-only reconciliation projection that reports source coverage gaps without mutating stock or inferring valuation.


## 205. Own Inventory read-only product-level stock reconciliation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Inventory / Stock Reconciliation.
- **Blueprint alignment:** Product-level current-stock visibility, canonical Own purchase/adjustment ledger lineage, truthful incomplete-source disclosure and strict non-mutating reconciliation.
- **Implemented in this batch:**
  - Added authenticated admin_get_own_inventory_reconciliation read model over own_business.products, own_business.inventory_purchases and own_business.inventory_adjustments.
  - The projection reports per-product current stock, purchase count/latest purchase time, adjustment count/latest adjustment stock snapshot/time and a conservative reconciliation status.
  - Explicit statuses distinguish latest adjustment anchor match, stock mismatch, missing adjustment anchor and a purchase newer than the latest adjustment (therefore inconclusive).
  - Every product is explicitly marked opening_balance_verified=false; the report never treats a latest adjustment match as proof of complete ledger coverage.
  - Added summary counts and product-level detail rows to the Own Inventory screen, including manual refresh, loading/error states and English/Bengali copy.
  - Repository access uses the existing authenticated Supabase gateway and a permission-checked SECURITY DEFINER read-only RPC.
  - No stock, purchase, adjustment, valuation, or ledger data is mutated; no opening balance or purchase stock transition is inferred.
- **Changed files:**
  - supabase/migrations/20270101030000_own_inventory_read_only_reconciliation.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - fc202389df2f3567ddc5a51ec1c161e3d57adf7e (read-only SQL projection)
  - 0c257ee1ab4ee9ae6413927b80131f511470f227 (domain contract)
  - 1a0fe419374afd6d7542f59086b6c56ed30f9ac7 (authenticated repository)
  - 7ba72a005e09c1c3a4dd39500d8d71bc64c3459d and 6ff663a53d1df6a252ad9f72b92d5d004a301153 (controller state and refresh lifecycle)
  - 3b73da7b9cbbd97c350d6ad6519bbd40ced2b7a3 (reconciliation UI)
  - ab2bbb4e79c67b285f9ba72f63d605081dcc72ce (Activity wiring)
  - 68f9de151269ae988357e7acfc10af1932d5f1c7 and c3ead284a3c38931ae97f91e6c9ceb242f16fdcb (English/Bengali resources)
  - Progress handoff commit: pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Read-only reconciliation panel, per-product statuses, conservative source coverage disclosure and localized refresh/error states are implemented. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed.
- **Known limitations:** Purchase rows do not contain stock-before/stock-after snapshots and the canonical history does not establish a trusted opening balance. Accordingly, the report marks opening balance unverified for every product; a matching latest adjustment anchor is not represented as full ledger reconciliation.
- **Next single task:** Inspect the Own Inventory movement RPC and export RPC contracts for server-side date/type filtering parity, then implement bounded server-side filters with export audit metadata that exactly describes the applied filter set.


## 206. Own Inventory server-side movement filters and CSV audit parity

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Inventory / Movement History and Audited Export.
- **Blueprint alignment:** Consistent search/type/date filtering across paginated movement history and CSV export, bounded exports, immutable export audit metadata and canonical Own-only ledger scope.
- **Implemented in this batch:**
  - Added overloads for the authenticated Own inventory movement and export RPCs with search, movement type, inclusive from/to dates and bounded pagination/export limits.
  - Both RPCs query canonical own_business product, purchase and adjustment tables and enforce the existing product-management permission check.
  - Movement history now applies filters on the server before offset/limit pagination; the client passes the current search/type/date snapshot with every page request.
  - Search and filter changes refresh the first server-filtered page and reset its offset; request generations prevent older page/initial-load responses from overwriting newer filter results.
  - CSV export now receives the same search/type/date filter set as the movement screen and retains the existing 1,000-row cap plus accurate total/truncated response metadata.
  - Extended the append-only inventory export audit with movement_type, from_date, to_date and a digest of the complete filter set. The audit continues to store the actual exported row count and does not store raw search text.
  - Updated English/Bengali UI disclosure and export dialog copy to state that server-side search/type/date filters apply to both history and CSV.
  - No stock, purchase, adjustment or valuation mutation was added.
- **Changed files:**
  - supabase/migrations/20270101040000_own_inventory_server_side_filters.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - c2eec4b4f8de4f0a6e076717d23472861322ecce (SQL filtered movement and export RPC overloads plus audit metadata)
  - 54447d8b946e754dcf6bea2c8fb132bf5ab07099 (domain repository contract)
  - 4531728f2dabfcbe2b383ddefa5d54347c635b38 (authenticated repository filter arguments)
  - 2b84323f19b0b3566a68752102a45ab23f52a533 and 3c571dc92452f0c59374d722685264528ba43c03 (controller server filtering and request isolation)
  - 7a29797a7013967d505016631d40f4c20f7afa6d (pagination generation isolation and controller formatting correction)
  - c426a893074365f53c76699490d3c59785b78a2d, 12828127f311dd5ab223ce33a19a334bdbe5b508, b2ab480ae3c3b02f2309114d7a756fd874bcc839 and 1fe337a8b22184689994e95e85e7e0744adb9199 (English/Bengali filter and export disclosure copy)
  - Progress handoff commit: pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Server-filtered paging, filter-aware CSV export, explicit inclusive-date/type semantics and audit filter digest are implemented. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed.
- **Known limitations:** CSV remains bounded to the newest 1,000 matching movements. A multi-file export or queued background export is not included.
- **Next single task:** Inspect Own Purchase and Procurement receiving workflows for any path that changes product stock without creating the canonical inventory purchase event, then close only the proven ledger-lineage gap without changing purchase approval or stock authorization rules.


## 207. Own GRN accepted-quantity to inventory purchase ledger provenance

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Goods Receipt / Inventory Ledger Lineage.
- **Blueprint alignment:** Accepted-only stock increment, traceable goods receipt inspection, canonical Own inventory purchase ledger and read-only reconciliation source coverage.
- **Implemented in this batch:**
  - Added nullable source_receipt_item_id to the canonical Own inventory purchase ledger with a restrictive FK and a unique partial index.
  - Updated the goods-receipt inspection transaction so every newly accepted receipt line increments Own stock and writes exactly one canonical inventory purchase event carrying that receipt-item provenance link.
  - Rejected quantities still do not affect stock and do not create purchase ledger events.
  - The inspection flow retains its receipt-level lock, per-line lock, full accepted/rejected quantity accounting, inspection status update and procurement audit event.
  - Extended the read-only stock reconciliation projection with accepted GRN line counts and missing source-link counts at product and aggregate level.
  - Added a distinct reconciliation status for products with accepted GRN lines lacking a linked canonical purchase ledger event; legacy rows are not guessed or automatically backfilled.
  - English/Bengali reconciliation UI now discloses accepted GRN line counts and missing provenance links, and highlights this coverage gap.
- **Changed files:**
  - supabase/migrations/20270101050000_own_grn_inventory_purchase_provenance.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - e3575137e5216d80be454a691bb8778d34b6388b (GRN source linkage and reconciliation projection)
  - b7c634ca4cf605c4412bba286cfa1e84392e337e (domain provenance fields)
  - 1fd7c5d67e4727dcb6ba36f702c14183c91cc22d (repository mapping)
  - b85b986676ee18f8d62d0b85974671322eeb870c and 41fefdc3a671e9c98c681fb0502a214a7cc1afe1 (reconciliation UI and warning state)
  - 7054e3ca0afa91ef7bd0fc817f79ebcd74d4b4cd and 866a589fb251f2b956555fe3791d5873044e662f (English/Bengali resources)
  - Progress handoff commit: pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. New receipt-item provenance and legacy coverage gap disclosure are implemented. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed.
- **Known limitations:** Existing accepted GRN lines predate the source link and are deliberately reported as unlinked; no unsafe matching by note text, date, quantity or product was attempted. Historical reconciliation remains explicitly incomplete until a separately approved evidence-backed backfill exists.
- **Next single task:** Continue the Own Business P1 blueprint queue by inspecting the finance expense-to-accounting posting lifecycle for a confirmed gap in immutable source linkage or duplicate-post prevention; do not change financial balances without a proven transaction contract.

## 208. Own Expense approval and accounting journal linkage

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Expense Lifecycle and Accounting Source Lineage.
- **Blueprint alignment:** Own-only expense ownership, approval-aware accounting, immutable source linkage, balanced double-entry journal, duplicate prevention, append-only audit and reversal traceability.
- **Implemented in this batch:**
  - Extended the isolated Own expense record with expense date, controlled lifecycle status, reviewer/submission metadata and a unique journal reference. Existing rows are retained as draft and receive their original created date; no historical expense is automatically posted or mapped.
  - Added append-only expense lifecycle events and immutable-history enforcement.
  - Added submit and maker-checker review RPCs; the original recorder/submitter cannot approve or reject the same expense.
  - Added an approved-expense-to-journal draft RPC requiring an open accounting period, an active expense debit account and an active asset/liability offset account. It creates a balanced two-line journal in the same transaction and links it to the source expense.
  - Enforced one journal per expense through row locking, source uniqueness and a unique expense journal link. No retry can create a second journal for the same expense.
  - Added read-only expense history including lifecycle events and linked journal summary.
  - Added journal-status synchronization so posting/reversing the linked accounting journal updates the expense lifecycle and appends the corresponding event.
  - No automatic account mapping, cash movement, payment execution, expense amount mutation, historical backfill or automatic journal posting was introduced.
- **Changed files:**
  - supabase/migrations/20270101060000_own_expense_accounting_posting_lifecycle.sql
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - cab53c39944dfca743b72bc0b6aec6d008e9188f (expense lifecycle, review controls and journal linkage)
  - Progress handoff commit: pending.
- **UI/UX status:** CODE_WRITTEN_NOT_TESTED. Backend lifecycle contracts are added; the existing Android expense screen still uses the legacy create/list contract and does not yet expose submit, review, journal preparation or history actions. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed.
- **Known limitations:** Legacy expenses are classified as draft for safe manual review; no inferred accounting treatment is applied. Journal preparation creates a draft only; the existing accounting journal approval/posting workflow remains the only route to ledger posting. The app UI/repository contract integration is pending.
- **Next single task:** Integrate the new Own expense lifecycle RPCs into Kotlin domain/repository/controller and the bilingual expense UI, including explicit expense status, review reason, account/period selection for journal preparation and append-only history; preserve existing pagination and do not auto-post journals.

## 209. Own Expense lifecycle Kotlin integration and bilingual review UI

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Expense Lifecycle and Accounting Source Lineage.
- **Blueprint alignment:** Own-only expense approval workflow, maker-checker separation, immutable lifecycle history, source-linked balanced draft journal, duplicate prevention and no automatic posting.
- **Implemented in this batch:**
  - Added typed Kotlin lifecycle contracts for expense history events, linked journal summary and lifecycle detail.
  - Extended the existing Own Finance Supabase repository adapter with authenticated calls to the four lifecycle RPCs: history, submit, review and draft journal creation.
  - Added explicit validation for expense IDs, decision values, journal date, account/period identifiers and reason lengths.
  - Added uncertain journal-write outcome handling. An ambiguous network result triggers history reconciliation and is not blindly retried.
  - Added controller state and actions for lifecycle detail, submit, maker-checker approve/reject and journal preparation; successful state transitions refresh the expense page and lifecycle history.
  - Added bilingual expense lifecycle detail UI with status, reviewer reason, append-only event history, linked journal summary, submit/review actions and draft journal preparation.
  - Kept journal posting outside this flow. The UI explicitly states that journal creation produces a draft only; posting remains in the Accounting workflow.
  - Existing expense creation, cursor pagination, CSV export, collections, supplier payables and other finance flows were retained.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpenseLifecycle.kt (new)
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - 17cab60df9a09e56dce58d25209ff90d60cb5c0e (lifecycle domain contracts)
  - 563bfd8ea49f0ad6c8eeba5fb08b5565821cf3ea (Supabase lifecycle repository integration)
  - ef36376e9b9ab6972e36f854f05b267c3a5e2fdc (uncertain journal outcome contract)
  - fab9b4c8f1a1c94edd435fe16a08369136f5d8b4 (controller lifecycle state/actions)
  - bebb3428d66ca67cefaf05ffafbbdf11db20bd7a and 85c967d89ac6f522bfd41d9c9845871916f220b4 (bilingual lifecycle UI and rendering correction)
  - c2aeb68c2553b40f1956676f7b8ff28fbe20e4e2 (Activity wiring)
  - a5e6a42f5d760e79121c325153a6a6563a62f295 and 12daa92fd992cc1b238d0bdd79950b12adc2bd31 (English/Bengali resources)
  - Progress handoff commit: pending.
- **UI/UX and integration limitations:** Accounting period and chart-of-account identifiers are currently entered as IDs in the journal-preparation dialog; a governed selector backed by existing Own Accounting read contracts remains a follow-up. The lifecycle detail is opened from each expense card within the full-page Finance screen. No account mapping is inferred.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed, as required by CODE ONLY policy.
- **Next single task:** Inspect the existing Own Accounting repository/controller contracts for open accounting periods and active chart-of-account lists, then replace manual journal UUID entry with permission-checked, source-backed period/account selectors without changing the journal creation RPC or posting lifecycle.


## 210. Own Expense governed accounting selectors

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Expense Lifecycle and Accounting Source Lineage.
- **Blueprint alignment:** Use the existing Own Accounting chart-of-accounts and accounting-period read contracts; preserve Own-only financial ownership, explicit account choice, open-period governance, balanced draft journal creation and no automatic posting.
- **Implemented in this batch:**
  - Reused the existing `OwnAccountingRepository.fetchAccounts()` and `fetchPeriods()` read contracts through the existing Own Accounting controller; no duplicate RPC, schema or account source of truth was introduced.
  - Finance workspace now loads the Own accounting selector data and streams the latest account/period state into the Expense view.
  - Replaced manual period/account UUID text entry with typed selection controls.
  - Period selector exposes only `open` accounting periods and shows code, name and date range.
  - Expense debit selector exposes only `active` accounts of type `expense`.
  - Offset selector exposes only `active` accounts of type `asset` or `liability`.
  - Journal date must parse as ISO date and fall within the selected open period; expense and offset accounts must differ; the journal reason must contain at least 10 characters.
  - Added loading, unavailable-configuration, date-range and distinct-account feedback in English and Bengali.
  - Existing authenticated `admin_create_own_expense_journal` RPC and its source-link, balanced two-line draft, duplicate prevention and no-auto-post behavior remain unchanged.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - `6f1ecfa24c9a37c405cc17c0845b4934426f3760` (typed selector UI and input constraints)
  - `5f5a636c5eb6afddb11df9a91c94d964575f18a5` (English copy)
  - `f63492b84c6d127cb0ca9b92c60c32d16fcbc009` (Bengali copy)
  - `8231db44b78a8b40cc251173720b89b96224124c` (Activity data loading and state wiring)
  - Progress handoff commit: pending.
- **UI/action traceability:** Expense detail → Prepare Journal opens the governed selector dialog; period/account controls are source-backed, date and account rules are enforced before invoking the existing journal action; Cancel has no side effect; Save calls only the existing draft-creation action. Loading and missing-option states are explicit. No journal post action is exposed here.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed, as required by CODE ONLY policy.
- **Known limitations:** This batch consumes the existing authenticated Own Accounting list RPCs. It does not introduce account mapping or alter chart-of-account/period administration. The account/period list is refreshed when Finance is opened; manual refresh remains available through the Accounting screen.
- **Next single task:** Inspect the expense journal preparation lifecycle for date/account selection refresh races and ensure the dialog cannot submit stale option IDs after the Accounting state changes; then continue the next Own Business P1 finance/accounting item from the Blueprint.


## 211. Own Expense journal selector stale-option protection

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Expense Lifecycle and Accounting Source Lineage.
- **Blueprint alignment:** Governed Own chart-of-account and accounting-period selection, stale-data disclosure before financial mutation, immutable expense-to-journal source linkage and no automatic journal posting.
- **Implemented in this batch:**
  - Added a deterministic fingerprint over the currently loaded Own chart accounts and accounting periods, including IDs, status/type and display/date attributes.
  - The expense journal dialog captures the option fingerprint when opened and refuses submission if the accounting options are loading, unavailable or have changed before Save.
  - A stale dialog is dismissed and the user receives localized guidance to reopen it and review the current options; no journal RPC is called from that stale selection.
  - The dialog now also refuses to open when the latest accounting-option load has an error, rather than silently using retained stale lists.
  - Existing server-side journal validation, balanced draft creation, source uniqueness, and the Accounting workflow's posting controls remain unchanged.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - 4f3ef5a5b40befe0cd573b88659f974a15d7afda (selector freshness guard)
  - 311c57110ddf855fbcf2a0b0d3707117a5e1a730 (English stale-option message)
  - 09c415618f541119ea724c6e7b033b0e09c81fce (Bengali stale-option message)
  - Progress handoff commit: pending.
- **UI/action traceability:** Expense lifecycle → Approved → Prepare Draft Journal → governed period/account selectors → Save. Save invokes the existing action only while the current option set is available and matches the dialog snapshot. Cancel remains side-effect free. Loading/error/stale states have explicit feedback.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed, as required by CODE ONLY policy.
- **Known limitations:** Freshness is scoped to the latest accounting state emitted to the Finance view; the existing server-side RPC remains authoritative and must continue enforcing period/account status at mutation time.
- **Next single task:** Inspect the Own Accounting period lock/reopen RPC and journal read contracts for existing period-close blocker coverage; then implement a read-only, source-backed period-close readiness summary for unposted or pending journals without changing lock/reopen authorization or posting rules.

## 212. Own Accounting period-close readiness and journal blocker disclosure

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Accounting Period Governance.
- **Blueprint alignment:** Own-only accounting ownership; read-only source-backed close readiness; pending journal review disclosure; preserve server-side lock/reopen authorization and immutable journal lifecycle.
- **Implemented in this batch:**
  - Added an authenticated, read-only period-close readiness RPC scoped to Own Business finance permissions.
  - The projection returns per-period counts for draft, submitted, approved, rejected, posted and reversed journals, plus the exact close-blocker count and a lock-eligibility indicator.
  - The blocker definition mirrors the existing server lock RPC: submitted and approved journals block period locking. Draft journals are separately disclosed but are not misrepresented as current server-side blockers.
  - Added typed Kotlin readiness contracts, authenticated repository mapping and controller loading state.
  - Added per-period readiness cards to the Accounting Control Center, including blocker counts, status breakdown and read-model timestamp.
  - No period lock/reopen rule, journal approval/posting behavior, financial balance, or journal mutation path was changed.
- **Changed files:**
  - supabase/migrations/20270101070000_own_accounting_period_close_readiness.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/domain/OwnAccountingContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/data/SupabaseOwnAccountingRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - b59e535910614cd55d6a7994b61fd844fee8e8b0 (read-only readiness RPC and permissions)
  - e11e5beeee871d091629cece1f12e40e78975baa (domain contract)
  - 84d0160bad6a35b0b2a462c1b8c8aa83f84a2b80 (repository mapping)
  - 2109ed6a872dbf5bdaf722548e24625ebe196074 (controller state/loading)
  - ffa3b94e3cbb73226a523e9c0a1dfdd14b9472c7 (readiness UI)
  - Progress handoff commit: pending.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime execution was performed, as required by CODE ONLY policy.
- **Known limitations:** The readiness projection is informational and read-only. The existing server-side period-lock RPC remains authoritative and independently rechecks pending journal statuses at mutation time. The UI does not imply that a read-model snapshot guarantees a later lock will succeed.
- **Next single task:** Continue Own Business P1 accounting governance by inspecting the journal review/posting and period lock lifecycle for a missing immutable close/reopen audit linkage; implement only a source-backed audit/read-model gap without weakening maker-checker, lock authorization or journal posting controls.


## 213. Own Accounting period lock/reopen append-only audit linkage

- **Updated at:** 2027-01-01 02:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Accounting Period Governance.
- **Blueprint alignment:** Own-only accounting ownership; immutable audit trail; maker-checker period reopen; source-linked lifecycle evidence; server-side Finance authorization.
- **Implemented in this batch:**
  - Added an Own-only append-only accounting period event store with period, actor, source record, prior/new status, reason and timestamp linkage.
  - Added database triggers to capture period creation, lock and approved reopen transitions, plus reopen request submission and approval/rejection transitions. Events are written in the same transaction as the owning lifecycle mutation.
  - Added an immutable-event guard that rejects update/delete attempts and withheld direct table access from application roles.
  - Added an authenticated Finance-permission read RPC returning a bounded, newest-first audit timeline with period labels and source identifiers.
  - Added typed Kotlin audit-event contracts, authenticated repository mapping and controller loading state.
  - Added period-scoped audit timeline rendering in the Own Accounting Control Center, including event type, status transition, reason, actor and timestamp.
  - Existing period lock blocker policy, controlled reopen request/reviewer separation, journal approval/posting, and ledger mutation paths were not changed.
- **Changed files:**
  - supabase/migrations/20270101080000_own_accounting_period_audit_linkage.sql (new)
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/domain/OwnAccountingContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/data/SupabaseOwnAccountingRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingView.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - e415a90672248e77c049b2b496f8566b708f4d99 (initial period audit migration)
  - cc2a6e1aeba7d3fb54ee8d3c1b89bcf6c956b3a5 (constrain event capture to supported lock/reopen transitions)
  - e519529a764a103247fb863b617873d12a1ae416 (domain audit event contract)
  - c852cf98229afaf02d597f43e7f15f9ec4afc1ae (repository read mapping)
  - 6ffad521fc0adfbc97b274ce9eeaa2669eabdd05 (controller state integration)
  - edf3a023dcdf537e907e6333458d2181714a650d (period audit timeline UI)
  - Progress handoff commit: pending.
- **UI/action traceability:** Accounting Control Center → Accounting Periods → Period audit timeline. Timeline is read-only; no audit event mutation action is exposed. Period lock and reopen controls continue to call the existing server-authorized RPCs.
- **Known limitations:** Audit capture begins when this migration is applied; historical period/reopen transitions are not backfilled or inferred. No migration execution, database query, build, compile, test, lint, audit, check, verification, CI/workflow or runtime operation was performed, as required by CODE ONLY policy.
- **Next single task:** Integrate the existing journal lifecycle event array returned by `admin_get_own_journal_detail` into the Kotlin journal detail contract, repository mapping and full-page Journal Detail UI; preserve immutable event history and do not change journal approval/posting behavior.


## 214. Own Accounting Journal Lifecycle Audit Timeline Integration

- **Updated at:** 2027-01-01 02:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Journal Lifecycle and Auditability.
- **Blueprint alignment:** Own-only accounting ownership; immutable journal lifecycle history; authenticated Finance read contract; maker-checker approval and posting controls remain authoritative.
- **Implemented in this batch:**
  - Confirmed the existing `admin_get_own_journal_detail` RPC already returns the journal's `events` array from the Own-only `journal_events` table, ordered newest-first. No duplicate event store, migration, RPC or mutation path was added.
  - Added a typed Kotlin `OwnJournalEvent` contract carrying event ID, event type, actor ID, reason and timestamp.
  - Extended the existing journal detail repository mapping to consume the RPC's event array while retaining the existing line-item mapping and authenticated RPC boundary.
  - Added independent journal-detail loading/error state and request sequencing so a slower response for a previously selected journal cannot overwrite the latest selected journal detail.
  - Expanded the Journal Detail panel with journal metadata, line descriptions and a read-only lifecycle timeline for creation, submission, approval, rejection, posting and reversal.
  - Added English and Bengali resource labels for event types, actor, reason, loading and empty-history states.
  - No journal lifecycle mutation, approval, posting, reversal, ledger or period-lock behavior was changed.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/domain/OwnAccountingContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/data/SupabaseOwnAccountingRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Domain contract, repository mapping, controller state, resources and UI commits are recorded in the Git history above this handoff.
  - Progress handoff commit: pending.
- **UI/action traceability:** Accounting Control Center → Journal Entries → Journal Detail. Selecting a journal loads the existing authenticated detail RPC; the detail panel displays its immutable lifecycle event history. The timeline exposes no edit/delete action.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Known limitations:** Existing historical events are shown only to the extent already recorded in `own_business.journal_events`; this batch does not backfill events or infer missing actor/reason data. Actor is displayed as the stored actor UUID because no approved actor-directory projection is part of this journal detail contract.
- **Next single task:** Continue Own Business P1 finance/accounting by inspecting the existing journal lifecycle event capture and source-lineage contract for any remaining read-only audit disclosure gap; preserve immutable event history, maker-checker separation, posting controls and the existing authenticated detail RPC.

## 215. Own Accounting Journal Source and Reversal Lineage Disclosure

- **Updated at:** 2027-01-01 03:10 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Journal Source Lineage and Auditability.
- **Blueprint alignment:** Own-only accounting ownership; explicit source references; immutable journal lifecycle; linked reversal provenance; finance-authorized read-only disclosure; no cross-feature ledger mutation.
- **Implemented in this batch:**
  - Extended the existing authenticated admin_get_own_journal_detail read projection without creating a parallel journal detail RPC or changing any journal write workflow.
  - Added a typed source_reference projection with explicit linked, missing and unresolved states. Empty source fields are disclosed as missing; unsupported non-empty source types retain their exact source type/ID and are disclosed as unresolved rather than guessed.
  - Added a source resolver for own_expense journals that returns the linked Own expense ID, title, lifecycle status, amount, expense date and linked journal ID. The resolver only accepts a valid UUID and an existing Own expense row.
  - Added a source resolver for journal_reversal entries using the existing reversal_of relationship and source ID; no source record is fabricated when the original journal cannot be resolved.
  - Added a read-only related-journal projection for both directions: reversal → original and original → reversal.
  - Enriched existing lifecycle timeline rows with related journal ID/number where the database relationship is explicit. The UI can navigate to the linked journal detail from the related-record section or the corresponding timeline event.
  - Added an explicit navigation action from a linked Own expense journal to the existing Own Finance expense lifecycle detail. It reuses the existing Finance feature/controller rather than directly reading another feature's private repository or state.
  - Added English and Bengali disclosure labels and repaired the existing dangling unlinked-GRN string placement so both resource files retain their closing resources element.
  - No journal, expense, event, posting, approval, reversal, period-lock or ledger record is mutated by this read-only lineage feature.
- **Changed files:**
  - supabase/migrations/20270101090000_own_journal_source_lineage_read_model.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/domain/OwnAccountingContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/data/SupabaseOwnAccountingRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Read-only source/reversal lineage RPC: 2f0164f2c4e2c247c91db794013ebaf48999ba97
  - Domain contracts: fd2cf1707269c90fda1b01d8eb9c5f15d65a83dd
  - Repository mapping: 18fec8b9fe9f84ce2ccba966d284613a39619a6c
  - Journal source/related-record UI: febecd77c42b17e3f6ef6dc7f27845e9827da9b6
  - Expense source navigation: 74aa2e80adcf479c198a5b276eed30f36247f901
  - English resources: b057695581253deca2527a50c059a8437d5fce78
  - Bengali resources: 2627092b09f8c52714848a752fd56fb143bcc0bc
  - Progress handoff commit: pending.
- **UI/action traceability:** Accounting Control Center → Journal Entries → Journal Detail → Source Reference / Related Journals / Lifecycle Timeline. Own expense source opens the existing Finance expense lifecycle detail. Original/reversal links open the selected journal detail through the existing journal-detail action. All source and event projections are read-only.
- **UI/UX status:** PARTIAL_UI_UX — source and related-record disclosure, navigation actions and bilingual copy are implemented; no visual verification was performed and broader responsive/accessibility refinement remains.
- **Known limitations:** Only the existing explicit source types own_expense and journal_reversal are resolved to native records. Other source types remain visible but unresolved until their owning Own feature exposes a supported read contract. Empty source fields are disclosed; historical source data is not backfilled or inferred. Historical journal events remain limited to events already stored in own_business.journal_events.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Continue Own Business P1 accounting source lineage by identifying the concrete source_type values used by existing Own Business journal creation paths and adding read-only resolvers only for source records with an established owner contract; do not infer or backfill missing historical references and do not change journal posting or ledger mutation policy.

- **Batch 215 resource follow-up:** The pre-existing unlinked-GRN disclosure string was preserved and moved back inside the resources root after adding the new journal lineage labels. Final resource commits: English `8b22aa772ba03996a474738de34ddbe8887f9762`; Bengali `8f4d414379fd62905f94bfc9123659cfcc06eb42`.

## 216. Own Accounting journal source-reference state clarity

- **Updated at:** 2027-01-01 03:21 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Finance / Journal Source Lineage and Auditability.
- **Blueprint alignment:** Own-only finance ownership; source references are disclosed without inventing historical links; immutable journal and ledger lifecycle remain unchanged.
- **Implemented in this batch:**
  - Reviewed the established Own journal creation paths: generic manual journal drafts carry no source reference; approved expense journals use `own_expense`; reversal journals use `journal_reversal`.
  - Kept the two supported native resolvers unchanged. No purchase/GRN/order source resolver was invented because the inspected Own flows do not establish a journal source contract for those records.
  - Split the previous ambiguous empty-source/missing-record state: `not_provided` now means both source fields are empty; `missing_record` means a supported source type/ID exists but its expected source row cannot be resolved.
  - Updated the journal detail UI to render the no-reference state neutrally and dangling supported references as an explicit warning; unsupported non-empty types remain unresolved.
  - Added English and Bengali labels. No journal source metadata, journal, event, approval, posting, reversal or ledger row is mutated.
- **Changed files:**
  - supabase/migrations/20270101100000_own_journal_source_reference_state_clarity.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/accounting/presentation/OwnAccountingView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Migration: 64081e329bebcf395441261459f588eae8db5b38
  - UI: 271921b86856d1f0b6b9a1f491b885d7182c104c
  - English resources: 4254d7f8682f080879c6d0aebdc4e772eea64cff
  - Bengali resources: 7b8d365f0e8afc915f7e9387c7f04f2f932db01a
  - Progress handoff commit: pending.
- **Known limitations:** A source-less journal cannot be classified as manually entered versus historical using the current persisted contract; the UI therefore reports only that no source reference was supplied. Historical source references are not backfilled. No test/build/compile/lint/check/audit/verification or runtime/database operation was performed, as required by CODE ONLY policy.
- **Next single task:** Continue Own Business P1 finance source lineage by inspecting existing Own purchase/GRN and order financial workflows for an explicitly established journal linkage contract; add a resolver only if a concrete source_type and owning read contract already exist. Do not create journal mappings or alter posting/ledger policy.


## 217. Own Accounting journal source contract audit — Purchase, GRN and Order

- **Updated at:** 2027-01-01 03:21 +06:00 (Asia/Dhaka)
- **Status:** SOURCE_CONTRACT_AUDIT_COMPLETE_NO_SAFE_RESOLVER
- **Phase/Epic:** P1 — Own Business / Finance / Journal Source Lineage and Auditability.
- **Blueprint alignment:** Own-only feature ownership; source references must follow an established owner/read contract; no inferred historical links or cross-feature private repository access.
- **Inspected source contracts:**
  - `admin_create_own_journal_entry` accepts generic optional `p_source_type`/`p_source_id`; the generic manual-journal path does not establish a canonical Purchase, GRN or Order source type.
  - The approved-expense posting workflow explicitly creates `own_expense` references. The reversal workflow explicitly uses `journal_reversal`. These are the only concrete source types established by the inspected journal creation paths.
  - Own procurement creates Purchase Requisition, Purchase Order and GRN records through its own RPCs. Accepted GRN lines create canonical `inventory_purchases` rows with `source_receipt_item_id` provenance under the dedicated GRN inventory-provenance migration. This is an inventory-purchase lineage contract, not a journal source contract; no journal entry or journal source_type is created by those flows.
  - Own Order lifecycle and its financial collection/refund/fulfilment projections use their own order and cash/collection/refund records. The inspected Own Order repository and migrations do not create journal entries or assign a journal source_type/source_id.
  - Own supplier payable approval/payment events are tied to supplier invoice/payable records. They do not establish a journal reference contract.
- **Implementation decision:** No Purchase, GRN, Order or supplier-payable journal resolver was added. Doing so would fabricate a source_type or treat inventory provenance as accounting linkage. Existing `own_expense` and `journal_reversal` resolvers remain unchanged; unsupported non-empty source metadata continues to render as unresolved.
- **Changed files:**
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHA:** `e04b7ecb6ffa15468cf812786689eb80fe4057f0`.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed. This batch was a source-contract inspection only.
- **Known limitations:** The generic manual-journal RPC accepts caller-supplied source metadata without a constrained source-type registry. No new source type is inferred from Purchase, GRN, Order or payable records. Establishing future accounting linkage requires an explicit owning-feature command/read contract and approved posting semantics.
- **Next single task:** Inspect the Own supplier-payable subledger's invoice approval, payment-event and immutable audit lifecycle for a concrete missing Finance read-model or audit disclosure; preserve its existing separation from journal posting and do not invent automatic accounting entries or payment execution.

## 218. Own Supplier Payable detail and immutable event-history disclosure

- **Updated at:** 2027-01-01 03:21 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Supplier Payable Auditability.
- **Blueprint alignment:** Own-only procurement/finance ownership; payable snapshot and append-only event history; authenticated Finance read contract; no automatic payment execution or journal posting.
- **Implemented in this batch:**
  - Reused the existing authenticated `admin_get_own_supplier_payable_detail` RPC; no duplicate SQL function or schema was introduced.
  - Added typed `OwnSupplierPayableDetail` and `OwnSupplierPayableEvent` contracts, including actor, reason, reference, payment channel, external reference, request ID and event timestamp.
  - Added repository detail mapping for the existing payable snapshot and its append-only event array.
  - Added a controller detail-loading state with request sequencing so a late response for a previously selected payable cannot replace the latest selection; permission-denied and cancellation states are handled separately.
  - Added a View Details action to each approved payable row and a full detail panel showing invoice/vendor snapshot, total/paid/outstanding amounts, due date, record actor/update metadata and immutable event history.
  - Added localized labels for all currently supported event types: invoice approval, payment recorded, credit note, reversal and adjustment. The UI remains read-only; it does not add a payment, credit-note, adjustment or reversal action.
  - Preserved the server-side payment RPC's idempotency, transaction and outstanding-balance checks. No payable amount/status, supplier invoice, payment, accounting journal or ledger row was changed.
- **Changed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Domain detail/event contracts: `61761acb3d67aa24ad2cf2386a03381f24a7157a`
  - Repository detail mapping: `b6bd9ecebc7ffb8c6d4316c31c3821932f24c667`
  - Controller detail state and stale-response guard: `b66bb78fcb87aad7112b46c3895d8dd9c6f3150f`
  - Payable detail UI: `e79561ce63bad27878ba5efd4076c487e7d45ae7`
  - Workspace action routing: `4ce045c309933eadc101d40c646440468eed3153`
  - Localized event labels: `1dacb25d83e88291eddb92b6c289c4f3c50798c1`
  - Audit metadata UI: `9edbbca11292b2d22827925dc6811f581daead63`
  - English resources: `6921e399f0ecdff8ad4dbe7e9e7300ff472156ec`
  - Bengali resources: `abc4de11d3e81dffe911b22e4d3362b4d46a8139`
  - Progress handoff commit: pending.
- **UI/action traceability:** Own Business → Purchases/Procurement → Approved Supplier Payables → View Payable Details → read-only payable snapshot and event history. No write action is exposed from this detail surface.
- **Known limitations:** Detail read model exposes only events currently stored in `supplier_payable_events`; no historical event backfill or actor-directory lookup is added. The detail's overdue-day display is not recomputed from client time; list projection remains the source for overdue-day count. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by CODE ONLY policy.
- **Next single task:** Add a server-backed, read-only payable payment-event reconciliation projection comparing the stored `paid_amount` with the sum of append-only `payment_recorded` events; disclose any mismatch without mutating payable balances, payment events or accounting journals.

## 219. Own Supplier Payable payment-event reconciliation projection

- **Updated at:** 2027-01-01 03:21 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Supplier Payable Reconciliation.
- **Blueprint alignment:** Read-only financial reconciliation; source-backed immutable payment events; no payable balance mutation, payment execution or journal posting.
- **Implemented in this batch:**
  - Added a new additive migration replacing the existing Finance-authorized payable detail projection with an additional `payment_reconciliation` object.
  - The server projection calculates recorded-payment event total, event count, delta against stored `paid_amount`, and a boolean reconciliation result from the append-only `payment_recorded` events.
  - Stabilized payable event ordering by `created_at DESC, id DESC` for deterministic history display.
  - Added typed Kotlin mapping for the reconciliation summary and displayed a clear reconciled/mismatch state in the payable detail panel.
  - Kept the reconciliation informational only. It does not repair, rewrite or reverse payable balances/events and does not create accounting journals.
- **Changed files:**
  - supabase/migrations/20270101110000_own_supplier_payable_payment_event_reconciliation.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Read-only SQL reconciliation projection: `af498923ca8e6e4e0d4032f96000310dab274962`
  - Domain contract: `902fa0245a6016dd98c3326287ba878334e8048d`
  - Repository mapping: `8ed1fbab5894e19e99bfa322bfa0a53cb9941324`
  - Reconciliation UI: `dda829ce936302e3ab4a76a1c7a3fe472039a000`
  - English resources: `0ae88ad39e17a2e7f14c84c574f30989a1c3abf3`
  - Bengali resources: `291f34ad919ab8bb2de9ab04ebb86be4e050c2a4`
  - Progress handoff commit: pending.
- **Known limitations:** This compares the current stored payable `paid_amount` with the sum of payment events currently present. It does not backfill historical events or assume credit-note/adjustment/reversal effects as payment totals. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed.
- **Next single task:** Inspect Own supplier payable payment idempotency for complete request-payload binding; ensure a reused request ID cannot silently accept a materially different audit reason while preserving exact retries and existing transaction behavior.

## 220. Own Supplier Payable payment idempotency audit-payload binding

- **Updated at:** 2027-01-01 03:21 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Supplier Payable Payment Integrity.
- **Blueprint alignment:** Idempotent financial mutation; immutable actor/reason evidence; authenticated Finance authorization; exact retry behavior; no duplicate payment or payable mutation.
- **Implemented in this batch:**
  - Added an additive migration replacing the existing Own supplier-payable payment RPC implementation while retaining its request ID uniqueness, payable row lock, transaction boundary, channel/reference validation and outstanding-balance enforcement.
  - Idempotent retries now require the same payable ID, amount, normalized payment channel, normalized external reference, persisted reason and authenticated actor as the original event.
  - A reused request ID with different audit reason or actor is rejected as an idempotency conflict instead of silently returning the previous event.
  - Exact retries still return the original event ID and do not increment the payable balance a second time.
  - No payment was executed and no payable, event or accounting journal record was mutated during development.
- **Changed files:**
  - supabase/migrations/20270101120000_own_supplier_payable_payment_idempotency_payload_binding.sql
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Payment RPC idempotency hardening: `292e67f3653bb2f335affff35c5414954623cf8a`
  - Progress handoff commit: pending.
- **Known limitations:** This migration has not been applied or executed. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed.
- **Next single task:** Continue Own Business P1 procurement/finance audit by inspecting supplier invoice-to-payable snapshot integrity and invoice detail disclosure for a missing source-backed contract; do not add automatic journal posting, payment execution or inferred payable adjustments.
## 221. Own Supplier Payable source-invoice snapshot reconciliation

- **Updated at:** 2027-01-01 03:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Supplier Payable Snapshot Integrity.
- **Blueprint alignment:** Own-only procurement and finance ownership; invoice approval creates a payable snapshot; immutable payable facts and append-only payment events; Finance-authorized read-only reconciliation; no inferred accounting posting or payment execution.
- **Implemented in this batch:**
  - Extended the existing Finance-authorized `admin_get_own_supplier_payable_detail` read model with a source-invoice snapshot reconciliation projection.
  - Compared the live linked supplier invoice against the approved payable snapshot for vendor identity/name, invoice number, total amount and due date. Invoice date and current invoice status are disclosed as context, not treated as payable snapshot fields.
  - The projection reports `reconciled` or `mismatch`; a missing source invoice remains an explicit unavailable state in the client. It does not repair, rewrite, void or re-post any invoice, payable, payment event or ledger record.
  - Added a typed Kotlin reconciliation contract and repository mapping.
  - Added a read-only section to the payable detail UI showing the current source invoice values and a clear mismatch warning while preserving the approved payable snapshot as the authoritative obligation.
  - Added English and Bengali labels.
- **Changed files:**
  - `supabase/migrations/20270101130000_own_supplier_payable_invoice_snapshot_reconciliation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Read-only invoice/payable snapshot reconciliation RPC: `0383a24cbecc7098592e440b5af40cc583ac4fc3`
  - Typed reconciliation contract: `f67318e182e6b82b35e62e28c079334c7c13bd1a`
  - Repository mapping: `0f8691057f7ffd1d5e49ec1c1a77d943f42be135`
  - Payable detail UI: `4af9808bf8024b9944dec684be0f77620f62dd7e`
  - English resources: `2e7aa8e4da27b2188914033d8af27f3ab0c4f074`
  - Bengali resources: `631371ff83d10f31d6683b375b7fc933a3189dcb`
  - Progress handoff commit: pending.
- **UI/action traceability:** Own Business → Purchases/Procurement → Supplier Payables → View Payable Details → Approved Payable vs Source Invoice. The new projection is read-only and Finance-authorized.
- **Known limitations:** The comparison is limited to the fields actually snapshotted in `supplier_payables`; it does not infer line-level invoice snapshots, tax/freight allocation or accounting journal linkage. The current source invoice status/date are context only. No invoice/payable mutation or historical backfill was performed.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Inspect all existing Own supplier-invoice mutation paths and database constraints for post-approval invoice edits/deletes; add an owner-enforced immutability guard only where a concrete mutation path exists, preserving the existing invoice dispute and payable audit semantics. Do not mutate approved payable snapshots or invent accounting postings.
## 222. Own approved Supplier Invoice source immutability

- **Updated at:** 2027-01-01 03:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Supplier Invoice Integrity.
- **Blueprint alignment:** Own-only procurement ownership; approved invoice source facts and line evidence must remain stable after the payable snapshot is created; no direct client table writes; preserve Finance-owned invoice approval and payable lifecycle.
- **Implemented in this batch:**
  - Inspected the concrete invoice write paths in the procurement migrations: invoice registration inserts the invoice and its lines; invoice review changes lifecycle status and approval creates the payable snapshot. No Android update/delete endpoint for supplier invoice headers or lines was found in the inspected repository contracts.
  - Added database trigger guards for approved supplier invoice headers and invoice lines, including invoices with an existing payable snapshot.
  - Approved invoice header fields and status are frozen; the guard blocks later edits and deletion while allowing the initial transition into approved because the prior row is not yet approved.
  - Approved invoice lines cannot be inserted, moved between invoices, updated or deleted. The line guard checks both old and new invoice ownership on updates.
  - Pending/unapproved invoice registration and existing review workflow remain unchanged. The guard raises a stable database error and performs no automatic repair or payable mutation.
- **Changed files:**
  - `supabase/migrations/20270101140000_own_approved_supplier_invoice_immutability.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Approved invoice immutability triggers: `3f36f07f40f8d5e66b06046182f63fcd6837c4db`
  - Trigger boundary hardening (old/new invoice ownership and frozen status): `b67f8aff3817d075f2d879058ca2d8a0c0636e0a`
  - Progress handoff commit: pending.
- **Known limitations:** The migration has not been applied. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed. The guards protect approved invoice facts; they do not add a new invoice correction, credit-note or reversal workflow.
- **Validation:** No validation or runtime command was run, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Improve Own supplier invoice detail provenance by inspecting the existing PO/GRN source contracts and adding a read-only per-line three-way-match evidence projection only for relationships and quantities already persisted; do not infer missing receipt links or alter invoice approval/payable amounts.


## 223. Own Supplier Invoice three-way match evidence

- **Updated at:** 2027-01-01 04:02 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Supplier Invoice Reconciliation.
- **Blueprint alignment:** Own-only procurement ownership; read-only, source-backed three-way match; invoice lines may be compared only through persisted PO-item links and accepted GRN-item evidence. No inferred links, invoice/payable mutation or accounting posting.
- **Implemented in this batch:**
  - Added a Finance/Product-authorized read-only RPC that returns invoice line evidence with linked PO ordered quantity, PO unit cost, accepted GRN quantity and individual GRN receipt evidence.
  - Match states disclose missing/inconsistent PO links, invoice quantity exceeding accepted GRN quantity, PO quantity variance and unit-cost variance; a line is marked matched only when the persisted evidence agrees.
  - Receipt evidence is aggregated only from GRNs linked to the same PO and in accepted/partially-accepted status. No GRN relationship is inferred from product identity.
  - Added typed Kotlin match-line and receipt-evidence contracts and repository mapping.
  - Supplier Invoice Detail now loads and displays three-way evidence, including PO/GRN source values and mismatch disclosures.
  - Added English and Bengali localization.
- **Changed files:**
  - supabase/migrations/20270101150000_own_supplier_invoice_three_way_match_evidence.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Read-only SQL evidence RPC: ad6a5f03ad5096fa18628340683bbd71581963e4
  - Typed evidence contracts: b8e3d8e8ad3c0dde71cb70666213151b7c327f92
  - Repository evidence mapping: 019df61a2b97083512c405f993ff6c8f9ecf2e3b
  - Invoice detail contract: b181712cd084dbb713bb5cc9a57af613081d6985
  - Invoice detail evidence loading: f3b8366a2ad7b8822d432bd90e3fac83f6c4b12a
  - Invoice detail UI: 485e618765e5f6f695c08a331887499642ca884b
  - English resources: 4543f813490388965136af73aab01efe6cdb12d4
  - Bengali resources: a42691304f71863cd5aee002f5ec39a972502d46
  - Progress handoff commit: pending.
- **Known limitations:** Evidence is limited to persisted supplier_invoice_items.purchase_order_item_id and goods_receipt_items.purchase_order_item_id links. It does not allocate invoice-level freight/tax across lines, infer missing historical links, or compare invoice tax/freight with PO charges. The migration has not been applied. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md.
- **Next single task:** Inspect the invoice review/approval RPC and approved invoice-to-payable creation contract for whether the three-way evidence is re-evaluated atomically at approval time; add a server-side approval-time guard against stale or changed PO/GRN evidence without changing existing dispute semantics or payable snapshots.

## 224. Own Supplier Invoice approval-time reconciliation guard

- **Updated at:** 2027-01-01 04:10 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** P1 — Own Business / Procurement / Supplier Invoice Approval Integrity.
- **Blueprint alignment:** Own-only procurement ownership; Finance-only invoice approval; source-backed PO/GRN evidence; explicit variance override; immutable payable snapshot and existing dispute lifecycle.
- **Implemented in this batch:**
  - Replaced the existing Finance-authorized invoice review RPC without changing its public signature or the dispute decision contract.
  - Before approval, the RPC locks the linked PO and its GRN headers, then re-reads persisted invoice lines, PO-item links, accepted GRN quantities and unit costs within the approval transaction.
  - Missing or inconsistent PO links, invoice quantity differing from PO ordered quantity or accepted GRN quantity, and unit-cost variance are treated as current evidence mismatch.
  - A previously `matched` invoice is blocked when approval-time evidence no longer matches; the error includes line-level evidence so the caller can refresh the read-only reconciliation.
  - Existing `variance` approval remains possible only with an explicit Finance reason. The audit event records that evidence was rechecked and whether approval used matched evidence or the existing variance override.
  - The dispute path remains unchanged. No payable, payment, stock or accounting journal record is created or modified by this guard.
- **Changed files:**
  - `supabase/migrations/20270101160000_own_supplier_invoice_approval_reconciliation_guard.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Approval-time reconciliation guard: `148ec06569993557718204322657b21dc0d5bbcc`
  - Progress handoff commit: pending.
- **Known limitations:** The migration has not been applied. The approval guard enforces exact equality between invoice quantity, PO ordered quantity and accepted GRN quantity, matching the existing three-way evidence projection. An explicit variance override remains available by design. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md.
- **UI/action traceability:** Own Business → Purchases/Procurement → Supplier Invoices → Review/Approve. The existing review action receives a stable database exception if matched evidence became stale; the invoice detail's read-only PO/GRN evidence remains the source for reconciliation.
- **Next single task:** Inspect the existing invoice review presentation state and repository error mapping so approval-time stale-evidence errors are surfaced as an actionable refresh/reconciliation state, without weakening the server-side guard or changing the explicit variance override.

## 225. Own Supplier Invoice stale approval evidence recovery state

- **Updated at:** 2027-01-01 05:57 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Supplier Invoice Approval Recovery.
- **Blueprint alignment:** Own-only procurement ownership; approval-time PO/GRN evidence guard remains server-authoritative; explicit Finance variance override and dispute semantics unchanged; UI provides an actionable refresh path without weakening approval controls.
- **Implemented in this batch:**
  - Replaced the generic invoice-review mutation handling with a dedicated controller path that identifies stale/mismatched approval evidence responses.
  - On stale evidence, preserves the invoice detail and exposes a dedicated reconciliation-required state instead of only showing a generic operation error.
  - Added a clear inline warning and a refresh action on the invoice detail. The action reuses the existing invoice-open route to reload the source-backed three-way match evidence.
  - Successful invoice detail refresh clears the stale-reconciliation warning. Successful review refreshes the invoice detail and procurement overview.
  - Added English and Bengali localized warning/action labels.
  - Kept the approval-time SQL guard unchanged; no dispute, variance override, payable snapshot, PO, GRN, stock, payment or ledger behavior was changed.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Controller stale-evidence recovery state: `a1c2d0501d5d509250c2f5ab70afd74b58f718a7`
  - Invoice detail refresh action: `fbc53a4cfb8a3b3d40d27a492532426194ce0ccd`
  - English resources: `9ca554a65cf538c03d78bca56f1ce73701af93bd`
  - Bengali resources: `250e0739df822439c68e3ce5ffd5465ce25ad6e0`
  - Progress handoff commit: pending.
- **Known limitations:** Stale evidence detection currently keys off the server error text containing “stale” or “mismatched”; the existing SQL exception remains the source of truth. Refresh re-reads the invoice detail and persisted PO/GRN evidence but does not automatically classify or approve a variance. No migration or runtime action was performed.
- **Validation:** No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Inspect the existing supplier invoice matching/status transition RPC and detail projection to confirm that a refreshed stale invoice can enter the established Finance variance-review path without bypassing the explicit reason-bearing override; add only the missing typed/UI transition if a concrete gap exists.


## 226. Own Supplier Invoice refreshed evidence → explicit Finance variance transition

- **Updated at:** 2027-01-01 05:57 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Supplier Invoice Variance Review.
- **Blueprint alignment:** Finance-only invoice review; approval-time PO/GRN evidence revalidation; explicit reason-bearing variance authorization; immutable audit trail; no automatic payable, stock or accounting mutation.
- **Inspected gap:** A refreshed detail could show changed PO/GRN evidence while the invoice lifecycle status remained `matched`. The approval RPC correctly blocked approval, but the client exposed only approve/dispute and had no explicit, audited transition into the existing `variance` review state. Dispute is not a substitute for variance review.
- **Implemented in this batch:**
  - Extended the existing Finance-authorized invoice review RPC with a `variance` decision. It locks/re-reads the same PO, GRN and invoice-line evidence used by approval and only permits `matched → variance` when current persisted evidence is actually mismatched.
  - Requires a non-empty Finance reason; records actor, reason, previous status, evidence recheck result and mismatch-line count in procurement audit.
  - Prevents a variance transition when current evidence is matched or the invoice is not currently `matched`. Existing approve/dispute paths and explicit variance-to-approval reason requirement remain intact.
  - Added a dedicated repository/controller/view action. The UI exposes Record Variance only for a matched invoice whose refreshed evidence contains at least one non-matched line; the existing dispute and approval actions remain separate.
  - Added English and Bengali action labels. No payable snapshot, PO, GRN, stock, payment or accounting journal was modified.
- **Changed files:**
  - `supabase/migrations/20270101170000_own_supplier_invoice_explicit_variance_transition.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Domain contract: `5043053a5205810d55c0649449cc473f01c63465`
  - Controller variance action: `5ea7d9755bf095cbaf34349a72737758eb5d0740`
  - View variance action: `7c6fdcdf991788510518760eddaad0d1d4c76631`
  - Repository RPC mapping: `883aafd2be5eb5f3d987963225a39204b945f555`
  - Workspace action wiring: `028f38042e680a1380c68f53cc8c77f2c91cb757`
  - English resources: `3a8f3947b0d0a710737fabee82cf3f66beaa1898`
  - Bengali resources: `ab34aff4ede8b69cda458c41fa38b78daeaa8af1`
  - Additive SQL migration: `28e92befb5ac9ed284324c3a614b7e5b250467da`
- **Known limitations:** The migration has not been applied. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Inspect the approved invoice payable-creation transaction and its immutable invoice/payable linkage for a missing idempotency or duplicate-prevention guarantee. Add only a concrete, source-backed gap; do not post journals or mutate existing payable snapshots.


## 227. Own Supplier Invoice approval → immutable payable snapshot integrity

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business / Procurement / Supplier Invoice → Supplier Payable.
- **Blueprint alignment:** Own-only supplier payable ownership; Finance-authorized invoice approval; immutable approved obligation snapshot; unique invoice linkage; atomic audit/event creation; no automatic payment or journal posting.
- **Inspected source-backed gap:**
  - The canonical payable table already enforces one payable per invoice with a unique invoice_id FK and ON DELETE RESTRICT.
  - The original approval RPC created the payable and its invoice_approved event in the same transaction, but the later approval-time PO/GRN revalidation replacement no longer contained that payable-creation step.
  - The original duplicate-conflict path compared only vendor ID and amount, not the full invoice snapshot (vendor-name snapshot, invoice number and due date).
  - The payable table had no row-level guard protecting its approved invoice snapshot columns from later update/delete.
- **Implemented in this batch:**
  - Restored payable creation inside the current Finance approval RPC, preserving the latest approval-time PO/GRN row locks, quantity/unit-cost evidence checks, explicit variance transition, dispute path and reason-bearing variance override.
  - Approval now creates the payable snapshot and its initial append-only invoice_approved event atomically with the invoice status transition.
  - Existing invoice_id uniqueness remains the duplicate-prevention boundary. On conflict, the RPC locks the existing payable and compares vendor ID, vendor-name snapshot, invoice number, amount and due date; any mismatch aborts the transaction.
  - Added a payable snapshot trigger that rejects delete and changes to invoice/vendor identity, vendor-name snapshot, invoice number, amount, due date, creator and creation timestamp.
  - The trigger still permits the existing payment workflow to increase paid_amount and update status/timestamp, but rejects a decrease in paid amount because no approved reversal workflow exists.
  - Audit metadata now records the payable ID and whether the snapshot was newly created or an existing snapshot was reconciled.
  - No payment execution, payable amount adjustment, stock movement, accounting journal or ledger posting was added.
- **Changed files:**
  - supabase/migrations/20270101180000_own_supplier_invoice_payable_snapshot_integrity.sql
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHA:**
  - Payable snapshot integrity + approval transaction restoration: e2c0460a39e3c21d987a77ed72f6e57b46369804
  - Existing-payable audit ID correction: b60743dba32cbd7084a6bae85c02c3a9f4f61462
  - Progress handoff commit: recorded by this update.
- **UI/action traceability:** Own Business → Procurement → Supplier Invoices → Finance Review/Approve. The existing approval action remains the only payable-creation entry point; no new client mutation endpoint or button was added.
- **Known limitations:** Migration has not been applied. The existing unique invoice link is preserved; existing payable rows are not rewritten or backfilled. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Inspect the Supplier Payable detail and Finance payment-entry flow for source-backed stale-snapshot or concurrency gaps between the payable balance and immutable payment events. Preserve append-only events and do not introduce payment reversal, credit-note or journal-posting behavior without an explicit existing contract.


## 228. Own Supplier Payable payment stale-snapshot protection

- **Updated at:** 2027-01-01 06:00 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business / Procurement / Supplier Payable Payment Integrity.
- **Blueprint alignment:** Finance-authorized payable payment recording; append-only payment events; idempotent request handling; payment proof/reference audit; no external transfer initiation or journal posting.
- **Inspected source-backed gap:**
  - The existing payment RPC already serializes concurrent requests with SELECT FOR UPDATE, enforces the current outstanding balance and binds idempotent retries to the complete payment/audit payload.
  - The detail projection exposes paid_amount and updated_at, but the payment RPC did not require the submitted command to match that displayed snapshot. A stale detail screen could therefore submit a payment that still fit the newer outstanding balance without an explicit refresh.
  - The Android procurement repository/controller exposed payable reads but no typed payment-record command.
- **Implemented in this batch:**
  - Replaced the payment RPC signature with required expected_paid_amount and expected_updated_at snapshot arguments.
  - The server still locks the payable row. Exact idempotent retries are resolved before snapshot comparison, preserving safe retry after a lost response.
  - A first-time request now fails with a serialization-style stale-snapshot error if either paid amount or updated timestamp changed since the detail was loaded. Failed attempts roll back the tentative event insert.
  - Preserved Finance authorization, request-ID uniqueness, exact actor/reason/channel/reference binding, outstanding-balance enforcement, append-only event creation and audit logging.
  - Added OwnSupplierPayablePaymentInput, repository RPC mapping and controller command handling. The controller requires the currently loaded payable detail to match the request snapshot and blocks new payment records when payment-event reconciliation is already mismatched.
  - No payment was executed, no payable or payment event was mutated, and no journal or ledger posting was added.
- **Changed files:**
  - supabase/migrations/20270101190000_own_supplier_payable_stale_snapshot_guard.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Domain contract: 4672adeb341e90d7ac7497902f786ede5d81c4cc
  - Repository: feb364dbf8dfcfd3ec7e785216a2cb7f68051b2e
  - Controller: 98102f398c6dda5e839e126b0c144a8699005961
  - SQL migration: f80387524afb1cd7c50f08685d38e7f6e0026f2f
  - Progress handoff: pending.
- **Known limitations:** The migration has not been applied. The existing payable detail remains read-only; no Android payment-entry form/action is exposed yet. The new typed command is ready for the next UI integration batch. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Inspect the Own Procurement payable detail screen and Finance permission/action routing, then add a reason-bearing manual payment-record form that passes the exact loaded paid_amount and updated_at snapshot plus a stable request UUID; keep the action explicitly labelled as recording an already-completed payment, not initiating a transfer. Require external reference for bank, mobile-wallet and card channels. Do not add payment reversal, automatic journal posting or provider transfer execution.


## 229. Own Supplier Payable manual payment-record UI

- **Updated at:** 2027-01-01 06:11 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business / Procurement / Supplier Payable Payment Entry.
- **Blueprint alignment:** Own Business-only payable ownership; Finance-authorized append-only payment event; explicit audit reason and external proof reference; stale payable snapshot guard; no provider transfer execution or journal posting.
- **Implemented in this batch:**
  - Added a payment-record dialog to the existing Own Supplier Payable detail panel. It is explicitly described as recording an already-completed payment, not initiating a transfer.
  - The form captures amount, payment channel, external transaction reference and Finance reason; it creates a stable UUID request ID for the submission.
  - The command passes the exact currently displayed payable `paid_amount` and `updated_at` snapshot to the existing stale-snapshot-protected RPC.
  - Added controller-side validation for positive amount not exceeding current outstanding, supported channel values (`cash`, `bank`, `mobile_wallet`, `card`, `other`), mandatory external reference for bank/mobile-wallet/card, and required request ID/reason.
  - The action is only shown when the outstanding balance is positive and payment-event reconciliation is clean. Existing server-side Finance authorization, row locking, idempotency and append-only event contract remain authoritative.
  - Added English and Bengali labels and wired the action through OwnBusinessWorkspaceActivity.
  - No actual transfer, payment provider call, payable snapshot rewrite, reversal, stock change or accounting journal posting was added.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Payment-record dialog: `aee886e1702c08f0dcb29ac61091ca542e929ce1`
  - Controller validation: `4961deaf6725f7bdc0b701a57018e46ad00ac42b`
  - Activity action wiring: `ca982f506275befca5a58d4daeee04cdc6f03a93`
  - English resources: `31493d61f099e0f177e956ad54cd5515f45f93bc`
  - Bengali resources: `5200ce426ade4fcce1891a8aa894580de2dea82f`
  - Handoff update: recorded by this commit.
- **Known limitations:** The payment-entry UI and controller command are written but not built or exercised. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Payment-event reconciliation remains the UI gate; the RPC remains the final authorization and concurrency boundary.
- **Next single task:** Inspect the payable detail projection and existing payment-event history for whether each event's request UUID and actor/reason evidence are fully visible to Finance, then expose only missing audit metadata without changing append-only payment semantics.


## 230. Own Supplier Payable payment event request-ID visibility

- **Updated at:** 2027-01-01 06:11 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business / Procurement / Supplier Payable Audit Traceability.
- **Inspected source:** The payable-detail RPC projection already returns each event's `request_id`, `actor_id`, `reason`, channel and external reference; the repository mapper already populated all of these fields. The detail UI displayed actor/reason/channel/reference but omitted the idempotency request UUID.
- **Implemented in this batch:**
  - Added the event request UUID to the existing payable event history card, making a payment record traceable to its idempotent submission key.
  - Preserved existing actor, reason, channel, internal reference and external transaction reference display.
  - Added localized resource labels. No schema, RPC, repository contract or payment mutation behavior changed.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Event request-ID visibility: `168c42040026dc1f1b74e24dd6e880c310b5572e`
  - English resource: `ef4eccdf564cc8045a3baa79493566971dddc5d8`
  - Bengali resource: `d0f877e1afd689b2978679fbd6fed0b347de1706`
  - Handoff update: recorded by this commit.
- **Known limitations:** Code is not built or exercised. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Inspect the payable detail RPC's event ordering and pagination contract; if it truncates the immutable payment history, add a bounded, deterministic cursor-based history read without weakening the existing reconciliation summary.


## 231. Own Supplier Payable event history cursor pagination

- **Updated at:** 2027-01-01 06:20 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business / Procurement / Supplier Payable Audit Traceability.
- **Implemented in this batch:**
  - Added a Finance-authorized read-only Supabase RPC for payable event history using deterministic keyset pagination on `(created_at DESC, id DESC)`.
  - Added bounded page size validation (1–100; Android requests 30), paired cursor validation, missing-payable handling and a `limit + 1` has-more check.
  - Added typed Kotlin event-page contract and repository mapping for actor, reason, channel, request UUID and external reference.
  - Added controller-owned cursor state, duplicate-event suppression and stale payable request protection; loading older events appends rather than replacing the current page.
  - Added a localized Load Older Events action and loading state in the payable detail.
  - Existing immutable event table, payment-event reconciliation aggregate and payable snapshot/payment semantics remain unchanged.
- **Changed files:**
  - `supabase/migrations/20270101200000_own_supplier_payable_event_cursor_pagination.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Known limitations:** The migration has not been applied. The pre-existing payable detail RPC still returns its legacy event array; the screen now uses the dedicated bounded page RPC for history display, but that legacy payload remains an avoidable server response cost to remove in a later compatible detail-projection change. No build, compile, test, lint, migration execution, database query, audit, check, verification, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy.
- **Next single task:** Update the payable detail projection to omit the unbounded legacy `events` array while retaining full-history reconciliation aggregates, after confirming no other Android caller depends on that JSON field. Preserve the existing public RPC signature and all source snapshot/reconciliation fields.


## 232. Own Supplier Payable bounded detail projection

- **Updated at:** 2027-01-01 09:17 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business / Procurement / Supplier Payable Read Model Efficiency.
- **Blueprint alignment:** Own Business Procurement and Finance-owned payable read model; immutable payable/payment records, full-history reconciliation, Finance authorization, feature-owned repository contract and bounded cursor-based event history.
- **Source-backed change:** The payable detail RPC still aggregated every immutable event into an unbounded `events` JSON array even though Batch 231 moved the Android history screen to the dedicated cursor-paginated event-page RPC. The Android detail mapper was the only in-scope consumer found in the payable detail contract; the UI/controller already read event history from the paginated state and did not consume `OwnSupplierPayableDetail.events`.
- **Implemented in this batch:**
  - Added `20270101210000_own_supplier_payable_bounded_detail_projection.sql` to redefine the existing private detail RPC without the legacy `events` array.
  - Preserved the public RPC signature, Finance authorization, payable snapshot fields, full-history payment-event aggregate (total/count/delta/reconciled) and invoice snapshot reconciliation fields.
  - Kept immutable event history available through the existing deterministic cursor-paginated event-page RPC; no event row is dropped or mutated.
  - Removed the unused unbounded event list from `OwnSupplierPayableDetail` and its repository mapping. No other payable UI/controller caller consumed that property.
- **Changed files:**
  - `supabase/migrations/20270101210000_own_supplier_payable_bounded_detail_projection.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `83a4218345256ae6360dce779c0740598d394b70`
  - Domain contract: `9e08e26b1b8f948e1d7b46abc6a0001125f015a4`
  - Repository mapping: `e4a0ffb8bff88b8d5199db34cf96a59c34769509`
  - Handoff update: recorded by this documentation commit.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Continue Own Business Procurement retrofit by inspecting the existing vendor lifecycle and permission/read contracts, then implement the missing vendor archive/reactivate flow without changing approved invoice/payable snapshots or deleting historical vendor references.


## 233. Own Procurement vendor archive and reactivation lifecycle

- **Updated at:** 2027-01-01 09:17 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Vendor Lifecycle.
- **Blueprint alignment:** Own Business-only vendor ownership; permission-enforced lifecycle transition; immutable historical purchase-order, invoice and payable references; reason-bearing audit trail; no physical deletion or cross-business data access.
- **Inspected source-backed gap:**
  - The vendor table already supported `active`, `on_hold` and `archived` states, and purchase-order issuance already required an active vendor.
  - Vendor save rejected edits to archived rows, but the vendor read RPC excluded archived rows and no controlled reactivation/archive command existed.
  - Vendor records are referenced by historical procurement records with restrictive foreign keys, so physical deletion would be unsafe and unnecessary.
- **Implemented in this batch:**
  - Added a Finance/Procurement-scope lifecycle RPC protected by the existing server-side `can_manage_products()` authorization.
  - The RPC locks the vendor row, accepts only archive or reactivate targets, requires a non-empty reason, validates the transition, updates actor/timestamp and writes an append-only procurement audit event with previous/new status and reason.
  - Updated the vendor read model to include archived vendors, sorted after active/on-hold vendors, enabling explicit reactivation without creating a duplicate vendor identity.
  - Added typed repository/controller transition wiring and localized archive/reactivate actions with a reason-bearing confirmation dialog.
  - Preserved existing purchase-order active-vendor enforcement and all historical invoice/payable references. No vendor, invoice, PO, payable or ledger rows were deleted or rewritten.
- **Changed files:**
  - `supabase/migrations/20270101220000_own_procurement_vendor_archive_reactivation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Domain contract: `e0400b0c3ebe1217aad03519600540601004a83c`
  - Repository RPC mapping: `38e1cd89628e5374d1b9d12e370c8112d3a40c10`
  - Controller transition: `19ce6d21218c1b351dff409eb9aa08447a2b79aa`
  - Vendor UI actions: `8bee1ebf64aeddbc04bee760f58c9e8c3547ab35`
  - Activity action wiring: `902c6ca0ca0cf753c8d8de8220c4adc462fc7584`
  - English resources: `d731cb04f6c0426ef1876538279286e2da790328`
  - Bengali resources: `292d2bd6f798b0ad0a33612c550766304c4844c4`
  - SQL migration: `b9f03525974493daeabd0a6ce2cb67099c86567a`
  - Progress handoff: recorded by this update.
- **UI/action traceability:** Own Business → Procurement → Vendor list → Archive / Reactivate. Both actions require a reason and are routed through the authenticated repository RPC; the server remains authoritative.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Inspect the Own Procurement vendor read model and RFQ vendor-selection flow for stale archived/on-hold vendor eligibility; add server-side lifecycle revalidation to RFQ creation and ensure archived vendors remain visible only for historical records/reactivation, not new sourcing.


## 234. Own Procurement RFQ vendor lifecycle revalidation

- **Updated at:** 2027-01-01 09:17 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / RFQ Vendor Eligibility.
- **Source-backed gap:** The vendor register intentionally includes archived vendors so staff can inspect historical references and reactivate the same vendor identity. The RFQ picker previously used the entire register, which exposed archived and on-hold vendors as selectable choices. The RFQ creation RPC checked active status, but did not lock vendor rows while making the decision, leaving a lifecycle race with concurrent archive/reactivation.
- **Implemented in this batch:**
  - Restricted the RFQ vendor picker to status=active; archived and on-hold vendors remain in the vendor register for historical context and lifecycle management but are not offered for new sourcing.
  - Added controller-side stale-state and duplicate-selection guards before submitting an RFQ.
  - Replaced the private RFQ creation function with a compatible implementation that validates the selected vendor array, locks selected vendor rows in deterministic UUID order, and rechecks that every vendor is still active before inserting the RFQ and invitations.
  - Because archive/reactivation uses the same vendor row lock, the RFQ eligibility decision is serialized against lifecycle transitions. Historical RFQs, quotations, purchase orders, invoices and payable references remain untouched.
  - Preserved the existing public RPC signature, authenticated permission check, approved-requisition requirement, 1–30 vendor bound and procurement audit event.
- **Changed files:**
  - supabase/migrations/20270101230000_own_procurement_rfq_vendor_lifecycle_revalidation.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - SQL migration: 500120d5d463aee7ef9add20ff92afd1771bdbaa
  - RFQ picker: cd68bafdbc4fd6d2f3e433a109502511dcbfeae5
  - Controller guard: a70f5f1042717a550ab31f4b447e96f228ad4d66
  - Handoff update: recorded by this documentation commit.
- **UI/action traceability:** Own Business → Procurement → approved requisition → Create RFQ → active-vendor multi-select. Inactive vendors are excluded from the sourcing action; server-side lifecycle and permission checks remain authoritative.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED. The controller's vendor list is a fast client-side guard only; the locked server-side RPC is the final concurrency boundary.
- **Next single task:** Inspect the vendor quotation submission path for a vendor that was invited while active but subsequently archived or placed on hold; prevent new quotation submission from an ineligible vendor while preserving already-recorded quotation and historical RFQ detail.

## 235. Own Procurement quotation vendor lifecycle revalidation

- **Updated at:** 2027-01-01 09:17 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Vendor Quotation Eligibility.
- **Blueprint alignment:** Own Procurement vendor lifecycle; invited-vendor eligibility; server-side authorization; immutable historical RFQ/quotation references; audited procurement transitions.
- **Source-backed gap:** The quotation submission RPC checked that the vendor had been invited to the RFQ and that the RFQ was open, but it did not re-read or lock the vendor lifecycle status. A vendor invited while active could therefore still submit a new quotation after being archived or placed on hold. The RFQ status read was also unlocked, so award/cancel could race with submission.
- **Implemented in this batch:**
  - Replaced the existing private quotation submission function while preserving its public RPC signature and existing Android repository contract.
  - Locks the RFQ row before checking that it remains open, serializing submission against RFQ award/cancel and concurrent quotation submissions.
  - Locks the invited vendor row and requires current status = active at submission time. Archive/reactivation uses the same vendor row lock, so lifecycle changes are serialized against the eligibility decision.
  - Keeps the invitation check, requisition-line ownership and approved-quantity validation, quotation term validation, total calculation, response-status update and procurement audit event.
  - Adds the vendor status observed at submission to audit details.
  - Existing quotations, awarded purchase orders and historical RFQ detail remain unchanged; this only gates new quotation submissions.
- **Changed files:**
  - `supabase/migrations/20270101240000_own_procurement_quotation_vendor_lifecycle_revalidation.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `347788f77c74ba54df2bef7519e8dc85e8f579fb`
  - Progress handoff: recorded by this documentation commit.
- **UI/action traceability:** Own Business → Procurement → RFQ detail → Record Quotation. Existing action and typed repository contract are preserved; the server-side RPC is the final lifecycle and authorization boundary.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Inspect the quotation award path for a vendor lifecycle change after quotation submission; ensure awarding an existing quotation cannot issue a new purchase order to a vendor that is no longer active, while preserving the quotation and RFQ history and avoiding any change to already-issued purchase orders.


## 236. Own Procurement quotation award vendor lifecycle revalidation

- **Updated at:** 2027-01-01 09:25 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Quotation Award Eligibility.
- **Blueprint alignment:** Own Procurement vendor lifecycle; purchase-order issuance; immutable quotation and RFQ history; server-side authorization; audited procurement transitions.
- **Source-backed gap:** The quotation award RPC locked the submitted quotation and RFQ, then issued a purchase order through the existing PO function. The PO function checked that the vendor was active but did not lock the vendor row. A vendor could therefore be archived or placed on hold between the status read and purchase-order issuance, and award did not explicitly serialize eligibility with the vendor lifecycle transition.
- **Implemented in this batch:**
  - Replaced the private quotation-award function while preserving its public RPC signature and Android repository contract.
  - Locks the RFQ first, matching quotation submission's RFQ → vendor lock order, then locks the submitted quotation and vendor row.
  - Revalidates that the vendor remains active at award time. Archive/reactivation uses the same vendor row lock, serializing lifecycle changes against the award decision.
  - Keeps the existing approved-requisition-to-PO flow, quotation item/cost snapshots, accepted/rejected quotation transitions, RFQ awarded transition and audit history.
  - Adds vendor ID and the observed vendor lifecycle status to the award audit details.
  - Prevents new PO issuance for an archived/on-hold vendor while preserving the submitted quotation and open RFQ for later review/reactivation. Existing purchase orders and historical records are not changed.
- **Changed files:**
  - `supabase/migrations/20270101250000_own_procurement_quotation_award_vendor_lifecycle_revalidation.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `930d51eb4071b850fe9d13c6ff6790c5ea5a4013`
  - Progress handoff: recorded by this documentation update.
- **UI/action traceability:** Own Business → Procurement → RFQ detail → Compare Quotations → Award Quotation. Existing Android action and typed RPC contract are preserved; the server-side award function is the final lifecycle and authorization boundary.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Inspect quotation award's rejection handling for other submitted quotations from vendors that became archived/on-hold; preserve those quotation records and their vendor eligibility context instead of silently treating the vendor lifecycle transition as a normal commercial rejection.


## 237. Own Procurement quotation award competitor eligibility context

- **Updated at:** 2027-01-01 09:25 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Quotation Award Rejection Context.
- **Blueprint alignment:** Preserve immutable commercial quotation snapshots and vendor identity references; distinguish vendor lifecycle ineligibility from ordinary commercial non-selection; retain append-only procurement audit evidence and server-side authorization.
- **Source-backed gap:** Batch 236 revalidated the selected quotation's vendor lifecycle before issuing a purchase order, but then changed every other submitted quotation to `rejected` without recording whether its vendor was still eligible. An archived/on-hold vendor's quotation was therefore indistinguishable in audit history from an active vendor's commercially unselected quotation.
- **Implemented in this batch:**
  - Added a follow-up migration replacing the existing private quotation-award function while preserving the public RPC signature and Android repository contract.
  - Keeps RFQ-first locking and selected vendor lifecycle revalidation; each competing submitted quotation is processed in stable quotation-ID order.
  - Locks each competing vendor row before reading its lifecycle status, serializing the captured eligibility context with archive/reactivation.
  - Preserves each quotation row and all submitted commercial terms; only the existing lifecycle status transitions to `rejected`.
  - Adds an append-only audit event per competing quotation with RFQ ID, awarded quotation ID, vendor ID, lifecycle status at award, and explicit reason: `vendor_ineligible_at_award` or `commercially_not_selected`.
  - Keeps the awarded quotation, PO snapshot creation, RFQ awarded transition, and existing permission boundary unchanged.
- **Changed files:**
  - `supabase/migrations/20270101260000_own_procurement_award_competitor_eligibility_context.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `1b6ee4d00f6be8f96a581ab2048856e66ecc87c0`
  - Progress handoff: recorded by this documentation commit.
- **UI/action traceability:** Own Business → Procurement → RFQ detail → Compare Quotations → Award Quotation. Existing Android action and typed RPC contract are unchanged; each non-winning submitted quotation now receives a server-side audit explanation.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED. UI currently continues to present the existing rejected status; reason detail is retained in procurement audit history rather than changing the public quotation status contract.
- **Next single task:** Inspect Own Procurement RFQ detail and quotation-history read contracts for audit visibility, then expose the new per-quotation award rejection reason and vendor lifecycle snapshot through a bounded, permission-checked history/read contract without changing immutable quotation terms or the Android award RPC signature.


## 238. Own Procurement quotation award rejection context read model

- **Updated at:** 2027-01-01 09:25 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / RFQ Detail Audit Visibility.
- **Blueprint alignment:** Own Business procurement ownership; permission-checked read models; immutable quotation terms and audit events; bounded feature-owned data contracts.
- **Source-backed gap:** Batch 237 persisted one immutable `rejected_after_award` audit event per competing submitted quotation, but RFQ detail returned only invited vendors and requisition lines. The rejection reason and vendor lifecycle snapshot were not visible in the Android RFQ detail screen.
- **Implemented in this batch:**
  - Extended the existing permission-checked RFQ detail RPC with a bounded `quotation_award_context` projection sourced only from `own_business.procurement_audit`.
  - Scoped the projection to the selected RFQ and the exact `rejected_after_award` quotation audit action; capped returned rows at the RFQ invitation maximum (30).
  - Preserved the public RFQ detail RPC signature and existing vendor/item JSON fields.
  - Added typed `OwnQuotationAwardContext` domain mapping and displayed vendor lifecycle status at award plus the explicit rejection reason in RFQ detail.
  - Added English and Bengali labels for ineligible-vendor versus commercially-not-selected outcomes.
  - Kept quotation commercial snapshots, vendor identity, audit events and existing award RPC unchanged.
- **Changed files:**
  - `supabase/migrations/20270101270000_own_procurement_rfq_award_context_read_model.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `544dac9396a5f3509256035bbfb92117ecef6e7d` (strict pre-aggregation row cap correction: `a1044fd270718a249d48641440b8840e7b6b9f1a`)
  - Domain contract: `7b639f52d98b5f8e6714359306fe80e00a389085`
  - Repository mapping: `a601a796ad288e01c4ce91f2a7a5660e1accea93`
  - RFQ detail UI: `83666983961912dc8f56a45fa17ddf7bc9831433`
  - English strings: `54cbd5335281c10301f63287567cf7250564de9c`
  - Bengali strings: `46c936f051defda945be9635de3019e5876256ed`
  - Progress/handoff: recorded by this documentation commit.
- **UI/action traceability:** Own Business → Procurement → Recent RFQs → RFQ detail. Each rejected competitor quotation now exposes the recorded vendor status and reason from the immutable audit projection. Existing RFQ create/record/award actions retain their current permissions and RPC contracts.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Inspect the RFQ comparison projection and award history contract for whether the selected quotation's purchase-order linkage and award actor/time are exposed consistently alongside competitor rejection context; add a bounded, permission-checked award summary without altering immutable quotation terms or PO snapshots.


## 239. Own Procurement RFQ quotation award summary read model

- **Updated at:** 2027-01-01 09:25 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / RFQ Award Summary.
- **Blueprint alignment:** Own Business Procurement RFQ → quotation comparison → award → purchase order traceability; immutable procurement audit evidence; purchase-order vendor snapshot; permission-checked bounded read model.
- **Source-backed gap:** Batch 238 exposed bounded rejection context, but the RFQ detail projection did not expose the winning quotation's purchase-order linkage, vendor snapshot, award actor, or award timestamp. The award RPC already writes an immutable `awarded` procurement audit event with the PO ID, vendor ID, and vendor lifecycle status; the PO stores its vendor-name snapshot and PO number.
- **Implemented in this batch:**
  - Added a forward-only Supabase migration replacing the existing private RFQ detail read function while preserving its public RPC signature, permission check, invited-vendor payload, approved-line payload, and bounded rejection projection.
  - Added a single-row `quotation_award_summary` projection scoped to the requested RFQ and selected quotation's immutable `awarded` audit event.
  - Joined the audit event to the awarded quotation and its purchase order to expose PO ID/number, vendor ID/name snapshot, vendor lifecycle status at award, audit actor ID, and award timestamp.
  - Added typed `OwnQuotationAwardSummary` domain contract and backward-compatible optional field on `OwnPurchaseRfqDetail`.
  - Mapped the optional award summary in the existing authenticated Supabase repository without changing the Android RPC request contract.
  - Displayed PO/vendor snapshot, actor, timestamp, and vendor status in RFQ detail with English and Bengali strings.
  - Preserved immutable quotation terms, existing PO snapshots, existing award/rejection audit events, and Supplier/Reseller isolation.
- **Changed files:**
  - `supabase/migrations/20270101280000_own_procurement_rfq_award_summary_read_model.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `e491004a8392c1fae7dc542a5dbd0b0db67b2c29`
  - Domain contract: `2b6aeff9b41ffa29aa2e4cd2b9d64b7c8e18d785`
  - Repository mapping: `da6c97e99137c16d635218a224a3bff5aa7a612d`
  - RFQ detail UI: `2b59f7667492eaec4c0d9f5e9c49d7d4304d3ab0`
  - English strings: `172eabbd033eed747124efc16e8e58091891b086`
  - Bengali strings: `4678d68f79781d88f5c1a8fe3ad99c6dfb58b1eb`
  - Progress/handoff: recorded by this documentation commit.
- **UI/action traceability:** Own Business → Procurement → Recent RFQs → RFQ detail. Award summary is read-only and appears only when an awarded quotation and linked PO audit evidence exist. Existing award and quotation actions retain their current permission and RPC contracts.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Inspect Own Purchase Order detail's existing read contract and navigation for source RFQ/quotation provenance; add a bounded, permission-checked read-only source reference to the PO detail without changing PO snapshots, payable state, or the award RPC.


## 240. Own Procurement PO source RFQ/quotation provenance

- **Updated at:** 2027-01-01 09:32 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Purchase Order Traceability.
- **Blueprint alignment:** Feature-owned read contracts, immutable purchase-order snapshots, audit-backed cross-feature references, permission-checked bounded read models.
- **Source-backed gap:** PO detail exposed the vendor and line snapshots but did not show which RFQ/quotation produced the PO. Batch 239 exposed the inverse trace on RFQ detail, but the PO destination had no source reference.
- **Implemented in this batch:**
  - Added a forward-only migration extending the existing PO detail RPC with an optional single-row `source_rfq_reference` derived from the immutable `awarded` procurement audit event and its linked RFQ.
  - Preserved the existing PO JSON fields, item snapshot projection, RPC signature, permission check, and authenticated grants.
  - Added a typed optional `OwnPurchaseOrderSourceRfqReference` domain contract and defensive repository mapping.
  - Displayed source RFQ number, quotation ID, and award timestamp in PO detail with English and Bengali resources.
  - Kept the source reference read-only; no PO snapshot, payable state, quotation, or award RPC mutation was introduced.
- **Changed files:**
  - `supabase/migrations/20270101290000_own_procurement_po_source_rfq_reference.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** migration `f20ee8ace7c3bde6afb2bbdf13df612d9071ad12`; domain `53be15c0fee8b85d311cf4fc71629399b0146d02`; repository `31ca1e131c91ce8d86080cb6d598e39dc1f6567a`; UI `4a41142d3b17f790629bbd8e9589662b902970f9`; English strings `76cba7cf98255ea0c7bbf83575d946245b36d2a1`; Bengali strings `c371f4b6eea0f6f48a6ec97900317e45715e4b31`.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Inspect Own PO's upstream requisition relationship and the existing requisition read contract; add a bounded, read-only source requisition reference to PO detail where the existing schema proves the relationship, without changing PO snapshots or procurement workflow state.


## 241. Own Procurement PO source requisition traceability

- **Updated at:** 2027-01-01 09:32 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Purchase Order Traceability.
- **Blueprint alignment:** Requisition-to-PO source attribution, bounded feature-owned read models, immutable PO snapshots, permission-checked references.
- **Source-backed relationship:** `own_business.purchase_orders.requisition_id` is a nullable foreign key to `own_business.purchase_requisitions.id`; the optional reference is emitted only through this explicit relationship. No item-name, product, vendor, or timestamp inference is used.
- **Implemented in this batch:**
  - Extended the existing PO detail RPC with a nullable, single-row `source_requisition_reference` containing requisition ID, requisition number, current status, and creation timestamp.
  - Preserved the existing RPC signature, product-management permission gate, authenticated grants, PO JSON payload, line snapshots, and previously added source RFQ provenance.
  - Added a typed optional domain contract and defensive repository mapping.
  - Displayed the source requisition reference in PO detail with English and Bengali labels.
  - Kept the reference read-only; no PO snapshot, requisition state, payable state, or procurement mutation RPC was changed.
- **Changed files:**
  - `supabase/migrations/20270101300000_own_procurement_po_source_requisition_reference.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Inspect the requisition detail's existing lifecycle/audit history and implement a bounded, read-only requisition decision timeline (submitted/approved/rejected/conversion evidence) only from persisted source evidence, without inventing missing historical events or changing requisition workflow state.
## 242. Own Procurement requisition decision and conversion timeline

- **Updated at:** 2027-01-01 09:37 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Requisition Decision Traceability.
- **Blueprint alignment:** Own Procurement feature ownership; immutable append-only audit evidence; bounded permission-checked read models; requisition → RFQ → PO source traceability.
- **Source-backed gap:** Requisition detail exposed only the current status and line quantities. The existing append-only `own_business.procurement_audit` already records requisition submission/approval/rejection, RFQ creation references the requisition ID, and issued purchase orders retain their requisition foreign key plus a PO-issued audit event. Those persisted facts were not presented together in the requisition detail.
- **Implemented in this batch:**
  - Added a forward-only migration replacing the existing private requisition-detail read function while preserving its public RPC signature, permission gate, item projection, and authenticated-only grants.
  - Added a read-only `decision_timeline` projection from persisted requisition audit events, RFQ-created audit events joined by explicit requisition reference, and PO-issued audit events joined through the purchase-order requisition foreign key.
  - Applied a deterministic newest-100 row bound, then returned the selected events in chronological order. No synthetic events are generated from current status or timestamps.
  - Added typed `OwnRequisitionTimelineEvent` mapping and rendered submission, approval/rejection, RFQ creation, and PO issuance in the requisition detail screen.
  - Added English and Bengali labels for timeline event types, references, actor IDs, notes, and empty state.
  - Preserved requisition lifecycle mutations, immutable RFQ/PO records, existing Android RPC request signature, and Supplier/Reseller isolation.
- **Changed files:**
  - `supabase/migrations/20270101310000_own_procurement_requisition_decision_timeline.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** migration `46662b93bad5bf3ac75abf580b2de79e008a5dd8`; domain `16732d995d12d7efad4a21f29d2e480bd797d78d`; repository `373675031afef3f0edb7fe69eb75b7453803eacf`; UI `4eb6057bee67ec61514b29952e0e802c2d0d02f3`; English strings `f8c44e6d16bb36824ee4b60f1a82b599acd33ed1`; Bengali strings `7b110b4c93aae99db0dabd313ee8898a11a45399`; progress/handoff recorded by this documentation commit.
- **UI/action traceability:** Own Business → Procurement → Requisition detail. Timeline entries are read-only, source-labelled, and show persisted actor, timestamp, note, and RFQ/PO reference where available. Existing approve/reject and create-RFQ actions retain their prior controls and permissions.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Add cursor pagination to the requisition decision timeline so older audit-backed RFQ/PO conversion events remain accessible beyond the bounded first page; preserve deterministic timestamp/ID ordering and reject stale page responses when the selected requisition changes.



## 243. Own Procurement requisition timeline cursor pagination

- **Updated at:** 2027-01-01 09:37 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Requisition Decision Traceability.
- **Blueprint alignment:** Own Procurement feature ownership; immutable append-only audit evidence; permission-checked bounded read models; deterministic keyset pagination; stale-response protection.
- **Source-backed gap:** Batch 242 returned only the newest 100 timeline events. Older persisted submission/decision/RFQ/PO evidence was inaccessible, and requisition detail loading had no request-sequence guard when the selected requisition changed.
- **Implemented in this batch:**
  - Added a dedicated authenticated timeline-page RPC using the occurred_at/event_id keyset cursor, a caller limit constrained to 1–100, and an extra-row probe for has_more.
  - The page query reads only persisted requisition audit events, RFQ-created audit events linked by the explicit requisition ID, and PO-issued audit events linked through purchase_orders.requisition_id.
  - Added typed page contract and repository cursor serialization/mapping; event pages are merged by stable event ID and displayed in chronological order.
  - Added controller request-sequence and selected-requisition guards so stale detail/page responses cannot overwrite a newly selected requisition; failed page requests retain existing events and cursor for retry.
  - Added a Load Older Events action with English and Bengali labels.
  - Preserved existing requisition detail RPC, workflow mutation RPCs, audit records, and all Supplier/Reseller boundaries.
- **Changed files:**
  - supabase/migrations/20270101320000_own_procurement_requisition_timeline_cursor_pagination.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:** domain 4094e90fdb12a71e0dbb53f9547ea089d7570058; repository 0bce371e2a08570814f0a7aac178b66b53704b4b; controller 4c329bd39d8d02431f743c93407d2c062b6fbaa8; view 0c78b716e4d4016a8784a69a858f5256b761e34c; workspace wiring 0041c7bf72d2dae04543d4cb8cfe47435855bd60; English strings 2306c5f53bd9aa779eba3255a6ac992da847de9a; Bengali strings 18076d74c250f64b6bd93623e774a7dc9f93ff40; SQL migration f6fbff135d0475d9849850d024f95fb5764da98e; progress/handoff recorded by this documentation commit.
- **UI/action traceability:** Own Business → Procurement → Requisition detail → Decision Timeline → Load Older Events. The action loads the next cursor page and appends unique events without mutating procurement state.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Inspect the Own Procurement audit schema and existing indexes used by requisition/RFQ/PO timeline page filtering; add only missing bounded-query indexes if source schema proves they are absent, without altering audit retention or event semantics.

## 244. Own Procurement requisition timeline audit lookup index

- **Updated at:** 2027-01-01 09:37 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Audit-backed Timeline Performance.
- **Blueprint alignment:** Feature-owned read models, append-only audit evidence, bounded keyset pagination, Own Business data isolation.
- **Schema-backed index review:** The procurement lifecycle migration already defines `own_procurement_audit_entity_idx` on `(entity_type, entity_id, created_at DESC)`. That index covers the requisition entity lookup and PO audit join lookup. The RFQ timeline branch instead filters by `details->>'requisition_id'` while joining the RFQ using the audit `entity_id`; no matching expression index existed.
- **Implemented in this batch:**
  - Added one partial expression B-tree index for RFQ-created audit events keyed by persisted requisition reference, audit timestamp, and the exact textual RFQ event ID ordering used by the timeline cursor.
  - Included only `entity_id` and `actor_id` as non-key columns for the RFQ join/projection path.
  - Kept the index partial to `entity_type='rfq' AND action='created'`, avoiding indexing unrelated procurement audit events.
  - Did not add redundant requisition or PO indexes because their entity lookup paths already have the existing composite audit index.
  - Did not change audit retention, audit writes, timeline semantics, RPC contracts, or Supplier/Reseller data.
- **Changed files:**
  - `supabase/migrations/20270101330000_own_procurement_rfq_timeline_lookup_index.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** migration `a2d8dc8338a46ecf2137d2ebd443be84d9d44522`; progress/handoff commit recorded by this update.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Continue Own Business procurement traceability by inspecting the persisted GRN/PO audit and receipt contracts, then add a bounded, read-only PO-to-GRN receipt history in PO detail using only explicit `goods_receipts.purchase_order_id` references and persisted receipt/inspection audit evidence. Preserve immutable PO snapshots and existing receipt/inspection mutations.


## 245. Own Procurement APK compilation blocker correction

- **Updated at:** 2027-01-01 10:00 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED pending user-authorized Debug APK build.
- **Scope:** Narrow compile-blocker correction only; no procurement business rule, data contract, repository, Supabase migration, permission, or workflow behavior changed.
- **Root cause from source inspection:** `OwnProcurementView.render(state)` was missing its closing brace immediately before the class-level `showRfqDialog` declaration. Consequently, subsequent view methods were parsed in the wrong lexical scope and the payable-event properties/state references surfaced as unresolved Kotlin references. The payable event domain contract itself already declares the referenced fields; changing the model would have been an incorrect workaround.
- **Implemented:** Restored the missing closing brace after the payable-detail rendering block, returning `showRfqDialog` and following helpers to class scope.
- **Changed files:** `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`.
- **Commit SHA:** `9037aea04fc88acd6f726a4c148b68f28258c5be`.
- **Build authorization:** User explicitly requested an APK build, overriding the no-build restriction only for the Debug APK assembly. Commit message contains `[debug-only]` so the push workflow skips Unit Tests and Android Lint; the Debug APK build jobs remain enabled. No test/lint/audit/verification command is authorized or claimed.
- **Remaining:** Inspect the resulting GitHub Actions Debug APK build and confirm the APK artifact exists. If compilation exposes another error, fix from its actual source contract and repeat only the authorized APK build.
- **Next single task:** Verify the Debug APK build run triggered by commit `9037aea04fc88acd6f726a4c148b68f28258c5be`, including build conclusion and uploaded APK artifact.


## 246. APK build blocker cleanup and successful Debug APK assembly

- **Updated at:** 2027-01-01 10:25 +06:00 (Asia/Dhaka)
- **Status:** APK_BUILD_SUCCESS / Unit tests and Android Lint not run.
- **Authorization:** The user explicitly requested the Debug APK build. Only the Debug APK assembly was run; commit messages used `[debug-only]`, so the push workflow skipped Unit Tests and Android Lint. No test, lint, audit, migration, or runtime verification is claimed.
- **Initial diagnosis correction:** The first procurement-only patch did not fully correct the malformed method structure. The actual issue was a misplaced `showVendorLifecycleDialog` declaration inside the `render` method body, an early render closure, and subsequent render code left at class scope. The helper was moved to class scope and the full render body was closed at its true end.
- **Additional compiler blockers fixed from the CI diagnostics:**
  - Own workspace: imported the existing order-attachment download contract, added the authenticated-principal accessor and missing request codes, and corrected the Android minimum-height property.
  - Supplier catalogue: added the missing spacing layout helper and rewrote the nullable SKU-mapping conditional so it is a valid statement.
  - Finance: removed a duplicate payable import, initialized the StateFlow before using it in `init`, imported the existing journal-outcome exception, added the missing `BigDecimal` import, and removed an unimplemented retry button reference. Re-selecting the same CSV continues to reuse the persisted idempotency request ID.
  - Inventory: added the exact reconciliation and filtered-read/export RPC path constants, pointing to the existing server RPCs.
  - Orders: added the delivery-exception pagination offset state.
  - Product PIM: loaded active import events through the existing repository contract and corrected CSV quoting. The import-row projection does not expose before/after snapshots, so the export leaves those two fields blank rather than fabricating data.
  - Product variants: imported the existing Own variant normalization policy.
  - Resources: added missing English and Bengali procurement, dispute escalation, and ordered/picked strings.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/SupplierCatalogActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnStatementImportView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductPimView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/presentation/OwnProductVariantView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** procurement method-scope correction `89e804f17f9443db22daa37d8e6181c669ce735d`; workspace/finance corrections `20709cbafaf26f02c5273d51aa4430918463121b`; Own feature corrections `27b5cbcffaec9c5265f248c2fb40c7601bf488a0`; localized resources and final build source `819c423f56accad9697542d8afa51bdc88b965f1`.
- **APK build evidence:** GitHub Actions Build Android APK run #2000 (`53087907952`) completed successfully. Debug APK artifact `mmbazaar-final-admin-debug-apk` was uploaded, size 6,831,520 bytes, artifact ID `18380278859`, SHA-256 `345e4819627c95b20c3a28a8eb9015005810ee4a320a59a92f3e3ae950e8e1f4`. Separate Build Debug APK run #17 also completed assembly and uploaded `mmbazaar-admin-debug-apk` (6,831,511 bytes).
- **Remaining limitations:** Unit Tests and Android Lint were skipped by design; no runtime installation/smoke test was performed. APK build success proves Gradle debug assembly and artifact upload only, not full feature correctness or production readiness.
- **Next single task:** Continue the governing Own Business backlog from Section 244's procurement traceability next task; do not repeat completed code or claim tests/lint as passed.


## 247. Own Procurement PO-to-GRN receipt and inspection history

- **Updated at:** 2027-01-01 12:07 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Purchase Order Receipt Traceability.
- **Blueprint alignment:** Own-only procurement ownership; bounded read models; immutable PO snapshots; append-only audit evidence; bilingual full-page PO detail.
- **Source-backed relationship:** own_business.goods_receipts.purchase_order_id is the explicit PO-to-GRN foreign key. Receipt lines join through goods_receipt_items.goods_receipt_id and purchase_order_item_id. Persisted GRN lifecycle audit actions are received_pending_inspection and inspection_completed; inspection actor/time/note are read from the receipt-item inspection columns. No product-name, timestamp, or vendor inference is used.
- **Implemented in this batch:**
  - Replaced the existing private PO detail read function without changing its RPC signature, product-management permission gate, authenticated-only grants, source RFQ/requisition references, or immutable PO line snapshots.
  - Added a read-only receipt_history projection using only goods_receipts.purchase_order_id = purchase_orders.id. The response is bounded to the newest 100 GRNs per PO; each GRN includes receipt metadata, its exact PO-linked lines, inspection quantities/status/actor/time/note, and persisted GRN audit events.
  - Audit projection is restricted to the exact GRN entity and the two persisted receipt/inspection lifecycle actions, with a 20-event per-GRN cap. No synthetic events are generated.
  - Added typed Own procurement receipt-history, receipt-line and audit-event domain contracts plus defensive JSON mapping.
  - Added PO detail request-sequence protection so an older response cannot replace a newer selected PO.
  - Rendered GRN history, supplier delivery reference, receipt actor/time/note, per-line received/accepted/rejected quantities, inspection status/evidence and audit events in PO detail.
  - Added English and Bengali labels. No receipt, inspection, stock, PO, invoice, payable or financial mutation behavior changed.
- **Changed files:**
  - supabase/migrations/20270101340000_own_procurement_po_grn_receipt_history.sql
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values-bn/strings.xml
  - docs/AGENT_PROGRESS_AND_HANDOFF_BN.md
- **Commit SHAs:**
  - Domain contract: e1e143c240bd16f541e9aed592e512e29b489973
  - Repository mapping: bf8a351f54be52110b391b266d614b9f8b950aab
  - Stale PO response guard: b7ff892ddcf8128038ec16599bf402a6655fe46b
  - PO detail UI: 2fe9827336fb6539a3826988d8a3161330c77e98
  - SQL read-model migration: ea6a2bec42f5af18987c3428dc06fe44cd473f5d
  - English strings: c4cec6c5e664ca63b5ac3d0d6b3ca8e1fff243a8
  - Bengali strings: 027616752d94f1033b74e99317c826a07cc69bc4
  - Progress/handoff: recorded by this documentation update.
- **Known limitations:** Migration is written but not applied. The first PO detail response exposes only the newest 100 GRNs; cursor pagination remains the next task. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Add keyset cursor pagination for PO receipt history using stable received_at/id ordering, preserve the first-page cap and bounded page size, and reject stale page responses when the selected PO changes. Keep the existing PO detail RPC and receipt/inspection mutations unchanged.


## 248. Own Procurement PO receipt-history cursor pagination

- **Updated at:** 2027-01-01 12:07 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / PO Receipt Traceability.
- **Blueprint alignment:** Own-owned procurement read contract; immutable GRN/inspection evidence; bounded keyset pagination; selected-record stale-response protection; bilingual full-page detail.
- **Source-backed continuation:** Batch 247 exposes the newest 100 GRNs in PO detail, ordered by `received_at DESC, id DESC`. This batch uses the same stable tuple as a keyset cursor and only the explicit `goods_receipts.purchase_order_id` relationship. No receipt or inspection mutation contract is changed.
- **Implemented in this batch:**
  - Added an authenticated, permission-checked read-only RPC for older GRN pages. The server clamps page size to 1–100, fetches one extra row for `has_more`, and returns the next cursor from the oldest visible row.
  - Each page retains the existing exact PO-linked receipt items, inspection actor/time/note, and the two persisted GRN lifecycle audit actions. No synthetic audit evidence is generated.
  - Added a typed page contract and repository mapper, consolidating the existing receipt JSON mapping into one reusable mapper.
  - Added controller cursor state, 30-row continuation requests, deduplication by GRN ID, stable descending merge order, retry-preserving failure behavior, and request-sequence/selected-PO guards against stale page responses.
  - Added a Load Older Goods Receipts action with English and Bengali labels. The initial detail remains capped at 100; a continuation probe can return an empty page when exactly 100 rows exist, after which the action is hidden.
  - Existing PO detail, receipt, inspection, stock, invoice, payable, and financial mutation RPCs remain unchanged.
- **Changed files:**
  - `supabase/migrations/20270101350000_own_procurement_po_grn_receipt_history_cursor.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Repository page mapper/RPC: `753175bf7285e1df9849722012af01d4ab504f50`
  - Domain page contract: `7fae3f9586ade161b7cbdb76ddfedd7c86a2f46b`
  - Controller pagination state: `ab01a110c90ed3fad51b2e60e3b41699bf44f718`
  - UI continuation action: `317c61c375ee4fc758394b88a41691033ca6f7a6`
  - English resources: `faa10e9cc7de09f65531e436525cd27d78d4a8ec`
  - Bengali resources: `0f9546f0f4efc4f6ac84f5664c8e267ace90132d`
  - SQL migration: `b1f4bbde6e04f6945f4e212b1869284822cb3c5b`
  - Progress/handoff: recorded by this documentation update.
- **UI/action traceability:** Own Business → Procurement → Purchase Order detail → Goods Receipt History → Load Older Goods Receipts. Continuation is read-only and appends unique older GRNs.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Inspect the Own Business PO-to-GRN relationship and the current goods-receipt detail contract for a read-only GRN-to-stock-movement provenance view, using only persisted stock ledger references; do not infer stock posting from receipt status or quantity.


## 249. Own GRN-to-inventory ledger provenance

- **Updated at:** 2027-01-01 12:07 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement ↔ Inventory explicit read-model integration.
- **Blueprint alignment:** Own Business stock ledger and immutable movement references; GRN/QC accepted quantities; read-only evidence; business application isolation.
- **Source-backed contract:** Accepted Own GRN lines create canonical rows in `own_business.inventory_purchases`. The durable unique provenance key is `inventory_purchases.source_receipt_item_id`, referencing `goods_receipt_items.id`. The read model joins only on this explicit key; it does not infer a posting from receipt status, timestamps, product name, quantity, or vendor.
- **Implemented in this batch:**
  - Added a migration replacing the authenticated GRN detail read model while preserving its existing RPC name, argument, permission gate, grants, receipt-line fields, and existing caller contract.
  - Added a nullable `inventory_posting` projection per GRN line, exposing only the exact linked canonical ledger row ID, quantity, unit cost, total cost, vendor/invoice snapshots, note, actor, and creation time.
  - Missing ledger evidence remains null. Accepted quantity with no ledger link is rendered as a reconciliation warning; zero accepted quantity is explicitly rendered as no posting expected.
  - Added typed inventory-posting domain contract and defensive JSON mapping.
  - Added selected-GRN request sequence protection so an older detail response cannot replace a newly selected GRN.
  - Added bilingual GRN detail UI for ledger evidence, posting quantity mismatch, vendor/invoice references, actor/time, and inspection note.
  - No stock, receipt, inspection, PO, payable, invoice, or financial mutation path was changed. No ledger row is created, repaired, or backfilled by this read-only batch.
- **Changed files:**
  - `supabase/migrations/20270101360000_own_grn_inventory_ledger_provenance_read_model.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** migration `b87a7c1738fb4269ed66b6ef89daa8e9e0f11524`; domain `6164f46fb5da35e61a11dba63a7097d5d2261893`; repository mapping `248265b1bd8f66a87ed79051c7b700764d14c52a`; stale-response guard `66329852d04f6b26b367648df201fdf1faba3415`; UI `6718afd070a367ddeff8c3d70f21e2b28315ebb4`; English strings `2a734c9a9e212bafaf683a7e067ac7b656880d3d`; Bengali strings `4f0c0b99ccfaebbc058e10a02e839577cc7ecc5a`; progress/handoff commit recorded by this documentation update.
- **UI/action traceability:** Own Business → Procurement → GRN detail → Inventory Ledger Provenance. Read-only evidence panel; no mutation action added.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`. This projection reports the purchase-ledger row, not historical stock-before/stock-after balances, because the canonical purchase ledger contract does not persist those balance snapshots.
- **Next single task:** Add a bounded, read-only GRN-level inventory provenance summary with reconciliation counts for accepted lines that have no unique ledger link or whose linked quantity differs from the accepted quantity. Keep this as a report only; do not auto-repair or mutate ledger records.

## 250. Own GRN-level inventory provenance reconciliation summary

- **Updated at:** 2027-01-01 12:18 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement ↔ Inventory read-only reconciliation.
- **Blueprint alignment:** Own Business data isolation; canonical inventory purchase ledger provenance; bounded read-only operational reporting; bilingual UI.
- **Source-backed relationship:** Summary counts are derived from goods_receipt_items and the canonical inventory_purchases.source_receipt_item_id reference. No status-, product-, timestamp-, vendor-, or quantity-based inferred linkage is used.
- **Implemented:** Extended the existing authenticated GRN detail RPC response with total lines, accepted lines, linked ledger lines, accepted lines missing a ledger link, linked lines with quantity mismatch, zero-accepted lines, accepted quantity total, and posted quantity total.
- **Implemented:** Preserved the existing RPC name/signature, product-management permission gate, authenticated grants, per-line inventory provenance projection, and receipt/inspection mutation behavior.
- **Implemented:** Added a typed summary contract, defensive JSON mapping with zero-safe defaults, and bilingual summary UI. Missing-link and quantity-mismatch counts are emphasized as reconciliation warnings.
- **Changed files:** supabase/migrations/20270101370000_own_grn_inventory_provenance_summary.sql; OwnProcurementContracts.kt; SupabaseOwnProcurementRepository.kt; OwnProcurementView.kt; values/strings.xml; values-bn/strings.xml; this handoff.
- **Commit SHAs:**
  - Domain summary contract: d5f2b90f1df1366317e5547eb030c695cc2fa4c4
  - Repository JSON mapping: 1f22b7963a79f01445fa85a47b885c7dc33aff2b
  - GRN detail summary UI: f90f7f69d6ec4d2d50e8e7a602afaf0536d15539
  - English resources: ca5dc038f97eb239c457536da84d88b4711a6f3b
  - Bengali resources: b7e1b6960b404e855d7d7e73ff97edc8c75f6faf
  - SQL migration: f70d23627c3aebfea7beeaa86563b55231970e9e
  - Progress/handoff: e1c0941a0e82da587cb709a3f4f6dec907e0a2d5
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed under CODE ONLY policy. Status remains CODE_WRITTEN_NOT_TESTED.
- **Next single task:** Continue the next Own Business procurement/inventory backlog item from the Master Blueprint and latest main-branch source. Preserve explicit ledger provenance and do not auto-repair historical rows.


## 251. Own Purchase Order inventory provenance reconciliation summary

- **Updated at:** 2027-01-01 12:22 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement ↔ Inventory read-only reconciliation.
- **Blueprint alignment:** Own Business procurement/inventory ownership; explicit source references; bounded read-only operational reporting; bilingual PO detail.
- **Source-backed relationship:** The PO summary is scoped by `goods_receipts.purchase_order_id = purchase_orders.id`; each GRN line is tied to its PO item through `goods_receipt_items.purchase_order_item_id`; inventory posting evidence is joined only by `inventory_purchases.source_receipt_item_id = goods_receipt_items.id`. No status, product, timestamp, vendor, or quantity-based inferred ledger link is used.
- **Implemented:**
  - Extended the existing authenticated PO detail read model with a PO-wide inventory provenance summary across all linked GRNs, independent of the first-page 100-row receipt-history display cap.
  - Added receipt-line, accepted-line, posted-line, missing-posting, quantity-mismatch, zero-accepted, accepted-quantity, and posted-quantity totals.
  - Preserved the PO detail RPC name/signature, product-management permission gate, authenticated grants, immutable PO item snapshots, source RFQ/requisition references, bounded receipt history, and receipt/inspection mutation paths.
  - Added a typed domain summary contract, defensive JSON mapping with zero-safe defaults, and bilingual PO detail UI. Missing posting and quantity mismatch counts are highlighted as reconciliation warnings.
  - No stock ledger row is created, repaired, backfilled, or mutated.
- **Changed files:**
  - `supabase/migrations/20270101380000_own_procurement_po_inventory_provenance_summary.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `8cbf7ca013adc3e8753fd229578f61f6b106cca4`
  - Domain contract: `6da29530df48ca942e408d828eb53969e7f12161`
  - Repository mapping: `b3fcf08da7ab28f85c1b6a53ca50c6fdf5ffea68`
  - PO detail UI: `57ccc581a5589f723f640ec1821bd90d9cd72ed4`
  - English resources: `be661455fed9b7eb85ee0ca5f78c4e2155b99f99`
  - Bengali resources: `e63400744d3d2c6e5f597001da410e0779c64d36`
  - Progress/handoff: recorded by this documentation update.
- **UI/action traceability:** Own Business → Procurement → Purchase Order detail → Inventory Posting Reconciliation. Read-only summary; no new mutation action.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Inspect PO detail and GRN detail reconciliation semantics for accepted quantity that has no explicit inventory posting, then add a bounded read-only cross-reference from each PO receipt line to its exact ledger entry where present, without exposing or mutating unrelated inventory records.


## 252. Own PO receipt-line exact inventory ledger cross-reference

- **Updated at:** 2027-01-01
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement ↔ Inventory explicit provenance.
- **Blueprint alignment:** Own-only business isolation; source-backed immutable ledger references; bounded read-only PO/GRN detail; bilingual UI.
- **Source-backed relationship:** Each receipt line links to a canonical Own inventory purchase only through `inventory_purchases.source_receipt_item_id = goods_receipt_items.id`. The PO boundary is additionally constrained by `goods_receipts.purchase_order_id = purchase_orders.id` and the line's explicit PO-item relationship. No quantity, product-name, timestamp, status, vendor or invoice inference is used.
- **Implemented:**
  - Extended the existing PO detail read model and keyset receipt-history page RPC to include the exact nullable inventory ledger projection on every receipt line.
  - Projection includes ledger entry ID, posted quantity, unit cost/total cost, vendor/invoice snapshots, note, actor and creation timestamp.
  - Reused the typed Own inventory-posting evidence model and defensive JSON mapping.
  - PO receipt-line UI now displays the exact ledger entry and highlights accepted-quantity mismatches. Accepted quantity without a ledger link is an explicit warning; zero accepted quantity is labelled as no posting expected.
  - Both the first 100 GRNs and older paginated GRNs use the same provenance contract.
  - No inventory, GRN, inspection, PO, invoice, payable or accounting record is created, repaired, backfilled or mutated.
- **Changed files:**
  - `supabase/migrations/20270101390000_own_procurement_po_receipt_line_inventory_provenance.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:** migration `f7f9bc6e278253829bacdd5deb42f24afb085e4e`; domain `5daddb878b7ef5cd479b83628b201d5a98b7f561`; repository `2fd98eba50c42c1bd54508fad52ed7dd01025932`; UI `d48ac7caa8b6fb04d220f50b6f9f5f4d90de9fa5`; resource commits recorded in the commit history.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow or runtime operation was performed, as required by PROJECT_GUIDE.md CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Continue Own Business Procurement ↔ Inventory reconciliation by adding a read-only per-PO-item roll-up of accepted GRN quantity versus ordered quantity and explicit ledger-posted quantity, while keeping receipt-line provenance as the sole ledger linkage and not treating unreceived or rejected quantity as stock.


## 253. Own Purchase Order item-level receiving and inventory reconciliation

- **Updated at:** 2027-01-01 12:18 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement ↔ Inventory read-only reconciliation.
- **Blueprint alignment:** Own procurement workflow; item-level traceability from PO → GRN receipt line → explicit Own inventory ledger source reference; no inferred stock relationship.
- **Implemented:**
  - Extended the authenticated Own PO detail RPC with a per-PO-item `receipt_reconciliation` projection.
  - Each PO item now reports GRN receipt-line count, accepted quantity total, rejected quantity total, exact ledger-posted quantity total, accepted lines missing a ledger link, and accepted lines with posted-quantity mismatch.
  - The aggregation is bounded to the selected PO item and its GRNs; ledger evidence is joined only by `inventory_purchases.source_receipt_item_id = goods_receipt_items.id`.
  - Preserved the existing PO detail RPC signature, product-management permission gate, authenticated grants, PO-level summary, source RFQ/requisition references, and bounded receipt history.
  - Added typed Kotlin fields with zero-safe defaults, defensive JSON mapping, and per-item reconciliation display in English and Bengali. Missing links and quantity mismatches are highlighted.
  - No unreceived or rejected quantity is represented as stock. No Inventory, GRN, PO, invoice, payable, or ledger record is created, repaired, backfilled, or mutated.
- **Changed files:**
  - `supabase/migrations/20270101400000_own_procurement_po_item_reconciliation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `9c305d0079cbc4543f79fe3db6c4f585abfdf276`
  - Domain contract: `db8d9515a14f1d9fa434ddbbff9ec3643b7f1f7b`
  - Repository mapping: `4415e9d28ed7ba336f383bbd4e1723b0a40266d3`
  - PO item UI: `b78c543c3867237ed3833394720e17f75414eed3`
  - English resources: `df321ffd5f949f3f8ba02b483c240c2aeee17d25`
  - Bengali resources: `2700221958040a76d6a221dc9202d5780c1e0e7e`
  - Progress/handoff: recorded by this documentation update.
- **UI/action traceability:** Own Business → Procurement → Purchase Order detail → PO item reconciliation and receipt-line provenance. Read-only; no new mutation action.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, or runtime operation was performed under `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Continue Own Business procurement integrity by reviewing the purchase-order item received-quantity semantics against GRN receipt totals, then add a read-only PO item discrepancy indicator for any mismatch between the stored PO received quantity and source-linked receipt quantities. Do not infer or mutate ledger data.


## 254. Own PO item stored received-quantity versus source GRN reconciliation

- **Updated at:** 2027-01-01 12:49 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement integrity and read-only reconciliation.
- **Blueprint alignment:** Own Business procurement data ownership; explicit PO-item → GRN receipt-line linkage; read-only reporting; bilingual UI; no inferred inventory relationship.
- **Source-backed quantity semantics:** The existing `admin_receive_own_purchase_order` mutation increments `purchase_order_items.received_quantity` when physical goods are received and creates `goods_receipt_items.received_quantity` in the same transaction, before inspection. Inspection later divides that physical receipt quantity into accepted and rejected quantities without changing the PO received counter. Therefore this reconciliation compares the stored PO received quantity against the sum of source-linked GRN `received_quantity`, not accepted quantity and not ledger-posted quantity.
- **Implemented:**
  - Added migration `20270101410000_own_procurement_po_received_quantity_reconciliation.sql`, replacing only the authenticated PO detail read model while preserving its signature, permission check, security-definer boundary, grants, source references, receipt history, and existing inventory provenance summary.
  - Each PO item now returns `receipt_quantity_total`, `received_quantity_delta`, and `received_quantity_matches`; the total is scoped through GRN rows belonging to the same PO and receipt lines explicitly referencing that PO item.
  - Added typed Kotlin fields and defensive JSON mapping with a safe default for older/null payloads.
  - Added bilingual PO detail display showing stored PO received quantity, source GRN physical receipt total, and signed difference; discrepancies are highlighted.
  - No PO, GRN, inspection, product stock, inventory purchase, ledger, invoice, payable, or accounting record is created, repaired, backfilled, or mutated.
- **Changed files:**
  - `supabase/migrations/20270101410000_own_procurement_po_received_quantity_reconciliation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `26acbba438952164163d2c0790ee8c0b0da24db6`
  - Domain contract: `3aed618ed6490bc8c6fc80cbe8fe290e581823ba`
  - Repository mapping: `87f5047c10b6e6d6831b3e991dbc59bbb613d00d`
  - PO item UI: `d9d33e8759b1870791e5eac9df439af0b54a9563`
  - English resources: `dddeb5a1f846664de78a493e70c4174c8e4497f1`
  - Bengali resources: `c244e2f5b5f91920b027cf140d57813995290f35`
  - Progress/handoff: recorded by this documentation update.
- **UI/action traceability:** Own Business → Procurement → Purchase Order detail → PO item receiving reconciliation. Read-only; no new mutation action.
- **Known limitations:** Migration is written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build, or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`; no runtime or production-readiness claim is made.
- **Next single task:** Add a PO-header-level read-only roll-up of the per-item received-quantity discrepancies so the PO summary can expose whether any item differs from its source-linked GRN receipt total, without changing PO status or operational records.


## 255. Own PO-header received-quantity discrepancy roll-up

- **Updated at:** 2027-01-01 12:49 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement integrity and read-only reconciliation.
- **Blueprint alignment:** Own-only procurement read model; PO item ownership; explicit PO-item → GRN receipt-line relationship; read-only discrepancy reporting; bilingual UI.
- **Implemented:**
  - Added migration `20270101420000_own_procurement_po_received_quantity_summary.sql`, extending only the existing authenticated PO detail read model.
  - Added a PO-header summary containing item count, discrepant item count, stored PO received total, source-linked GRN physical received total, signed net delta, and total absolute delta.
  - The aggregate uses a per-item lateral aggregate scoped to GRNs belonging to the selected PO and receipt lines referencing the exact PO item. Absolute delta is included so opposite item discrepancies cannot cancel out and hide the total discrepancy magnitude.
  - Added a typed summary contract, defensive repository mapping, and bilingual PO detail display. Any discrepant item highlights the header summary.
  - Preserved the existing PO status, PO/GRN/inspection mutation logic, accepted/rejected quantities, inventory provenance and ledger behavior. No operational data is changed.
- **Changed files:**
  - `supabase/migrations/20270101420000_own_procurement_po_received_quantity_summary.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - SQL migration: `3fb8c0ba8601e20481bd7400ce8c8a777c969484`
  - Domain contract: `aab7460a2b71fa1e92de346a86562ca1247e33f8`
  - Repository mapping: `cd15e366f61cea93ca9d2c997d5193ad9fe60032`
  - PO header UI: `111856acf87ec52595dc5c5c920c6a2853977af0`
  - English resources: `0d73603071caa8ce034c9882436ba6cc218ea82b`
  - Bengali resources: `42eb0f9c84e4b8b76d9ee7dfd2ceb7f62d309306`
  - Progress/handoff: recorded by this documentation update.
- **Known limitations:** Both migrations in Batches 254–255 are written but not applied. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build, or runtime operation was performed under `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Inspect the Own PO detail RPC's aggregate query plans and existing indexes for the new source-linked GRN quantity roll-ups; add only demonstrably missing, non-duplicate indexes after confirming current index definitions from repository migrations.


## 256. Own PO receipt reconciliation access-path index

- **Updated at:** 2027-01-01 12:49 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement query access-path optimization.
- **Blueprint alignment:** Own-only procurement ownership; bounded read-only PO detail; explicit PO item → GRN receipt-line → inventory ledger provenance.
- **Existing index coverage reviewed from repository migrations:**
  - `purchase_order_items(purchase_order_id, product_id)` is covered by its unique constraint.
  - `goods_receipts(purchase_order_id, received_at DESC)` is covered by `own_goods_receipts_po_created_idx`.
  - `goods_receipt_items(goods_receipt_id, purchase_order_item_id)` is covered by its unique constraint.
  - `inventory_purchases(source_receipt_item_id)` is covered by the partial unique provenance index `own_inventory_purchases_source_receipt_item_uidx`.
- **Gap identified:** The PO item-level reconciliation filters `goods_receipt_items` by `purchase_order_item_id`, which is not the leading column in the existing receipt-line unique index. This leaves the per-item lateral aggregate without a directly aligned lookup index.
- **Implemented:**
  - Added migration `supabase/migrations/20270101430000_own_procurement_po_reconciliation_indexes.sql`.
  - Added `own_goods_receipt_items_po_item_reconciliation_idx` on `(purchase_order_item_id, goods_receipt_id)`, including physical received, accepted and rejected quantities for the read-only aggregates.
  - Did not add duplicate indexes for PO header, GRN-by-PO, receipt-line-by-GRN or ledger provenance paths already covered by existing indexes.
  - No query, business record, stock, ledger, PO/GRN lifecycle, RPC signature, RLS policy or permission behavior was changed.
- **Changed files:**
  - `supabase/migrations/20270101430000_own_procurement_po_reconciliation_indexes.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHA:** migration `80e65a293d0fd47090ab81c712583a91a1f8c012`; progress/handoff commit recorded by this update.
- **Known limitations:** The migration is written but not applied. No EXPLAIN/query-plan execution, database query, build, compile, test, lint, audit, check, verification, CI/workflow, APK build or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy. The index choice is based on static query-predicate and migration-definition review, not measured production plans. Status remains `CODE_WRITTEN_NOT_TESTED`.
- **Next single task:** Continue Own Business procurement integrity from the Master Blueprint and latest main-branch code; inspect the next incomplete P0/P1 procurement capability and implement one bounded, read-only or workflow-safe feature batch. Do not begin Supplier or Reseller work before the Own Business completion gate.

## 257. Own Business PO expected inbound visibility

- **Updated at:** 2027-01-01 12:49 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement, Blueprint Section 6.4 and 6.7.
- **Blueprint alignment:** Purchase Order captures a promised/expected delivery date and expected inbound tracking. This batch exposes the existing PO expected date as read-only context; it does not create an appointment or alter delivery policy.
- **Implemented:**
  - Extended `OwnPurchaseOrderDetail` with nullable `expectedAt`, preserving a default for existing call sites.
  - Mapped the existing `expected_at` field returned by the authenticated PO detail RPC into the typed domain contract.
  - Displayed the expected inbound timestamp on the PO detail screen only when the source field is present and nonblank.
  - Added separate English and Bengali resource strings.
  - No schema, RPC signature, PO status, delivery appointment, supplier communication, receipt, inventory, payable or accounting record was changed.
- **Changed files:**
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Domain contract: `7ea637f21b1db89f76635258a4ee3471b44d3f07`
  - Repository mapping: `259907e604f5082a925a3208b94e7b1660b8ab7d`
  - PO detail UI: `29b7589849d9756e1a996e44192fe7f9599a57aa`
  - English resources: `36ae837450d0c80c21c8beba9ae0a0a4f561d306`
  - Bengali resources: `b8df0b699cef11f54aebc632111027cd0e395fc5`
  - Progress/handoff: this documentation update.
- **UI/action traceability:** Own Business → Procurement → Purchase Order detail → Expected inbound date. Read-only; no new mutation action.
- **Known limitations:** This code assumes the existing PO detail RPC returns the persisted `expected_at` field via `to_jsonb(po)`, as the current SQL read model does. No build, compile, test, lint, audit, check, verification, database query, CI/workflow, migration execution, APK build or runtime operation was performed under `PROJECT_GUIDE.md` CODE ONLY policy. Status remains `CODE_WRITTEN_NOT_TESTED`; no runtime or production-readiness claim is made.
- **Next single task:** Inspect the existing Own Purchase Order lifecycle and audit schema for source-backed PO revision history. Add a read-only, permission-checked, paginated PO change timeline only if the existing audit records provide stable event identity, actor, timestamp, action and reason. Do not invent cancellation eligibility or revision policy; record those as business-rule blockers if absent.

## 258. Own Business PO revision/audit timeline source review

- **Updated at:** 2027-01-01 13:06 +06:00 (Asia/Dhaka)
- **Status:** BLOCKED_BY_BUSINESS_RULE
- **Phase/Epic:** Phase B — Own Business only / Procurement audit integrity.
- **Blueprint alignment:** Procurement PO lifecycle and traceability; timeline must use persisted event identity, actor, timestamp, action and reason. No synthetic history or inferred revision/cancellation policy.
- **Source review:**
  - `own_business.procurement_audit` has a stable bigint identity, `actor_id`, `created_at`, `action` and JSONB `details`; its entity index supports scoped lookup.
  - The only PO-specific audit write found in the current migration history is the initial `purchase_order / issued` event. It stores PO number, subtotal and vendor ID, but no explicit reason/note field in the audit payload.
  - `purchase_orders.notes` is an optional PO memo, not a guaranteed reason for a lifecycle change; using it as a reason would misrepresent missing audit evidence.
  - Current PO schema and exposed mutation contract contain issuance and receiving, but no PO revision or cancellation command with a persisted reasoned audit event. GRN receipt and inspection events are separate entities and must not be presented as PO revisions.
  - Existing PO detail and receipt-history read models already enforce `private.can_manage_products()` and receipt history has keyset pagination. There is no PO change-event stream to paginate.
- **Decision:** No PO revision/change timeline was added. A timeline based only on issuance, or one that invents reasons/revision/cancellation events from mutable/current PO fields, would violate the handoff acceptance condition. No schema, RPC, Kotlin source, business record or lifecycle state was changed.
- **Business-rule blockers requiring owner approval before revision workflow implementation:**
  - Whether PO revisions are permitted after issuance, partial receipt, full receipt, invoice matching or payable creation.
  - Which header and line fields may be revised; whether quantity/cost/charges changes require approval and supplier acknowledgement.
  - Whether cancellation is allowed, under which lifecycle conditions, and how outstanding receipt/invoice references are handled.
  - Required reason, approver, actor permission and immutable before/after snapshot semantics for each revision/cancellation event.
- **Changed files:** `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md` only.
- **Validation:** Documentation/source review only. No build, compile, test, lint, audit, check, verification, database query, migration execution, CI/workflow, APK build or runtime operation was performed. No live database was queried; schema evidence is from repository migrations and source.
- **Next single task:** Continue Phase B with the next unimplemented Blueprint PO contract item: inspect and implement an Own-owned delivery-address snapshot on PO issuance and detail, only if no existing address snapshot contract is found. Keep it independent from Supplier/Reseller data and do not change revision, cancellation, receiving or financial policy.


## 259. Own Business PO delivery-address snapshot source review

- **Updated at:** 2027-01-01 13:06 +06:00 (Asia/Dhaka)
- **Status:** BLOCKED_BY_MISSING_SOURCE_CONTRACT
- **Phase/Epic:** Phase B — Own Business only / Procurement, Purchase Order issuance and detail.
- **Blueprint alignment:** A PO must retain the Own Business delivery destination applicable at issuance; the snapshot must be sourced from an authoritative Own-owned address record and remain stable after later address changes. Supplier and Reseller address data must not be substituted.
- **Source review:**
  - OwnProcurementOrderInput currently contains requisition/vendor/lines, expected date, freight/handling/other costs and notes; it has no delivery-address field.
  - issuePurchaseOrder sends only the existing p_requisition_id, p_vendor_id, p_items, p_expected_at, cost fields and p_notes to the existing issuance RPC. No address is supplied by the Android client.
  - OwnPurchaseOrderDetail has no delivery-address snapshot contract. The current authenticated detail read model in 20270101420000_own_procurement_po_received_quantity_summary.sql starts from to_jsonb(po) and adds procurement references, reconciliation and receipt history; no explicit Own delivery-address snapshot is added by this read model.
  - OwnProcurementVendor.address is a vendor address and is not an acceptable substitute for the Own Business receiving/delivery destination.
  - The exact authoritative Own Business warehouse/business delivery-address source and its lifecycle/selection rule could not be established from the source files reviewed in this batch. Adding an input, SQL column or fallback without that source would invent a business contract and risk snapshotting the wrong location.
- **Decision:** No Kotlin, SQL, RPC, UI, schema or business-record change was made. Delivery-address snapshot implementation is blocked until the authoritative Own Business destination source and selection rule are identified from the Master Blueprint and existing Own Business settings/schema. Do not use vendor address, user-entered free text, or an assumed first/default warehouse as a substitute.
- **Reviewed files:**
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt
  - app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt
  - supabase/migrations/20270101420000_own_procurement_po_received_quantity_summary.sql
- **Validation:** Static source review only. No build, compile, test, lint, audit, check, verification, database query, migration execution, CI/workflow, APK build or runtime operation was performed. Status remains CODE_WRITTEN_NOT_TESTED for the project overall; this batch is blocked and contains documentation only.
- **Next single task:** Trace the authoritative Own Business warehouse/delivery address from the Master Blueprint and existing settings/schema; only then implement the immutable PO issuance snapshot and expose it in PO detail. Keep the work isolated from Supplier/Reseller data and do not change PO revision, cancellation, receiving or financial policy.



## 260. Own Business warehouse/address source-of-truth review

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** BLOCKED_BY_BUSINESS_RULE
- **Phase/Epic:** Phase B — Own Business only / Warehouse & Inventory / Purchase Order delivery destination.
- **Blueprint alignment:** Master Blueprint Sections 6.4 and 7.1, plus E05 — a Purchase Order must retain its delivery address; warehouse/location/bin setup is an Own Business capability. Delivery destination must be sourced from an Own-owned operational address record, not borrowed from another business or inferred from unrelated profile data.
- **Source review:**
  - The Master Blueprint explicitly requires a delivery address on each Purchase Order and describes multiple warehouses, zones, aisles, shelves, bins and location labels.
  - The existing Own Business profile contract stores a single `business_address` alongside display/legal name and support contacts. Its owning settings RPC treats it as business identity/contact data; it is not a warehouse/location record and has no destination-selection semantics.
  - The scoped settings contract only owns language, timezone and theme preferences; it contains no warehouse or delivery-address setting.
  - The current Own procurement PO input and issuance repository contract contain requisition/vendor/line, expected date, cost and notes fields only. No delivery-address input or authoritative destination ID is supplied.
  - The current Own PO detail contract has no delivery-address snapshot. Existing PO source references and GRN/stock provenance do not establish a warehouse destination.
  - The current main-branch migration tree contains no Own warehouse/location/bin master contract. Vendor addresses are Supplier contact data and are not a valid substitute.
- **Decision:** No PO address field, SQL column, default warehouse, vendor-address fallback or profile-address snapshot was added. The available profile address cannot safely be represented as the warehouse receiving destination, and there is no persisted warehouse source to select from. No source record was changed.
- **Required implementation sequence:** Establish an Own-owned Warehouse Directory under Blueprint Section 7.1/E05 with explicit address and lifecycle fields, authenticated permission checks, immutable change audit and no implicit default. Then require an operator to select an active Own warehouse during PO issuance and snapshot its immutable address into the PO; historical PO snapshots must remain unchanged after later warehouse edits.
- **Reviewed files:**
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/settings/domain/OwnBusinessProfileSettings.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/settings/data/SupabaseOwnBusinessProfileSettingsRepository.kt`
  - `supabase/migrations/20261231530000_own_business_profile_settings.sql`
  - `supabase/migrations/20261231057000_scoped_settings_preferences_and_audit.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
- **Validation:** Static source/document review only. No build, compile, test, lint, audit, check, verification, database query, migration execution, CI/workflow, APK build or runtime operation was performed, as required by `PROJECT_GUIDE.md` CODE ONLY policy.
- **Next single task:** Implement the Own-owned Warehouse Directory (warehouse identity, address, active/archived lifecycle and append-only audit) as the authoritative destination source. Do not add a default warehouse or reuse Own profile/vendor address. After that, integrate explicit active-warehouse selection and immutable address snapshot into PO issuance/detail.


## 261. Own Business Warehouse Directory foundation

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Warehouse & Inventory / Blueprint Section 7.1 and E05.
- **Blueprint alignment:** Own-owned warehouse/location directory; explicit address source; multiple named warehouses; audited lifecycle; business isolation. This batch creates the authoritative destination source required by PO delivery-address snapshot work. No Supplier/Reseller address or record is reused.
- **Implemented:**
  - Added `own_business.warehouses` with unique code, name, structured address, country code, optional receiving contact, active/archived status, optimistic version and actor/timestamp metadata.
  - Added an append-only private warehouse event ledger with immutable before/after snapshots, request UUID idempotency, reason, actor and timestamp.
  - Added authenticated, server-authorized list, create/update and archive/reactivate RPCs using the existing Own product-management permission predicate. Archived warehouses remain visible for historical context and reactivation; archived records cannot be edited until reactivated.
  - Added a bounded, permission-checked warehouse audit-history RPC (latest 100 events) and typed Android mapping for event identity, event type, before/after snapshots, reason, actor and timestamp.
  - Added Own-owned domain/repository/controller contracts, optimistic-version handling, stale-load protection, mutation refresh recovery and explicit loading/error/success states.
  - Added a full-page bilingual Warehouse Directory with create/edit, archive/reactivate confirmations and per-warehouse immutable change history.
  - Registered the Own-only route and screen contract, injected the feature-owned repository in the application composition root, and wired it into the Own hamburger drawer/workspace.
  - Explicitly created no default warehouse. Every downstream PO must select an active warehouse; creating the first record does not silently assign it.
- **Changed files:**
  - `supabase/migrations/20270101440000_own_warehouse_directory.sql`
  - `supabase/migrations/20270101450000_own_warehouse_audit_history_read_model.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/domain/OwnWarehouse.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/data/SupabaseOwnWarehouseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/presentation/OwnWarehouseController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/presentation/OwnWarehouseView.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Warehouse schema and lifecycle RPCs: `29f2af57d13a2cae1964195f456879b404fd4874`
  - Domain contract: `286ce8a198f2e5d52ca6d65163d9a431c25d7bc9`
  - Repository: `32578804498627f719e461d1abc2e58cda557d3c`
  - Controller: `55e2d0f034c55001638115e2d0582403abdab64c`
  - Directory UI: `dbde717be044490c90b78f94a7e33888e6b00a4c`
  - English resources: `5b25b954fa49719353b590d9757ba96320e52925`
  - Bengali resources: `b96b0128d7b9791cb301ae8815a254e3aeb71b87`
  - Application DI: `82feae44853d53d99ee518183b6bc820c4b7c480`
  - Own workspace route wiring: `05c75827bb09b15c14effd70ff83b5f5440f8d02`
  - Route registry: `c2409a2eb3cac832be1b9316b3f61844c2d7dc02`
  - Screen contract: `44457c668a55ffedb1c69bb80d7801763749bf85`
  - Warehouse history read RPC: `a54f21ac8f0dc21e6facc33835c354a1dffa9f13`
  - Audit domain contract: `e41bb4aa16ed8dec814e73f2dcbcc50f0bc6353f`
  - Audit repository mapping: `d49d0381d5706bdd8dc79524cd9ed36c29df87e7`
  - Audit controller state: `d32dfb7abc5c56d433e8cdf46a0d903566270267`
  - Audit history UI: `059d4179e91097fb96cb86db8b11421c848f0b96`
  - History dialog retry correction: `6288e20f2279fd2f73b8acd9c1fa53bcada9cd08`
  - Activity history action wiring: `20130b55acc11ff6db8d51d554a94419a40f6aad`
  - History English resources: `32903459254d802ab24a1d709ae9a5943d515937`
  - History Bengali resources: `80041b4ad977f7313235c2c08239efa20f9c017c`
  - History loading state: `7c2b2967d6ea2f3ee4576b7e917773bc2103cd44`
  - Mutation feedback refresh correction: `cfed0d3e7e3b35aa714ac06ba711800a317d583a`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Business → hamburger drawer → Warehouse Directory → Create/Edit Warehouse; Archive/Reactivate with reason; Change History read-only. Server-side `can_manage_products()` authorization remains authoritative.
- **Known limitations:** This batch establishes warehouse master records and address provenance only. PO issuance does not yet select a warehouse or snapshot its address; that integration is the next task. Zones, aisles, shelves and bins are not yet implemented. The list is capped at 500 and discloses truncation; history is capped at 100 events per warehouse. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Extend Own Purchase Order issuance to require an explicit active warehouse selection, lock/revalidate that warehouse in the issuance transaction, and persist an immutable structured delivery-address snapshot on the PO; expose the snapshot in PO detail without changing historical PO rows or Supplier/Reseller flows.


## 262. Own Purchase Order explicit warehouse selection and immutable address snapshot

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Purchase Order issuance and detail.
- **Blueprint alignment:** Master Blueprint Sections 6.4 and 7.1, E05; PO delivery destination is now sourced from the Own-owned Warehouse Directory introduced in Batch 261. Supplier/Reseller records and address data remain outside this flow.
- **Implemented:**
  - Added nullable destination columns to Own purchase orders so pre-existing PO rows remain historically unchanged and are not backfilled from Own profile or vendor address.
  - Added a structured `delivery_address_snapshot` containing warehouse identity/code/name, complete address, receiving contact, source warehouse version and capture timestamp.
  - Added an update guard that rejects any later change to PO warehouse identity or captured address snapshot.
  - Replaced the destination-less quotation award path with an explicit `p_warehouse_id` contract. The previous two-argument award and destination-less PO issuer paths are no longer executable by authenticated clients.
  - PO issuance now locks the selected Own warehouse row in the same transaction, revalidates active status, captures the current structured address, creates the PO and updates requisition/quotation/RFQ lifecycle atomically. Warehouse edits/archive serialize against issuance through the same row lock.
  - Added a typed feature-owned `OwnWarehouseDestinationDirectory` read contract. Procurement consumes only the active destination option DTO, not the warehouse feature's private UI/controller state.
  - Loaded active destination options into procurement state with cancellation-safe loading and fail-closed refresh behavior. PO award UI requires an explicit operator selection; no first/only/default warehouse is silently chosen.
  - Extended PO detail mapping and UI to show the immutable destination snapshot, warehouse version and capture time. Historical POs without a snapshot are explicitly labelled as legacy with no recorded destination.
  - Updated the direct PO input/RPC contract to include a required warehouse ID and expanded the procurement screen contract to include selection, server revalidation and snapshot display.
- **Changed files:**
  - `supabase/migrations/20270101460000_own_procurement_po_warehouse_address_snapshot.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/domain/OwnWarehouse.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/data/SupabaseOwnWarehouseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - PO schema, locking issuer, immutable snapshot guard and explicit award RPC: `b6450f5f03c61e1272aa8d2058d408102d501e64`
  - Typed destination integration contract: `801d15d95d52d8af3cc5152723179a0d19bc3ae3`
  - Warehouse repository destination adapter: `372c104929117ba5f3cf413162118bb13852b758`
  - Shared warehouse repository DI: `bbd0075a23a59ce4843d7bbb467474ff065ddbcb`
  - Procurement destination DI: `c05b4e9af5a765eba9b232438f9b36af587277de`
  - PO snapshot domain contract: `df1e6cf475eb5c59a6527a17ee6c4e53194539f0`
  - PO award/direct issue RPC and detail mapping: `54b43486bf9f1794262c2049747d83a1dc1277a2`
  - Controller destination requirement: `6a9918a1f395d97a02d8e183bcef15a9e80ed239`
  - Cancellation-safe destination loading: `7d0a5f4a7b8b51f9a4473da81929e7f1da5ec0cd`
  - Explicit destination picker and PO detail presentation: `75f620b5d6ce276d8a45c11fff42477ef8539a80`
  - Activity award callback: `936f07fba97790e1d48ad2cdaed6ebd8dffb6840`
  - English resources: `256066129feb186161c0840965f16971cea403a2`
  - Bengali resources: `9a39c0d87b9c896a7b8cd8ddce3bebc24367b730`
  - Procurement screen action contract: `455b116b638a1dc374469fb0fedee55915c78bf2`
  - Fail-closed destination refresh correction: `7da3cfda7db187ffc7c16533a35b3eccbf1eff3a`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Procurement → submitted quotation → Issue PO → explicit active warehouse picker (initially unselected) → server-side lock/revalidation → PO detail delivery snapshot. No destination is inherited from vendor, profile or an implicit default.
- **Known limitations:** Existing POs issued before this migration intentionally have null destination snapshots; there is no safe historical source from which to backfill them. The current warehouse master is a directory/address source; zones, aisles, shelves and bins remain separate E05 work. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Continue Own Business E05 warehouse hierarchy by implementing warehouse zones, aisles, shelves and bins as warehouse-owned location records, with unique location codes, parent-child integrity, active/archive lifecycle and audited mutations. Preserve the new PO warehouse/address snapshot contract; do not alter historical PO snapshots.


## 263. Own warehouse Zone/Aisle/Shelf/Bin hierarchy

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Warehouse & Inventory / Blueprint Section 7.1 and E05.
- **Blueprint alignment:** Implemented the physical location hierarchy under an Own-owned warehouse: Zone → Aisle → Shelf → Bin. This is separate from Supplier/Reseller warehouse data and does not alter PO delivery-address snapshots.
- **Implemented:**
  - Added `own_business.warehouse_locations` with warehouse ownership, parent reference, strict location type, uppercase unique code per warehouse/type, name, active/archived lifecycle, optimistic version and actor/timestamp metadata.
  - Added a database parent guard enforcing same-warehouse parent ownership and exact parent type: Zone has no parent; Aisle requires Zone; Shelf requires Aisle; Bin requires Shelf.
  - Warehouse, parent and hierarchy level are immutable after location creation. Location name/code remain editable with a required reason.
  - Added parent-child lifecycle guards: active children must be archived before a parent; a location can be reactivated only while its warehouse and immediate parent are active. Parent/warehouse row locks serialize creation and reactivation against archive operations.
  - Added append-only location event records with request idempotency, before/after snapshots, actor, timestamp and reason, plus a bounded history read RPC.
  - Added authenticated list/create/edit/archive/reactivate/history RPCs with Own product-management authorization and no direct authenticated table writes.
  - Added typed Android location domain/repository/controller and a full-page bilingual location hierarchy screen. The warehouse directory now exposes a Locations action per warehouse; archived warehouses are read-only.
  - Registered a dedicated Own-only route and screen contract; wired the location repository through the application composition root and Own workspace.
- **Changed files:**
  - `supabase/migrations/20270101470000_own_warehouse_location_hierarchy.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/domain/OwnWarehouseLocation.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/data/SupabaseOwnWarehouseLocationRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/presentation/OwnWarehouseLocationController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/presentation/OwnWarehouseLocationView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/presentation/OwnWarehouseView.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Initial hierarchy schema/RPCs: `2027fb7985e457b151d6e4aac444170fa78c882a`
  - Hierarchy projection and expected-version correction: `4a8457acb45136899eebfb928a8867513fa17fb0`
  - Domain contract: `19368b3f25453313cbd08b54e86975910269d633`
  - Authenticated location repository: `4e2988617a663587bab0fc9e295776c09f25e0fc`
  - Location controller: `f65e685ff71e057d638face815daf9d32287c5ca`
  - Hierarchy page UI: `4c9c8153dce808e3ab34c7063934176807e2aa85`
  - Immutable parent editor/read-only correction: `bda5aa0100a3f46253c6cb7658d67e51eb4f59b8`
  - Location repository DI: `4d5027e1ab225e33543ac602f184f06ebc5b90a8`
  - Own workspace hierarchy wiring: `27d339b475db2a8983ba8a2632ef358acaee895a`
  - Warehouse-card Locations action: `0c56768b6f77ad62e7375b904443976732af8c90`
  - Hierarchy route: `74dde3634891dd76c1022aeccaf8ce9206ae5f5a`
  - Hierarchy screen contract: `d8605c6919eeeab06621fb5144d00f7b4e0f147c`
  - Parent field label correction: `479dd7046a27b72e2e1aae85e1d1022abcac027b`
  - English resources: `7a1531c4e48e12fabc2c2a7004b830adb33b6d45`
  - Bengali resources: `10b822dfa576d91fd1f448ecf7acc8181407e894`
  - Active warehouse and actor-bound lifecycle correction: `0d9fd89e9c64bb09292f3854fcbd4342337c394e`
  - Parent/warehouse reactivation lock correction: `77739b2499017b8adcf32cb5f9166d0ab5de4f47`
  - Stale history reset on warehouse change: `f489565eef7ff1c4335ddff8fa32d3842f9dff72`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Business → Warehouse Directory → selected warehouse → Locations → create/edit Zone/Aisle/Shelf/Bin; parent picker only shows active locations at the immediately preceding level; archive/reactivate with reason; read-only audit history.
- **Known limitations:** Bin-level inventory assignment, bin capacity, barcode/QR scanning and stock transfer between bins are not included in this batch. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Extend Own Inventory with bin-level stock location assignment and ledger-backed transfers between active bins, preserving the existing product-level stock ledger as the aggregate source of truth. Do not mutate stock balances directly or infer a default bin.


## 264. Own bin stock allocation and transfer ledger

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Inventory / Warehouse bin stock allocation.
- **Blueprint alignment:** Builds on the Own Zone → Aisle → Shelf → Bin hierarchy from Batch 263. Adds explicit bin allocation and transfer while preserving the existing Own product-level stock as the aggregate source of truth. No Supplier/Reseller inventory path is modified.
- **Implemented:**
  - Added a private append-only bin stock event ledger with allocation, release and transfer events, request UUID idempotency, reason, actor, aggregate stock snapshot, allocated totals and per-bin before/after balances.
  - Added database guards and authenticated RPCs for listing a bin's stock, allocating aggregate stock to a selected active bin, releasing a bin allocation, transferring allocation between two active bins, and reading movement history.
  - Allocation locks the Own product row and active destination bin, computes all-bin allocation totals from the immutable ledger, and refuses to allocate more than currently unallocated aggregate stock.
  - Transfer locks the product row and both bin/warehouse rows in deterministic order, revalidates both active destinations, refuses insufficient source balance and blocks transfer while allocation overage exists.
  - Release remains available for an archived bin so stale allocations can be cleared. Allocation and transfer are disabled for archived bins/warehouses.
  - Bin allocation, release and transfer never update `own_business.products.stock`; purchases, sales and stock adjustments continue to own aggregate stock. The bin subledger reports aggregate-vs-allocated overage and blocks further allocation/transfer until released.
  - Added typed Android models/repository/controller and a bilingual Bin Stock Allocation page reachable from each Bin location. Operators can explicitly allocate, release or transfer quantities, see aggregate/unallocated balances and inspect the append-only movement history.
  - Added a dedicated Own-only route/screen contract and application DI.
- **Changed files:**
  - `supabase/migrations/20270101480000_own_bin_stock_allocation_and_transfer_ledger.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnBinStock.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnBinStockRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnBinStockController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnBinStockView.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/warehouses/presentation/OwnWarehouseLocationView.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Bin stock ledger and allocation/transfer RPCs: `a139942f061665c64adacd15dbdc19beaf0392a4`
  - Typed bin stock domain: `8ee2e59bcd91654bfd2a0de593e644ef21ef713f`
  - Authenticated bin stock repository: `dd2acf1dde26b7224ab695cf379d5310d83117c6`
  - Bin stock controller: `d5b17a94cb30e0924f13076b283764bab3e25843`
  - Bin stock UI: `a396af7be55823bee791cc7bad2e66f0bd5de5fa`
  - Nullable directory state correction: `4a9a09e74b6b75e79e51cadd920783e70d7ef21b`
  - Bin stock repository DI: `044d071ce124b44a0bf77bfe429dd0ca0e080122`
  - Own workspace page wiring: `3297a27bde18ef4c6984644394581c55e5da7ecf`
  - Bin location action: `c44ce39f2df529edbacd9d1c63c337f3cb396b01`
  - Bin stock route: `54ac82656cb885d02fe0f7091ce03742bd1546ef`
  - Bin stock screen contract: `5739dc1911f2a3f624eaa977e0392560b82c9493`
  - English resources: `4e225125b166209250d93e1d8ddfb0d873d4429b`
  - Bengali resources: `5612494b3f0f18ae8a3afdab002633cceccf31a6`
  - Bin balance card filter correction: `9d3c6eb1824d2d0139e779946c127bb2dd1f7b04`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Warehouse Directory → selected warehouse → Locations → selected Bin → Bin Stock Allocation → explicit product and quantity selection → Allocate/Release/Transfer → immutable movement history.
- **Known limitations:** This is a location-allocation subledger, not a replacement for aggregate product stock. Existing stock-changing sales/GRN/return flows are not yet bin-aware; if aggregate stock later falls below the sum of bin allocations, the page surfaces an overage and blocks allocation/transfers until an operator releases the discrepancy. No default bin is created or inferred. Barcode/QR scanning and bin capacity rules are not included. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Integrate the bin allocation ledger with Own stock-changing workflows (GRN acceptance, customer dispatch/return and manual adjustment) so bin allocations remain consistent with aggregate stock. Require explicit bin selection at stock-in/stock-out, keep all product stock changes in the existing canonical stock functions, and never silently select a default bin.


## 265. Manual stock adjustment requires explicit bin assignment

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Inventory / Manual stock adjustment.
- **Blueprint alignment:** Manual product stock adjustment now requires a specific active Own Bin and updates the canonical aggregate stock plus bin allocation ledger atomically. The previous product-only adjustment path is retired for authenticated clients.
- **Implemented:**
  - Added a permission-checked active-bin list RPC sourced from the Zone → Aisle → Shelf → Bin hierarchy. No default bin is created or inferred.
  - Added a new manual adjustment RPC requiring request UUID, Own product, active bin, non-zero delta and reason. It locks the product and bin/warehouse rows in one transaction.
  - Positive adjustments update `own_business.products.stock`, append the canonical `inventory_adjustments` event and allocate the added quantity to the explicitly selected bin.
  - Negative adjustments require sufficient quantity in the selected bin, reduce aggregate product stock and release the same quantity from that bin in the same transaction. Aggregate stock cannot become negative.
  - Added idempotency through the shared bin stock ledger request UUID/fingerprint. The previous destination-less public adjustment RPC is revoked for authenticated callers, and the old strict private function now rejects calls without bin context.
  - Updated Android inventory repository/controller/view to load active bins, disable manual adjustment when no active bin is available, require an explicit bin choice, validate reason/quantity and call the new atomic RPC.
  - Updated the Own Inventory screen contract to trace explicit bin selection and atomic aggregate/bin ledger updates.
- **Changed files:**
  - `supabase/migrations/20270101500000_own_inventory_manual_adjustment_requires_bin.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Bin-aware adjustment and active-bin RPC: `ce4dff627a7cf27d42944d23c08380d07e40d6fe`
  - Inventory repository contract: `8710ed17998886066c40195bc1b81437b6243568`
  - Active-bin repository and new adjustment RPC client: `a14549c9d7eb98a0e88521a0a1ba85f72d5fb177`
  - Inventory controller: `f93764b90029ff69b148b5297610d1280f48e274`
  - Explicit bin selector UI: `279e9fbc125982453d699c256d1762e8ec7bb808`
  - Picker color correction: `8f2e01f19b44932428bbbd66227de58938344772`
  - Activity callback wiring: `db0f03122b24f77ee36f6409b2f71cc43a680177`
  - English resources: `9dd4bc829c372af4a5f46f1ae34bc6ef8e9e0357`
  - Bengali resources: `fb73764160fd447a5e866111055196df5f443bf7`
  - Inventory screen contract: `a805dcbf3e7fc12651c71fa6ccdac3dd0342395a`
  - Manual adjustment audit-path correction: `80861a6cb0147fe2b737d034edd7560a66e47d24`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Inventory → product → Adjust Stock → explicit active Bin picker (no initial selection) → signed quantity and reason → atomic aggregate stock and bin ledger adjustment.
- **Known limitations:** GRN acceptance, customer dispatch and return-restock flows are not yet bin-aware. Until those batches are complete, their existing aggregate stock mutations can create an allocation overage; the bin stock page surfaces the mismatch and blocks new allocations/transfers until released. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Integrate Goods Receipt Note acceptance with an explicit active destination Bin, updating the canonical aggregate stock, inventory purchase/receipt provenance and bin allocation ledger atomically. Do not infer a bin from the warehouse, PO or first available location.


## 266. GRN acceptance requires PO-matched active bin

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Procurement / Goods Receipt Note and Inventory posting.
- **Blueprint alignment:** GRN acceptance now uses the immutable delivery warehouse captured on the source PO and an explicit active Bin in that same warehouse. The existing aggregate product stock and inventory-purchase provenance remain canonical; the bin allocation ledger is updated in the same transaction.
- **Implemented:**
  - Added an explicit nullable `p_bin_id` to the GRN inspection contract. A Bin is mandatory whenever any quantity is accepted; a fully rejected GRN can complete without a Bin because it posts no stock.
  - The new inspection RPC locks the GRN and source PO, locks all affected Own product rows in deterministic order, then locks/revalidates the selected Bin and Warehouse.
  - Accepted quantities are rejected unless the source PO has a recorded warehouse/address snapshot and the selected active Bin belongs to that exact PO warehouse. Historical POs without a recorded warehouse cannot silently inherit a vendor/profile/first-warehouse destination; only rejected-only inspection remains possible.
  - Accepted quantity updates product aggregate stock, weighted purchase price, the existing `inventory_purchases` provenance record and the append-only bin allocation ledger atomically. The GRN receipt line ID is used as the immutable bin-event idempotency key.
  - Retired the old destination-less inspection RPC for authenticated callers.
  - Added a typed active-bin directory contract, included warehouse identity in bin options, and injected it into Procurement without exposing the Inventory repository implementation.
  - Procurement loads the GRN source PO detail and active bins; inspection UI shows the PO destination snapshot and requires an unselected-by-default Bin picker filtered to that warehouse. Missing PO snapshot or missing active bins blocks accepted quantities while still allowing full rejection.
  - Added bilingual destination, legacy PO and no-active-bin guidance.
- **Changed files:**
  - `supabase/migrations/20270101510000_own_grn_acceptance_requires_po_matched_bin.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnBinStock.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnBinStockRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/domain/OwnProcurementContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/data/SupabaseOwnProcurementRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/purchases/presentation/OwnProcurementView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Active bin directory contract: `69c32052ae145238dc299b36651638290f536f74`
  - Inventory repository active-bin implementation: `7692fef104819fbf8fa8c8eb06b92554a3a877f8`
  - Bin stock repository warehouse identity mapping: `058cd0ae4cae8c7e2ade53fe4d4953656d8dabc1`
  - Active-bin directory import correction: `f504ca5c2fd73e18be129c93b1e203bdd7900d94`
  - Application DI: `f57830059e2017898b356f34dcef138a1012940d`
  - GRN domain contract: `ab3144a5d58bf76a4a372e4360ac031899668bc8`
  - GRN inspection repository mapping: `a9b2624ba250ed628759c21b8d6c2f1214b02c85`
  - Procurement controller and source PO loading: `4b74da21db23b590c8f072b75d4cd3f9beb3a51c`
  - PO-matched Bin inspection UI: `8baa2f61ff45723cfcc31ef9e89e6c8a02efde22`
  - Activity DI and action wiring: `30ebceccd3de6e5ce72286fa5ae92a300168a9bc`
  - GRN bin acceptance RPC: `1ff63a3f811dde2346577420a92ccd3182d9acec`
  - Non-null PO snapshot guard correction: `46db0183f41549def102c524be2ee441fd25c31f`
  - English resources: `4c3759e0221be9f97a6d4b394df9dbea8f77ae39`
  - Bengali resources: `e23f3a99abbcf8150be1f16f62e9d24c8db5466d`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Procurement → Goods Receipt Note → Complete Inspection → show immutable source PO warehouse/address → choose an active Bin from that warehouse → enter accepted/rejected quantities → atomic aggregate stock, inventory purchase provenance and bin allocation posting.
- **Known limitations:** Customer dispatch and return-restock flows are not yet bin-aware. Legacy POs without a warehouse snapshot cannot post accepted stock through GRN inspection; rejected-only inspection remains available. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Integrate Own customer order dispatch and return-restock flows with explicit bin selection and the same append-only bin ledger. Preserve aggregate product stock as canonical and prevent dispatch/return from silently using or inventing a default Bin.


## 267. Order dispatch requires bin-aware stock consumption

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Orders / Picking, stock consumption and dispatch.
- **Blueprint alignment:** Order stock consumption now releases exact quantities from explicitly selected active Bins while deducting canonical aggregate product stock in the same transaction. Dispatch is guarded until the bin release ledger matches every consumed reservation.
- **Implemented:**
  - Added `source_order_id` provenance to the immutable bin event ledger.
  - Added an authenticated bin-aware order stock consumption RPC. It requires assignments that exactly cover every unexpired active reservation, locks Own products before active Bins, checks aggregate stock and per-bin balances, deducts product stock, writes inventory adjustment/reservation events and releases the corresponding bin allocations atomically.
  - The consumption operation is idempotent for completed orders only when the recorded bin release totals exactly match consumed reservation quantities. Legacy consumption without bin provenance is not silently accepted.
  - Revoked the old destination-less stock consumption RPC for authenticated callers.
  - Added a database dispatch guard: an order cannot transition to dispatched while reservations remain active, no consumed reservations exist, or the source-order bin release ledger does not reconcile with consumed quantities.
  - Added active-bin directory loading to the Orders controller and a per-product Bin picker with no default selection. The operator assigns every reserved product quantity to an active source Bin before stock consumption.
  - Dispatch UI is disabled until every reservation is consumed. The server trigger remains authoritative.
- **Changed files:**
  - `supabase/migrations/20270101520000_own_order_dispatch_requires_bin_stock_consumption.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Bin-aware stock consumption and dispatch guard: `5e9a5cf377686a0e711bc4196e21ef63cee63c6a`
  - Order domain assignment contract: `b15b0cdf2e09fc06e09773ccaeea8e853510dce2`
  - Order repository RPC payload: `ec03efae7bca1692041bd9b7dbcd18cb22d88702`
  - Orders controller active-bin loading and validation: `5a631428d18e9e387c80856f7a2323080e8d8460`
  - Order detail bin picker and dispatch gate: `e52490ffc977b92b311bfd200750bc0494f74cb7`
  - Activity DI/action callbacks: `1a6b21821f3ccec27493e19a21dd19a7c3beb7cf`
  - English resources: `456384d867d98a9f505e5cc377c7293847c83151`
  - Bengali resources: `2045f1c9e6ddcc608c2696caa1da129804923851`
  - Order screen contract: `c2ced53482d1508857ff935221af3655f93a5f38`
- **UI/action traceability:** Own Orders → packed order → Consume Reserved Stock → assign an active Bin per product → atomic aggregate decrement and bin release → dispatch enabled only after successful consumption and server-side ledger reconciliation.
- **Known limitations:** Historical orders whose reservations were consumed before bin provenance existed are not auto-assigned to a guessed Bin and will be blocked from dispatch until explicitly reconciled. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Require explicit destination Bin assignments for Own order stock recovery and customer-return restock, preserving QC and idempotency provenance.

## 268. Order stock recovery and customer-return restock require explicit bins

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Orders / Return, recovery and restock.
- **Blueprint alignment:** Accepted quantities from pre-dispatch recovery, return-to-origin and customer returns now enter canonical aggregate stock and an explicitly selected active Bin in the same transaction. Rejected quantities are never allocated.
- **Implemented:**
  - Added append-only recovery-bin batch fingerprints and per-recovery-item Bin assignment records. Existing immutable recovery receipt/item records remain immutable; Bin provenance is stored in a companion ledger.
  - Added deferred database constraints requiring every QC-accepted recovery item to have exactly one matching active Bin assignment with matching product, quantity, receipt, consumption link and inventory-adjustment provenance.
  - Wrapped the existing canonical recovery routines so stock/QC validation and aggregate inventory adjustment remain unchanged, while each accepted recovery line also writes an immutable bin allocation event in the same transaction.
  - Recovery idempotency now includes the explicit Bin assignment fingerprint. Reusing a recovery idempotency key with different Bin destinations is rejected.
  - Updated recovery history to expose the assigned Bin.
  - Added one active destination Bin picker per recovery line. Accepted quantities require a selected active Bin; rejected-only lines require no Bin. Controller and server both revalidate.
  - Applied the same contract to pre-dispatch recovery, return-to-origin and customer-return restock.
- **Changed files:**
  - `supabase/migrations/20270101530000_own_order_stock_recovery_requires_bin.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Bin-aware recovery and customer-return RPC wrappers: `a1883a0fa69450730be06d42005b50bee53005d6`
  - Recovery domain model and assignment payload: `b15b0cdf2e09fc06e09773ccaeea8e853510dce2`
  - Recovery repository payload and history mapping: `ec03efae7bca1692041bd9b7dbcd18cb22d88702`
  - Recovery controller validation: `5a631428d18e9e387c80856f7a2323080e8d8460`
  - Per-line recovery Bin picker and history display: `e52490ffc977b92b311bfd200750bc0494f74cb7`
  - English resources: `456384d867d98a9f505e5cc377c7293847c83151`
  - Bengali resources: `2045f1c9e6ddcc608c2696caa1da129804923851`
  - Orders screen contract: `c2ced53482d1508857ff935221af3655f93a5f38`
- **UI/action traceability:** Own Orders → return/recovery QC → set received and accepted quantities → choose an active destination Bin for every accepted line → canonical stock recovery plus append-only bin allocation → recovery history shows destination Bin.
- **Known limitations:** Recovery lines are assigned to one Bin each; split-bin receipt for a single recovery line is not exposed. Existing legacy recovery receipts created before Bin provenance may not have assignment records and are not silently backfilled. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Reconcile remaining stock-affecting Own workflows and audit/read models against the new Bin ledger, then continue with the next Master Blueprint module.


## 269. Retire direct purchase stock bypass and guard product merge

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Product and Inventory / Stock ownership guardrails.
- **Blueprint alignment:** Own stock inflow is now limited to the PO → GRN → QC → explicit Bin path. Product duplicate merge cannot discard or orphan any source product Bin ledger history.
- **Implemented:**
  - Retired the legacy direct product-purchase stock RPC for authenticated clients. The old private strict function now rejects direct purchase posting and directs the operator to the PO-backed GRN flow.
  - Kept the canonical purchase history/read model intact; GRN acceptance remains the supported path that writes inventory purchase provenance and the bin allocation ledger atomically.
  - Extended safe product-merge preview dependency counts with Bin stock ledger events. A source product with any Bin allocation, release, transfer or recovery event is blocked from merge; the merge RPC already relies on this preview and therefore inherits the guard.
  - Product creation already initializes aggregate stock to zero and product edits do not mutate stock; inventory changes remain in the explicit stock workflows.
- **Changed files:**
  - `supabase/migrations/20270101540000_own_stock_inflow_and_merge_guard.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Retire direct purchase posting and protect merge against Bin ledger history: `147ae4e7b080e8c9db979051c1f08ade37a68fd3`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Procurement → PO → GRN → QC inspection → explicit PO-matched Bin is the stock-in path. Own Product Duplicate Merge preview surfaces Bin ledger history as a blocker.
- **Known limitations:** No automated Bin allocation transfer is supported during product merge; the safe workflow blocks merge rather than guessing how to transfer location stock. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Extend the Own Inventory reconciliation read model and UI to report aggregate-stock versus total Bin allocation overage across all products, not only inside a selected Bin page.


## 270. Aggregate-to-bin inventory reconciliation

- **Updated at:** 2027-01-01 13:29 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Inventory / Reconciliation and audit visibility.
- **Blueprint alignment:** The canonical read-only inventory reconciliation now compares each Own product's aggregate stock with the total quantity allocated across all active and historical Bins, surfacing over-allocation as an explicit discrepancy.
- **Implemented:**
  - Extended `admin_get_own_inventory_reconciliation` with per-product total Bin allocation and overage quantities, plus aggregate counts for affected products and overage units.
  - Reconciliation uses the same append-only Bin ledger helper as Bin stock pages and write RPCs; it does not infer allocation from product location or mutate stock.
  - Added typed fields to the Own Inventory reconciliation domain model and Supabase mapper.
  - Inventory UI now shows total Bin allocation, aggregate stock and over-allocation per product, plus a summary count/quantity. Over-allocation is surfaced as a warning state.
  - Added the new reconciliation capability to the Own Inventory screen contract.
- **Changed files:**
  - `supabase/migrations/20270101550000_own_inventory_bin_allocation_reconciliation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Inventory reconciliation RPC: `17e8bd50bf931baa6c6f9316afc557eb5455b3a9`
  - Inventory reconciliation domain model: `17ee0c94c96fa50599d40f38854cddcc6facc95e`
  - Supabase reconciliation mapper: `54f1002096870023d54ad40e5668a41e9934cd64`
  - Inventory reconciliation UI: `50880378d6aeb245ca22f2ce5b75d00fb10496ab`
  - English resources: `00e6eed950dde21194f9dab22737c8b876dcb33b`
  - Bengali resources: `21ebe5c1354b5128119707ae582f1e0389056836`
  - Inventory screen contract: `369d51d346f51c1aa437c1aa3f8c2f5765fcb0a5`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Inventory → Reconciliation → per-product aggregate stock versus Bin allocation → overage count and units. This is read-only and links the warning to the product row.
- **Known limitations:** The reconciliation warning specifically measures over-allocation (Bin allocation greater than aggregate stock); unallocated aggregate stock is visible as the difference but is not treated as an error. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed under CODE ONLY policy.
- **Next single task:** Continue the Own Business Blueprint by reviewing the remaining stock write/read surfaces and then move to the next unfinished Own module only after stock provenance is closed.


## 271. Own Bin stock history location context

- **Updated at:** 2027-01-01 17:47 +06:00 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Inventory / Bin ledger read model and audit visibility.
- **Blueprint alignment:** Extends the append-only Own Bin ledger read path without changing aggregate product stock, event ownership, or the existing per-Bin history permission boundary.
- **Implemented:**
  - Enriched the existing per-Bin history RPC with source and destination warehouse/Bin labels for allocation, release and transfer events.
  - Kept event selection scoped to the requested Bin and preserved the existing newest-first bounded history response.
  - Added nullable typed source/destination labels to the Own Bin event model and mapped the new RPC fields in the repository.
  - Updated the history detail presentation to show the source and destination location context alongside event type, product, quantity, timestamp and reason.
  - No stock mutation, allocation arithmetic, idempotency behavior, or business policy was changed.
- **Changed files:**
  - `supabase/migrations/20270101560000_own_bin_stock_history_location_context.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/domain/OwnBinStock.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/data/SupabaseOwnBinStockRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/inventory/presentation/OwnBinStockView.kt`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Migration: `4d77512b491c73efe5d816e19efbb763f76a3356`
  - Domain model: `4c8d63fd51a73a79a7dd6580a6dc37341a002e1a`
  - Repository mapping: `7296ecf4f68d33b7f5288f7a8d2c97c48967a70f`
  - History UI: `32896be138053e2e8c50ebe3402513121a2a2a99` (location-label rendering update; supersedes the no-content commit)
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Warehouse Directory → selected Bin → Bin Stock Allocation → Movement History → event now displays source/destination warehouse and Bin labels when applicable.
- **Remaining work:** Stock-related audit/read surfaces outside the selected-Bin history may still need a consolidated cross-Bin ledger view. Existing aggregate inventory movement history remains its own product stock adjustment/purchase projection.
- **Blockers / approvals:** None. No business or financial policy was inferred. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Start the Own Business Delivery/Courier capability with the courier directory and service-coverage configuration (Blueprint §13.1). Keep courier records Own-only, expose a full-page permission-gated destination, and model rates/COD/SLA as explicitly configured values rather than inferred defaults; preserve the existing order shipment, return and finance contracts.


## 272. Own Business courier directory and service coverage

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Courier directory and service coverage.
- **Blueprint alignment:** Implemented Blueprint §13.1 and the added §13.11–§13.13 rules for isolated Own courier ownership, explicitly configured district coverage, fees, COD terms, SLA, lifecycle and immutable audit evidence.
- **Implemented:**
  - Added Own-only `own_business.couriers` provider directory with unique normalized code, contact channels, operational notes, optimistic version, active/archive lifecycle and created/updated actor metadata.
  - Added Own-only `own_business.courier_service_coverage` with district plus optional area/postal refinement, explicit delivery fee, remote-area surcharge, COD fixed and percentage fee, currency, minimum/maximum SLA and lifecycle.
  - Added append-only `private.own_courier_events` with request UUID idempotency, payload fingerprint, before/after snapshots, reason and actor for courier and coverage changes.
  - Added permission-checked server RPCs for listing, creating/updating courier profiles, creating/updating coverage, and archiving/reactivating both record types. All mutations use optimistic versions and request replay protection.
  - Added typed Kotlin domain contracts, Supabase repository mapping, coroutine state controller and a full-page Android Views screen for courier and nested coverage management.
  - Added bilingual English/Bengali resources, Own Business drawer entry, route registration, MANAGE_ORDERS gating, screen contract and Application dependency wiring.
  - Recorded courier policy in the Master Blueprint: no inferred courier charge or delivery promise; archived profiles/coverage are unavailable for new shipment selection.
- **Changed files:**
  - `supabase/migrations/20270101570000_own_courier_directory_and_service_coverage.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/domain/OwnCourier.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/data/SupabaseOwnCourierRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/presentation/OwnCourierController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/presentation/OwnCourierView.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Courier schema and RPCs: `ddcfacd71b88d4917a4da19137cb3ddb85e4af49` (final migration revision)
  - Courier domain: `9e9a3f362ed94e009bd8923c8c9e6bdece79c504`
  - Supabase repository: `e2a3493f3802e5f53d4f0796ca29f2a8b6c1aefd`
  - Controller: `0fb1b45a97b58665c76267ca1ab6fb61ad2bfbf7`
  - Android courier screen: `c2b13808efbe3816e69bb46c5fd7ffa8c38e642c`
  - Application DI: `f0455dee54734a81fb6914fcc0c027f071b19825`
  - Workspace integration: `5f10c3c603e2918573db692da4eb7f3f725cb1ad`
  - Route registration: `4f688aca09d8dfc7fdce5c61c3a609bf0e39ea43`
  - Screen contract: `b9944c1010f26b92c35ff1592a4f1e26b121936e`
  - English resources: `baba9515bfea779571ef5a21ae5647de3c7c9d54`
  - Bengali resources: `fea15dd6acbfa70b6963f5726336057d21087fe7`
  - Master Blueprint: `f99c5bb1a7ad124598bc6c053b2a0be16d8d37e2`
  - Progress/handoff: recorded by this update.
- **UI/action traceability:** Own Business drawer → Courier Directory → create/edit/archive/reactivate courier → nested service coverage → explicit rate/COD/SLA configuration. Server-side RPC authorization remains the final enforcement boundary.
- **Policy and assumptions:** District is required; area and postal code are optional refinements. Rates and SLA are required operator-entered values, not defaults. COD fee is represented as fixed plus percentage; no fee calculation is performed at this stage. Currency is an explicit ISO-style three-letter code, initially shown as BDT in the form but stored with each coverage record. No live courier API, webhook, manifest or tracking integration was claimed.
- **Remaining work:** Courier profile and coverage are configurable but are not yet consumed by the order shipment workflow. The next slice must bind an explicitly selected active courier/coverage to shipment preparation, snapshot its rate/COD/SLA terms on the shipment, and preserve historical snapshots if the courier directory later changes.
- **Blockers / approvals:** None for the directory/configuration slice. Live courier integrations and provider contract credentials are not included. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Extend Own order shipment preparation to select an active courier and matching active service coverage, persist an immutable courier/coverage/rate/COD/SLA snapshot on the shipment, and prevent dispatch preparation when no matching configured coverage exists. Read the existing shipment schema/RPC first; preserve the established stock-consumption-before-dispatch invariant and do not infer rates.


## 273. Own order courier selection and immutable shipment terms

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Shipment preparation integration.
- **Blueprint alignment:** Implements Master Blueprint §13.14–§13.16. Existing manual-carrier shipment preparation remains available; courier shipments now require an explicitly selected active Own courier and its active coverage.
- **Implemented:**
  - Added courier and coverage references plus immutable-at-dispatch courier/coverage JSON snapshots to Own order shipments.
  - Added a server-side guard requiring courier references and snapshots for courier-type shipments, while forbidding courier directory references on manual shipments.
  - Added a dedicated shipment-preparation RPC that locks/loads active courier and matching active coverage, snapshots the provider and all configured delivery/COD/SLA terms, and preserves existing packed-order and optimistic-version checks.
  - Extended shipment read model to return courier references and snapshots while retaining delivery-attempt history and returned-to-origin timestamp.
  - Updated Kotlin shipment contracts and Supabase mapper to carry courier IDs and snapshot payloads.
  - Added active courier and coverage selection to the shipment preparation dialog; courier name/contact are populated from the selected directory record.
  - Shipment detail now renders the saved coverage rate, remote surcharge, COD fee and SLA snapshot. Directory edits after preparation do not rewrite the stored shipment snapshot; after dispatch the database guard prevents snapshot changes.
  - Preserved the existing dispatch stock-consumption and Bin-ledger invariant; no dispatch operation or runtime action was executed.
- **Changed files:**
  - `supabase/migrations/20270101580000_own_shipment_courier_coverage_snapshot.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Shipment schema, guards and RPCs: `b2611f867bbf2152a7fade9fff5ca5de9d6ca3a9`
  - Shipment domain contracts: `8f382b07ea4ae35965f2df6efffd4917b1b167a2`
  - Shipment Supabase mapping: `2bf0ef2894eb9beb49714493efd5c82b1ff36ba2`
  - Shipment preparation/detail UI: `0a04ec4233121491117376995f51835b9b1d4476`
  - Workspace courier options: `2c9f673d1430d06f4072420e09eb427ca116ba3e`
  - English shipment labels: `e099698571310130f64a0a29a9a753f259de88d2`
  - Bengali shipment labels: `5b37e49188452fae1b8271ef3faf9c067987e9d8`
  - Screen contract: `369ad4a327059f00b0522f58fbc178b9a6353c61`
  - Master Blueprint: `f598259884aab5304e7b15e2fedcd81e5c799059`
  - Progress/handoff: recorded by this update.
- **Known limitations:** This batch captures configured courier and coverage terms at shipment preparation but does not yet implement provider API/webhook ingestion, manifests, multi-package shipments, pickup events or courier remittance reconciliation. Coverage is selected explicitly by an authorized operator; automatic destination matching and live carrier serviceability checks are not claimed.
- **Blockers / approvals:** No provider credentials or webhook signing secrets were supplied; external carrier API integration remains outside this code slice. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement the Own shipment tracking event ledger and operator event timeline with deduplication, append-only evidence and explicit failed-delivery/RTO outcomes; design a separate verified webhook ingestion boundary that does not accept unsigned public events or require exposing provider secrets in the Android client.


## 274. Own shipment tracking ledger, operator timeline and signed webhook boundary

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Tracking events and provider ingestion.
- **Blueprint alignment:** Implements Master Blueprint §13.17–§13.18. Tracking is append-only evidence and does not independently transition an order to Delivered or RTO.
- **Implemented:**
  - Added `own_business.order_shipment_tracking_events` with immutable event rows, operator/webhook source, courier/provider event identity, event location, description, raw provider payload, provider occurrence time and server recording time.
  - Added a unique provider-event identity index per courier, operator request UUID idempotency and payload fingerprint protection.
  - Added an authenticated operator RPC for manual tracking updates with shipment optimistic-version control.
  - Added a service-role-only provider ingestion RPC that resolves the registered Own courier and matching Own shipment tracking reference, deduplicates provider event IDs and rejects payload identity conflicts.
  - Added a Supabase Edge Function that verifies timestamped HMAC-SHA256 over the exact raw request body, rejects stale/replayed timestamps and oversized/invalid payloads, and keeps the service-role key and per-courier signing secrets server-side.
  - Added function configuration and Bengali/English provider onboarding documentation. Secret names are normalized to uppercase courier codes with non-alphanumeric characters replaced by underscores.
  - Extended the shipment read model, typed Kotlin tracking event contract, Supabase mapper and Own order detail UI timeline.
  - Added operator manual tracking-event entry from the shipment detail screen.
  - Tracking events, including provider-reported Delivered and Return-to-Origin, remain informational; the existing proof-of-delivery, delivery-attempt, order lifecycle and stock recovery controls remain authoritative.
- **Changed files:**
  - `supabase/migrations/20270101590000_own_shipment_tracking_event_ledger.sql`
  - `supabase/functions/own-courier-tracking-webhook/index.ts`
  - `supabase/config.toml`
  - `docs/OWN_COURIER_WEBHOOK_SETUP_BN.md`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Tracking event schema/RPCs: `ce7cbbb8a05e6b4837d2e4d9c07cb3067434af7c` (final migration revision)
  - HMAC webhook Edge Function: `7f9e5fdd56875be33e3677b8d4e71adb5732c8bd` (final secret-key normalization)
  - Function config: `5c9d190170129abe555e70ad564cbe4a05933aa5`
  - Webhook setup guide: `ec14e5ad2ee99861026d48737b2233dbcef4d89a`
  - Shipment tracking domain: `6b0da6873b3d497fa85f59abb3ee5c50829f8ef4`
  - Shipment tracking mapper: `27e2b0b38ebef032a154f31a583fc8d06d0ac33d`
  - Order tracking timeline UI: `c8527f3762a13e7f68e36727b93bf1faec74a9d1`
  - Operator event repository: `b97406179ef72c1fe56cac47685d58b2423ff387`
  - Operator event controller: `45f682887facf7e4883f22a3d2510bb7c1d4d93e`
  - Operator event dialog: `763216d7e8b716d7e4bcec34a3fbea05b1da9ec1`
  - Workspace action wiring: `975fafeced5edf79ac6cf585dbb21b54f1481213`
  - English tracking resources: `230c9fddcf0872cfabc7fb210d76592eaa66a1a7`
  - Bengali tracking resources: `1e963663f29294fc70bdbdc06cd165e806f3699b`
  - Master Blueprint: `3442fef8139497bd043a74d3582d7bf7eb660575`
  - Progress/handoff: recorded by this update.
- **Operational dependencies:** Each courier needs a separately provisioned high-entropy `OWN_COURIER_WEBHOOK_SECRET_<NORMALIZED_CODE>` Edge Function secret and a provider adapter configured to send the documented signed request. No live provider credential or webhook secret was created.
- **Known limitations:** The Edge Function is a generic signed adapter contract; carrier-specific payload adapters and provider onboarding remain external. Provider events do not trigger status changes. The manual event entry is available to authorized Own order managers only.
- **Blockers / approvals:** None for the ledger and signed ingestion boundary. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement Own courier COD collection/remittance and courier fee reconciliation against the existing Own payment collection and delivery-expense ledgers. Preserve append-only corrections/reversals, shipment/order references and separate finance permissions; do not treat tracking events as proof of collection.


## 275. Own courier COD remittance and fee reconciliation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / COD remittance and finance reconciliation.
- **Blueprint alignment:** Implements Master Blueprint §13.19–§13.21 by extending the existing Own customer collection settlement ledger rather than creating a parallel settlement source.
- **Implemented:**
  - Extended immutable Own collection settlement batches with courier reference, contractual expected COD fee and actual-fee variance fields.
  - Extended settlement allocation items with shipment/courier references, the immutable courier coverage snapshot and per-allocation expected percentage fee.
  - COD courier settlement now requires every allocated collection to belong to an Own courier shipment that is Delivered with proof-of-delivery and a saved courier coverage snapshot.
  - A COD batch must match the courier code or name for all selected shipments and cannot mix multiple courier providers.
  - Contractual COD fee is derived from the shipment snapshot: fixed fee once per distinct shipment plus configured percentage on each allocated collection amount. No current directory values are used to rewrite historic shipment terms.
  - The batch stores actual fee, expected contractual fee, fee variance, expected net remittance and actual-received remittance variance separately.
  - Existing bank/mobile-wallet settlement behaviour remains on the same ledger; COD-specific expected-fee fields remain null for non-COD batches.
  - Finance UI now displays expected COD fee and actual fee variance when present.
  - Updated Master Blueprint with the fee calculation, POD gate, single-courier batch rule and append-only reconciliation policy.
- **Changed files:**
  - `supabase/migrations/20270101600000_own_courier_cod_remittance_reconciliation.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - COD settlement schema/RPC and fee calculation: `461ffb1b04a13017c0705054a02f6f4f26de073d` (final migration revision)
  - Settlement domain model: `afc778d13dc24708a249dc9adffbd385667b3202`
  - Settlement mapper: `5dd6756319327d4e7757899d0b4157c6ca2102ef`
  - Finance settlement UI: `ef9a3309709a0164cf40e314410ce4b845638e69`
  - English resource: `570ebadf4c50cdba65d968b33a6678b8475dc187`
  - Bengali resource: `3c7cb1ace8955fbbcb1e973be49d4ab8950af198`
  - Master Blueprint: `05a815945738f2741ed0765a7d1c45ce05428dca`
  - Progress/handoff: recorded by this update.
- **Known limitations:** The fee formula treats the fixed COD fee once per distinct shipment and percentage per allocated collection line, as documented in the Blueprint. Actual courier statement ingestion and automated bank matching remain separate capabilities; operators still enter the batch's actual fee and actual received amount.
- **Blockers / approvals:** None for the Own COD settlement reconciliation slice. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement Own courier lost/damaged parcel claims with shipment-linked evidence, claim lifecycle, requested/recovered amount and append-only decision history. Do not treat a tracking exception alone as a confirmed loss or damage claim.


## 276. Own courier lost/damaged parcel claims and recovery

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Courier claims and after-sales recovery.
- **Blueprint alignment:** Implements Master Blueprint §13.22–§13.23. A tracking exception is not automatically treated as a confirmed parcel loss or damage claim.
- **Implemented:**
  - Added Own courier claim records linked to the canonical Own order, courier shipment and courier provider, with lost/damaged claim types and requested/approved/recovered amounts.
  - Claim submission requires at least one available private order evidence attachment belonging to the same order; evidence links are immutable.
  - Added submitted → under review → approved/rejected workflow with optimistic versions and reason-bearing append-only before/after decision events.
  - Approval/rejection requires finance permission. Approved amount cannot exceed the requested amount.
  - Added separate confirmed-recovery recording with reference and reason; finance permission is required and recovered amount cannot exceed approved outstanding balance.
  - Added typed Kotlin claim/evidence/event models, Supabase RPC mapping, Own order controller actions and order-detail UI for filing, reviewing, approving/rejecting and recording recovery.
  - Order detail displays claim evidence references and decision/recovery timeline. Claim currency is bound to the saved courier coverage snapshot.
  - No payout, accounting journal, stock disposition or claim auto-approval is performed by this module.
- **Changed files:**
  - `supabase/migrations/20270101610000_own_courier_claims_and_recovery_ledger.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Claim schema/RPC and evidence lifecycle: `9a34d2a54a424a4a9f9aa2accb2e0ed7959f564d` (final migration revision)
  - Claim domain and repository contracts: `11568b35ac5daa90ca2334a47496123b898ca8fb`
  - Claim Supabase repository and mapper: `adab7edcf16a009cfae3d9dea21d180b0b556404`
  - Claim controller: `48f5b3ae65144446b2d9a0c499212c8e88adc00b`
  - Claim order-detail UI: `02a465ccacdad2826800673431216e276980f699`
  - Workspace action wiring: `f9651ea93c5a26154908cf4bbea42c0bcb49d7cc`
  - English resources: `602315cc0c2ad1c16983124175dc7b13e70d66ea`
  - Bengali resources: `a5aba0b70e1f73797c3359c9bf080da0340683d0`
  - Master Blueprint: `476442ce2bbe2b394b497fcaa40f26a0ee4f60b4`
  - Progress/handoff: recorded by this update.
- **Known limitations:** The recovered amount is a confirmed receipt amount only; it does not post a finance journal or trigger an external payout. Claim assessment policy and acceptable evidence standards remain management-owned; the implementation does not infer liability from tracking events or automatically decide a claim.
- **Blockers / approvals:** None for claim intake and recovery tracking. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement an Own courier performance scorecard and service-selection report from recorded shipment, tracking, delivery-attempt, RTO, COD settlement and claim data. Display sample counts and data coverage; do not invent missing provider SLA outcomes or present incomplete records as measured performance.


## 277. Own courier performance scorecard

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Courier performance and service selection reporting.
- **Blueprint alignment:** Implements Master Blueprint §13.24–§13.25. Metrics use only recorded shipment, delivery attempt, tracking, claim and settlement data; sample counts and missing evidence are explicit.
- **Implemented:**
  - Added read-only all-time Own courier performance RPC with per-courier and per-coverage breakdown.
  - Added shipment totals, dispatched/delivered/RTO counts and delivery-success ratio based on terminal shipments only.
  - Added average dispatch-to-delivery hours using rows with both timestamps, failed delivery-attempt counts and tracking-event counts.
  - Added SLA-on-time rate only for delivered shipments with saved maximum SLA and both dispatch/delivery timestamps; added explicit missing-SLA and missing-timestamp counts.
  - Added claim count and finance-only approved/recovered claim amounts.
  - Added finance-only COD settlement count, contractual COD fee variance and remittance variance. These fields are omitted for viewers without finance permission.
  - Added Kotlin performance models, Supabase RPC mapping, controller loading/error state and a scorecard section within Own Courier Directory.
  - Added bilingual performance labels and documented metric definitions/permission masking in the Master Blueprint.
- **Changed files:**
  - `supabase/migrations/20270101620000_own_courier_performance_scorecard.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/domain/OwnCourier.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/data/SupabaseOwnCourierRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/presentation/OwnCourierController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/presentation/OwnCourierView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Scorecard SQL/RPC: `a40cc6a3348f49f826323df5618e3ec17c0c9bbf`
  - Performance domain: `9e4d06c624c7f6442ed4a5ae93d7048e8da6a21c`
  - Performance repository: `86b027f292fbe73af491f711b8a7caf663cbb19f`
  - Performance controller: `120f0334b76ed08d8cec2370932b6fee226789d0`
  - Scorecard UI: `8d70a12801d3d8c4b245e2631ab4c4674fa87a30`
  - Workspace action wiring: `6307f2c94e13e4dac9344abd30e425366584311d`
  - English resources: `22c5d9520a996f034f71123d29a9f4016258a288`
  - Bengali resources: `02346596fedbe3c0eb313eb2e1167b6cade47ff8`
  - Master Blueprint: `b7278585f73a790db6c8832703f5e4bae0f4c4e9`
  - Progress/handoff: recorded by this update.
- **Known limitations:** Report is all-time and does not yet offer a selectable reporting window. It reports coverage shipment counts and recorded SLA outcomes, not external market benchmarks or inferred carrier serviceability. Delivery success and SLA rates are null when the relevant sample is zero.
- **Blockers / approvals:** None for the read-only scorecard. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement destination-aware courier serviceability for Own order shipment preparation: normalize the order's recorded delivery district/area/postal information, filter active coverage records to explicit matches, and show the saved fee/surcharge/COD/SLA promise before selection. Never fall back to an unconfigured courier or infer remote-area surcharges.


## 278. Structured order destination and exact courier serviceability

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Destination-aware courier selection.
- **Blueprint alignment:** Implements Master Blueprint §13.26–§13.27. Courier matching uses explicit structured destination data; free-form address text is never parsed to guess district/area/postal code.
- **Implemented:**
  - Added structured Own order destination columns for district, area and postal code, with district required for new manual order intake and optional area/postal refinements.
  - Added a v2 manual order intake RPC with its own actor-scoped idempotency registry and destination-aware request fingerprint. The legacy manual intake RPC remains unchanged; the v2 wrapper uses an isolated inner idempotency key to prevent cross-version key collisions.
  - Added a read-only order destination RPC and typed detail mapping for structured destination fields.
  - Added Bengali/English manual order intake fields for district, area and postal code.
  - Shipment preparation now filters active courier and coverage options by exact district and every configured area/postal refinement.
  - Coverage options display delivery fee, remote surcharge, COD fixed/percentage fee and SLA before selection.
  - Added a database trigger that independently rejects courier shipment preparation unless the selected active coverage exactly matches the order's structured destination. Manual carrier handling remains available for legacy orders without structured destination.
  - Documented that legacy orders require an explicit destination amendment before courier selection; no parsing or inferred destination fallback is allowed.
- **Changed files:**
  - `supabase/migrations/20270101630000_own_order_delivery_destination_and_serviceability.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderIntakeController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderIntakeView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Structured destination, v2 intake and shipment coverage guard: `52ca2d56a852455162db96ad9f943870e8c29d55` (final migration revision)
  - Domain contracts: `312cf83e4e249c708f3810f6225c26c8d73b2b2c`
  - Intake controller: `aab15c028f06460cb6b331b1cba736e701a6d104`
  - Intake UI: `19ee9a95e1778ce32f085c9dd7804dea95ed2e42`
  - Workspace intake wiring: `801e357ad03ecee6d15c091947f2831316e60114`
  - Supabase destination persistence/read mapping: `16d3e3e3ca9be4e00b602c55006884d712082c77` (followed by validation update `5a1ae45919ac59fdf54c0f519c41fd197302543d`)
  - Order detail exact coverage filtering: `0dcc0abb20598891221240979d70e9448432a0f1`
  - Coverage term preview: `ff32b407ab1aebc7dbf8475ed3315396f6058786`
  - English resources: `7f07a7cb7b002d293ecd8a5931a6a0a052d76321`
  - Bengali resources: `fb49ae67a6e1a38b50003d7b7012a38aaf329cab`
  - Master Blueprint: `1d594461e6096a710d7ec3abdab976fb39e19aab`
  - Progress/handoff: recorded by this update.
- **Known limitations:** Existing orders created before structured destination fields remain without district/area/postal values and can continue with manual carrier handling. An explicit audited destination-amendment workflow is still required before those legacy orders can use courier coverage matching.
- **Blockers / approvals:** None for new-order destination capture and serviceability guard. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Add an authorized, versioned and append-only audited delivery-destination amendment workflow for legacy Own orders. It must capture district/area/postal corrections without rewriting the original free-form address or item/price snapshots, and enable courier selection only after the new structured destination is saved.


## 279. Audited destination amendments for legacy Own orders

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Legacy order destination correction.
- **Blueprint alignment:** Implements Master Blueprint §13.28–§13.29. Structured destination changes are separate from the original free-form address and order item/price snapshots.
- **Implemented:**
  - Added an optimistic `delivery_destination_version` to Own orders and an append-only private before/after destination event ledger.
  - Added an authorized destination amendment RPC with mandatory reason, district/area/postal validation, request UUID idempotency and stale-version rejection.
  - Destination amendments are blocked after courier assignment or dispatch. Manual carrier handling remains separate.
  - Extended the destination read RPC to include version and audit events.
  - Added Kotlin destination amendment contract, Supabase repository call, controller state refresh and order-detail dialog.
  - Order detail displays the structured destination and previous-to-next amendment history with reason and timestamp.
  - Preserved original free-form address, order item/price snapshots and order lifecycle state.
- **Changed files:**
  - `supabase/migrations/20270101640000_own_order_destination_amendment_audit.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Destination amendment schema/RPC/audit ledger: `322759f4e6abee45675154377a0531fe65a6c923`
  - Domain contract and event model: `ec0c302380fd7d98f603a3296e8d800b637dedc9` and `62109b8a8f4728064c562832af02a0505b90171e`
  - Destination repository: `153ca522daa0e18e306a26498fa207c1511b075d`
  - Destination audit mapping: `bfa95244d9ddc6a93b049aaf3400c5013d244e7b`
  - Destination controller: `5487827bba64d53944645af9e2f625448d68201c`
  - Order detail amendment UI: `c67a277b1ab4e9f96db1aebca5c6cef80b0e37d7`
  - Workspace action wiring: `cc35526b1f4ed4e33b53f61d7f7c14150fcd9805`
  - English resources: `580d696faf247ed4c96d59cd89e2264c326b095e` and `480b8c97d1f7416f3e8bdb0d1c7e87e2c396ef9c`
  - Bengali resources: `2fba9bc3c7cc632ef17789703f1805c11c35a2fd` and `a74c6bd869086bd665c0313fd669e5a17667dc49`
  - Master Blueprint: `b7533ee74a472adef797eb6f8cbae512b02e3a7f`
  - Progress/handoff: recorded by this update.
- **Known limitations:** The amendment flow does not rewrite or infer a full address and does not support corrections after courier assignment/dispatch. Those cases require a dedicated shipment correction or cancellation workflow.
- **Blockers / approvals:** None for pre-assignment destination correction. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement the courier delivery-fee/customer disclosure workflow so selected coverage delivery fee and remote surcharge are explicitly quoted and approved before dispatch, while preserving existing order totals, payment collection and settlement ledgers. Do not silently overwrite paid amounts or infer remote-area charges.


## 280. Courier delivery-fee disclosure and customer consent

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Customer fee disclosure and dispatch gate.
- **Blueprint alignment:** Implements Master Blueprint §13.30–§13.32. Courier delivery fee and remote-area surcharge are disclosed from the saved coverage snapshot; they are not silently added to order totals.
- **Implemented:**
  - Added shipment fields for quoted delivery fee, remote-area surcharge, disclosed total, customer consent channel/reference, consent timestamp and actor.
  - Added a database guard that requires customer disclosure evidence before a courier shipment can enter dispatched/delivered/RTO states and makes disclosure fields immutable after dispatch.
  - Added a dedicated save RPC that prepares the courier shipment, captures the exact coverage-snapshot quote and records the operator-entered customer consent channel/reference.
  - Added a separate read RPC for disclosure evidence; Kotlin shipment models and repository now retrieve the quote and consent details.
  - Shipment preparation UI previews delivery fee + remote surcharge + total before consent, displays COD and SLA terms, requires a consent channel and confirmation reference, and shows saved disclosure evidence in order detail.
  - Manual carrier shipments remain unaffected.
  - No order payable amount, delivery charge, paid amount, collection, settlement or accounting ledger is changed by this disclosure feature.
- **Changed files:**
  - `supabase/migrations/20270101650000_own_courier_delivery_fee_customer_disclosure.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Disclosure schema, guard and RPCs: `6b190c9098870213cfca511c294832c8ba0cc291` (final migration revision)
  - Shipment disclosure contracts: `0ff20ebedd2567d15bb67250ed342623c24d3f55`
  - Shipment disclosure repository: `5a3fb98d9ba1fba791c40002d4945faff866e03a`
  - Customer consent UI: `2d6006c01f94b66a0b16be2f70fcaf2aea615f6f`
  - Quote preview: `28e52379e43bf8a17310604973ec8e08ca8c7f45`
  - Quote selection refresh: `54a163f67ca512c5b62e11d6d7d606b6d59413a5`
  - English resources: `0cd1de362ca1a4d1dbf8d5df752a4f6fd372b22c` and `fec4bdb5f0212486253785edd1fe8fc09ea1383c`
  - Bengali resources: `bda83d030e579d979634414e64dfb5fd2d71f0fa` and `e4509544bb8f327fa7179da8e15025a4629edabd`
  - Master Blueprint: `103138140d76c367720cf0042440b476750dde79`
  - Progress/handoff: recorded by this update.
- **Policy boundary:** The disclosure total is a quote only. Whether courier fees become a customer receivable or alter the order payable requires an approved pricing/payment policy and a separate ledger workflow.
- **Blockers / approvals:** None for quote capture and dispatch gating. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement courier manifest and pickup batch operations for prepared Own courier shipments, with immutable manifest membership snapshots, provider/route/date metadata, reason-bearing create/close events and dispatch linkage. Do not mark a shipment picked up or dispatched solely because it was added to a manifest.


## 281. Own courier manifest and pickup batch workflow

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Courier manifest and pickup batch.
- **Blueprint alignment:** Implements Master Blueprint §13.33–§13.35. Manifest creation and pickup confirmation are separate from shipment dispatch and do not change order/shipment status.
- **Implemented:**
  - Added Own courier manifest records with courier snapshot, route code, scheduled pickup time, notes, version and pickup confirmation metadata.
  - Added immutable manifest membership rows containing shipment version, tracking reference, courier snapshot, coverage snapshot, structured destination snapshot and customer fee-disclosure snapshot.
  - Added reason-bearing append-only manifest creation and pickup confirmation events with request idempotency.
  - Added candidate RPC that lists only prepared, consented, unmanifested shipments for active Own couriers.
  - Added manifest creation RPC that enforces one courier per batch and validates every selected shipment is prepared, consented and assigned to that courier.
  - Added separate pickup confirmation with mandatory courier handover/receipt reference and reason.
  - Added a database dispatch guard requiring a courier shipment to belong to a pickup-confirmed manifest before it can be dispatched.
  - Added typed Kotlin manifest models, Supabase repository, controller, full-page manifest/pickup UI, Own Business route, drawer navigation, screen contract and bilingual resources.
  - Creating a manifest or confirming pickup does not itself mark shipment status as picked up or dispatched; dispatch remains a separate action.
- **Changed files:**
  - `supabase/migrations/20270101660000_own_courier_manifest_and_pickup_batch.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/domain/OwnCourierManifest.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/data/SupabaseOwnCourierManifestRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/presentation/OwnCourierManifestController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/presentation/OwnCourierManifestView.kt`
  - `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminRouteRegistry.kt`
  - `app/src/main/java/com/mmbazaar/admin/core/navigation/AdminScreenContractRegistry.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Manifest schema, RPCs and dispatch guard: `033738e00e0f77f5df52f70b07e3b1f513ccf6b0` (final migration revision)
  - Manifest domain contracts: `8fe8e852cccca6064bac2f95ad913e314b1f57a3`
  - Manifest repository: `524ca44d12959277db1f487b590d0456dd040d5e`
  - Manifest controller: `a758b2215bd0d42c02f71444a46d0dbf46721a08`
  - Manifest UI: `411fad50795fe836e29f99afe0a06fd293850bd0`
  - Application DI: `f6213edecc947f41884ebc862ad3bab5bfe87441`
  - Workspace route integration: `6b59e689c6bb295d11573ef2c74fe62b99f1d28e`
  - Route registration: `97dca00edcd524e840fdc48ec0e5839fe670f521`
  - Screen contract: `aadcaabf9c4b3784772abfa0d705a9d0f306ec17`
  - English resources: `15f7f3ff69f6e20109b720a3cb21b1c00f1e1ca5`
  - Bengali resources: `d1cf51153451d066cc419fecdbc17f3bf146ba14`
  - Master Blueprint: `b3bc25b98503bc7e33927b3998ecd055569b4324`
  - Progress/handoff: recorded by this update.
- **Known limitations:** Manifest membership is immutable and the current workflow does not include manifest cancellation/reassignment. Create manifests only after the shipment selection and route are final. Provider-specific manifest export formats and live pickup webhook integration remain separate.
- **Blockers / approvals:** None for internal manifest and pickup evidence. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement multi-package and partial shipment support for Own orders, preserving one order across multiple shipment records, per-package courier/coverage/manifest snapshots, partial delivery attempts and order-level delivered/return reconciliation. Do not duplicate order revenue or consume stock more than once.


## 282. Own multi-package and partial-shipment backend foundation

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Multi-package and partial shipment.
- **Blueprint alignment:** Master Blueprint §8.11 and §13.4. An order-level shipment remains the parent commercial/lifecycle record; independent package records preserve per-package tracking, item allocation, courier/coverage and customer-disclosure snapshots.
- **Implemented:**
  - Added package records under the existing single order-level shipment parent, with stable package number/code, tracking fields, independent lifecycle status and optimistic version.
  - Added immutable per-package order-line allocation snapshots containing order item, product, quantity and unit-price/line-total snapshots.
  - Package creation validates the order lifecycle version, requires the packed order and prepared parent shipment, checks every allocated line against the canonical order detail snapshot, and prevents cumulative package allocation from exceeding ordered quantity.
  - Each package stores its own copy of the saved courier, coverage and customer-consent snapshots. Existing order-level price/payment totals and stock-consumption records are not modified.
  - Added package create/dispatch/deliver/return event history with request UUID idempotency, before/after state snapshots and mandatory reason.
  - Added package-level delivery attempts. A delivered attempt requires proof reference; failed attempts remain attached to the package and do not mark the order delivered.
  - Added package read projection with item allocations, tracking, events, attempt history and package-level delivered/returned/open counts.
  - Package transitions do not automatically change order lifecycle or consume/release stock; order-level reconciliation and courier-manifest package linkage remain separate follow-up work.
- **Changed files:**
  - `supabase/migrations/20270101670000_own_order_multi_package_partial_shipment.sql`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Package schema, allocation validation, lifecycle and projection: `3910097af38c4da48592e56915c572944b505836`
  - Package delivery-attempt lifecycle: `cd4f37f384b9644b835761bf8ac18aa5f677dc9e`
  - Progress/handoff: recorded by this update.
- **Known limitations:** This batch establishes the server-side package foundation only. The current Android order detail still consumes the legacy single-shipment projection; package creation/management UI and typed client mapping are not yet connected. Courier manifest membership still references the parent shipment, not individual packages. Order-level delivered/partial-delivered/RTO reconciliation is intentionally not inferred from package events yet.
- **Blockers / approvals:** No new commercial pricing, payment, refund, courier fee or stock policy was introduced. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement Kotlin package domain contracts, Supabase repository mapping/actions, controller state and Own Order Detail package UI for package creation, item quantity allocation, dispatch, delivery proof, failed attempts and package-level return. Keep the legacy shipment flow intact; do not run build/test/check/audit/verification.


## 282. Own order multi-package shipment registration

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Multi-package shipment foundation.
- **Blueprint alignment:** Implements Master Blueprint §13.36–§13.37. Packages remain children of one canonical order-level shipment, so order revenue, payment collection and stock consumption are not duplicated.
- **Implemented:**
  - Added package-level shipment records with package number, label, unique per-shipment tracking reference, optional weight/dimensions, status, proof and version.
  - Backfilled existing order shipments as Package 1 without creating additional orders, stock movements or payment records.
  - Added an idempotent, reason-bearing RPC to append up to 19 additional packages (20 total) only while the courier shipment is prepared and customer-consented.
  - Added read-only package listing and immutable package registration events.
  - Order-level dispatch/delivered/RTO status is mirrored to package status for the existing single-package workflow.
  - Courier manifest membership now snapshots the package list and manifest history exposes package counts.
  - Added typed Kotlin package models, Supabase mapping, controller action and order-detail UI for adding and viewing package tracking references and dimensions.
  - Package registration increments the shipment version so manifest creation and subsequent actions retain optimistic concurrency.
- **Changed files:**
  - `supabase/migrations/20270101670000_own_order_shipment_packages.sql`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/domain/OwnCourierManifest.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/data/SupabaseOwnCourierManifestRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/delivery/presentation/OwnCourierManifestView.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Package schema/RPC and manifest package snapshot: `d9f2a876bbe5ce2be6e827f5f5318cefb8b03662` (final migration revision)
  - Package domain contract: `945d0a88d7a193da333d88df3c85bec7822a60c0`
  - Package repository mapping and add RPC: `b0314db99eb88179b9416cb6fd15866be63b204b`
  - Package controller: `6e214e38df1cae037a3f0dcc413a67db4b210e5f`
  - Package order-detail UI: `b669e18ed97a480b9eea77017317aded874b2813`
  - Workspace package action wiring: `0b52ccdd4cc656584d9962bfe24a369236f0e833`
  - Manifest package model: `877014eb583e3858ae87a9ceb2f2cd76aa935cf1`
  - Manifest package mapping: `d4bcce7166304e6c1bfc0d84a37eea1c3587b86e`
  - Manifest package-count UI: `a176a3e7f47413dd96a9a7ac98768f3b38066994`
  - English resources: `644b72b6fd753a50692591680950c137ca102d9f`, `7773eb0b1afc37b2e18a4aac4407b748aed3e130`, `f7ef459f4d96d1a72c2446536c383cca4058f425`
  - Bengali resources: `e452da18584c09d5321cbaa68ea9dbde59ed021a`, `55a67064374da38d41c054368fbcce324765a02d`, `dce387a46cb553f946b499a1bac08099d6558ea7`
  - Master Blueprint: `ef21ea3c7ba62ee7469f35c44f5726b046681b71`
  - Progress/handoff: recorded by this update.
- **Known limitations:** Package metadata registration is complete, but package-specific delivery attempts, proof-of-delivery, partial delivery/RTO aggregation and package-level tracking webhook association remain the next implementation slice. Existing order-level delivery attempt workflow remains authoritative until that slice is completed.
- **Blockers / approvals:** None for package identity and manifest snapshot registration. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement package-level tracking event association, delivery attempts and proof-of-delivery, then derive partial-delivery/return status at the shipment/order level without repeating stock consumption, revenue recognition or customer collection.


## 283. Package-associated courier tracking events

- **Updated at:** 2027-01-01 (Asia/Dhaka)
- **Status:** CODE_WRITTEN_NOT_TESTED
- **Phase/Epic:** Phase B — Own Business only / Delivery & Courier / Multi-package tracking evidence.
- **Blueprint alignment:** Implements Master Blueprint §13.38. Package tracking events retain the exact package identity and remain informational evidence; they do not independently mark a package delivered or returned.
- **Implemented:**
  - Added nullable package identity to the append-only shipment tracking event ledger.
  - Added a service-role-only verified webhook RPC that resolves courier code plus exact package tracking reference and stores package ID with the provider event.
  - Updated the HMAC-verifying courier Edge Function to call the package-aware ingestion RPC. Existing signature, timestamp, size and provider-event deduplication boundaries remain.
  - Added an operator package-tracking RPC with package optimistic-version checks and idempotent request UUID.
  - Added read-only package-associated tracking event listing with package number and label.
  - Added Kotlin package identity fields to tracking events, package-aware repository mapping, controller action and per-package tracking event UI.
  - Tracking events do not mutate package or order status; delivery proof remains a separate controlled operation.
- **Changed files:**
  - `supabase/migrations/20270101680000_own_package_tracking_events.sql`
  - `supabase/functions/own-courier-tracking-webhook/index.ts`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/domain/OwnOrderContracts.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersController.kt`
  - `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrderDetailView.kt`
  - `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/res/values-bn/strings.xml`
  - `docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md`
  - `docs/AGENT_PROGRESS_AND_HANDOFF_BN.md`
- **Commit SHAs:**
  - Package tracking schema/RPCs: `04f24a1170ae2629c4019e232b15b7a173ba7ad4`
  - Verified webhook routing: `32a6f7921a3b555d70e03ec35fe58bb4ca818ad2`
  - Tracking event model: `32a2da1159143ca421a8b2e0c2fc4dd94b314c71`
  - Package tracking repository: `06d0a325abefb380d6e4cb699d995a8bccfdd2c6` and `a18092d0cf1cefe57928844cf9d8a6240e23d5c8`
  - Package tracking controller: `d2734fab5cb822563fb1291946d0fb48cc41a11f`
  - Per-package tracking UI: `f7722be3b0ae64dca9760675a1b7db522bc257e8`
  - Workspace action wiring: `17805494bb00404f935b85e785233d39e34e6457`
  - English resources: `730d498c8b0c04e8b75ea6d562a8ce034df4c4da`
  - Bengali resources: `1ed154a428c8e42e5982db27e03305237c8658ca`
  - Master Blueprint: `855abde05b8b520f45cd94ea48bd02ff9b05bb1c`
  - Progress/handoff: recorded by this update.
- **Known limitations:** Package-level tracking is evidence-only. Package-specific delivery attempts, proof-of-delivery, partial delivered/RTO aggregation and order-level lifecycle reconciliation are not implemented in this batch.
- **Blockers / approvals:** None for package tracking evidence. No build, compile, test, lint, audit, check, verification, migration execution, database query, CI/workflow, APK build or runtime operation was performed.
- **Next single task:** Implement package-level delivery attempts and proof-of-delivery with optimistic package versions. Aggregate the order to Delivered only when all packages are delivered; keep partial package outcomes explicit and prevent duplicate stock consumption or duplicate revenue/collection posting.
