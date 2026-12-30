# MM BAZAAR — Next-Generation UI/UX & Design System Blueprint

**Version:** 1.0 | **Status:** Proposed experience specification | **Branch:** main

> UI-র লক্ষ্য সুন্দর screenshot নয়। লক্ষ্য: কম সময়ে, কম ভুলে, কম cognitive load-এ জটিল ব্যবসা পরিচালনা। প্রতিটি স্ক্রিনকে কাজ সম্পন্ন করতে সাহায্য করতে হবে।

## 1. Experience ambition

MM BAZAAR-এর UI হবে একটি **Business Command Interface**: ERP-এর অসংখ্য menu-র বদলে role-aware cockpit, universal command/search, contextual workspace, live operational signals এবং guided workflows। UI হবে premium, calm, precise, fast, accessible এবং তথ্য-ঘন হলেও বিশৃঙ্খল নয়।

এটি generic admin template হবে না। Brand identity, visual language, interaction grammar, component system, motion, responsive behaviour এবং information architecture একসঙ্গে ডিজাইন করতে হবে।

## 2. Design principles

1. Action-first, dashboard-first নয়: user-এর পরবর্তী কাজ সামনে।
2. Progressive disclosure: সাধারণ কাজ সহজ; advanced control প্রয়োজন হলে প্রকাশ।
3. One source of truth: একই metric/order/status বিভিন্ন স্ক্রিনে ভিন্নভাবে দেখানো যাবে না।
4. Context preservation: detail খুলে ফিরে এলে filter, scroll, selection ও draft নষ্ট নয়।
5. Density with clarity: desktop-এ বেশি তথ্য, mobile-এ প্রয়োজনীয় তথ্য; কোনোটিই cramped নয়।
6. Feedback always: loading, saving, success, failure, stale/offline state স্পষ্ট।
7. Safe by design: destructive/financial action-এ preview, reason, confirmation ও approval।
8. Accessible by default: keyboard, touch, screen reader, contrast, zoom ও font scaling।
9. Personalizable within policy: saved views, compact/comfortable density, pinned tasks; permissions কখনো user preference নয়।
10. Delight through speed and coherence, decorative animation নয়।

## 3. Global application shell

### Desktop / laptop
- Left collapsible navigation sidebar with sector switcher and role-aware modules.
- Top command bar: global search/command palette, create action, notifications, help, profile.
- Breadcrumb + page title + contextual actions.
- Main workspace with adjustable content density and optional right context panel.
- Persistent task/approval tray where useful.
- Multi-panel layout for list-detail-review workflows.
- Sidebar can collapse to icon rail; labels appear on hover/focus with accessible tooltip.
- Avoid permanent giant header or oversized decorative hero consuming work area.

### Tablet
- Navigation rail or drawer based on width.
- Master-detail split view for orders, customers, tickets and approvals.
- Touch-friendly table/list controls.
- Context panel becomes overlay or second pane.

### Mobile
- Compact top bar with page title, back, search and critical action.
- Bottom navigation only for a small number of high-frequency destinations; other modules in grouped navigation drawer.
- Task-focused screens, full-width forms, sticky primary action where useful.
- Cards/list rows replace wide tables; filters open in bottom sheet.
- Quick actions must not obscure content or conflict with OS navigation.
- One-hand reach and keyboard-safe layout.
- Never squeeze desktop table into unreadable tiny columns.

## 4. Information architecture

Top-level navigation is organized around work, not database tables:

1. **Home / Command Center** — personal work queue, business pulse, exceptions, approvals.
2. **Orders** — order inbox, lifecycle, fulfillment, returns, exceptions.
3. **Catalog** — products, variants, categories, pricing and content.
4. **Inventory** — stock, warehouse, receiving, picking, transfers, counts.
5. **Suppliers** — supplier network, sourcing, purchase, quality and payables.
6. **Resellers** — onboarding, price lists, attributed orders, margin, settlement.
7. **Customers** — customer profile, history, support and consent.
8. **Finance** — payments, reconciliation, refunds, ledger, cash and reports.
9. **Delivery** — shipments, courier performance, tracking and claims.
10. **Growth** — campaigns, offers, experiments and analytics.
11. **Insights** — forecasts, scenarios, digital twin and decision journal.
12. **People & Operations** — staff, tasks, shifts, SOP and approvals.
13. **Automation & AI** — agent registry, runs, approvals, evaluations and audit.
14. **Reports** — governed metrics and exports.
15. **Settings & Governance** — access, policies, integrations, audit and system health.

Navigation is permission-filtered and sector-aware. Do not show inaccessible modules as active destinations.

## 5. Sector switcher and visual separation

Three workspaces:
- MM BAZAAR (Own Business)
- MM BAZAAR (Supplier)
- MM BAZAAR (Reseller)

Sector switcher must be globally visible in the shell, clearly show current sector, and confirm when a switch would discard unsaved work. Use a distinct but restrained accent/label per sector; do not rely on colour alone. Current sector scope must appear on relevant records, filters, exports and approval cards. Consolidated view is a separate explicitly labelled mode.

## 6. Home: role-based Command Center

No single overloaded dashboard for everyone. Build configurable role-based cockpit templates.

### Owner / executive cockpit
- Business pulse: sales, contribution margin, cash, order health, stock risk.
- “Needs decision” approval queue.
- Exceptions requiring intervention.
- Forecast vs actual with confidence and data freshness.
- Sector comparison and consolidated view with clear scope.
- Decision journal and scenario shortcuts.

### Order operations cockpit
- Live order queues by lifecycle state and SLA.
- Aging and stuck-order exceptions.
- Bulk actions only when safe and authorized.
- Search by order/customer/phone/payment/shipment reference.
- Quick open detail drawer without losing queue context.

### Warehouse cockpit
- Scan-first receiving, putaway, pick, pack, count and dispatch.
- Large tap targets, clear quantities and bin/location.
- Progress and mismatch warning.
- Offline/draft state unmistakable; no fake success.

### Finance cockpit
- Reconciliation inbox, unmatched transactions, settlement status.
- Cash position and upcoming payable/receivable.
- Period close checklist and audit evidence.
- Amounts, currency, dates and sign conventions consistent.

### Supplier cockpit
- RFQ/PO/GRN/quality issue timeline.
- Expected vs received quantity and cost variance.
- Supplier risk signals with source evidence.

### Reseller cockpit
- Reseller onboarding and verification state.
- Base price, reseller price and margin shown separately.
- Attributed orders, cancellations/returns and commission eligibility.
- Settlement readiness and payout history.

### Support cockpit
- Ticket inbox, SLA, priority and assigned owner.
- Customer/order context side-by-side.
- Verified policy snippet and AI-generated draft clearly labelled.

Every widget has definition, formula, date range, timezone, sector scope, source freshness, drill-down and permission-aware data.

## 7. Universal command palette and search

A global command surface (keyboard shortcut and visible search entry) supports:
- Search orders, products, customers, suppliers, resellers, payments and tickets.
- Jump to module/page.
- Start authorized common actions.
- Search help/SOP/policy.
- Ask natural-language questions over permitted business data.

Search results show record type, key identifier, status, sector and matching context. Natural-language answers cite source records and timestamp. AI cannot bypass permissions. Destructive commands never execute from ambiguous text; show a structured preview and approval.

## 8. Contextual workspaces

### List → detail → action
- Keep list context while opening detail in side panel on desktop/tablet.
- Full page on mobile, with reliable back-to-list state restoration.
- Timeline, key facts, related records, notes and actions in predictable tabs/sections.
- Pin critical identifiers and current status.
- Show provenance for imported or AI-inferred data.

### Record timeline
Unified chronological events with actor, timestamp, source and change summary. Filter internal/system/customer-facing events. Sensitive details obey access policy.

### Smart forms
- Group by task, not database schema.
- Inline validation and clear required/optional distinction.
- Autosave draft only when safe; show saved time and sync state.
- Conditional fields and progressive disclosure.
- Explain calculated values and show formula breakdown.
- Warn about unsaved changes and stale data.
- Keyboard-friendly tab order and mobile-friendly input types.

## 9. Visual design language

The final brand palette and logo must be approved; do not invent existing brand assets. Establish semantic tokens:
- Brand primary, secondary and accent.
- Neutral surfaces: canvas, panel, elevated panel, border.
- Semantic: success, warning, danger, info.
- Text: primary, secondary, muted, inverse.
- Focus ring and disabled states.
- Typography scale with Bangla/Latin font fallback.
- Spacing scale, radii, elevation, border widths and motion durations.

Visual direction:
- Calm premium enterprise aesthetic.
- Strong typographic hierarchy.
- Restrained colour, purposeful accent.
- High-quality data visualization with labelled axes and accessible legends.
- Consistent status badges with text/icon + colour.
- Consistent icon family and stroke weight.
- Avoid gradients everywhere, glassmorphism overload, excessive shadows, tiny low-contrast text and decorative charts without action value.

Bangla typography must be tested for line height, conjuncts, punctuation, truncation and mixed Bangla/English/number alignment.

## 10. Design system component inventory

### Foundation
Design tokens, typography, iconography, grid, breakpoints, elevation, motion, accessibility primitives.

### Navigation
App shell, sidebar, rail, bottom navigation, breadcrumbs, tabs, sector switcher, command palette.

### Inputs
Text, phone, email, number, money, date/time, date range, select, multi-select, autocomplete, search, file upload, scanner input, rich text, segmented control.

### Data display
Responsive table, card list, key-value grid, metric card, chart, status badge, avatar, timeline, activity feed, progress, empty state, skeleton, freshness indicator.

### Feedback
Toast, inline alert, banner, modal, bottom sheet, tooltip, popover, loading, retry state, offline indicator, error boundary.

### Workflow
Approval card, audit event, task item, assignment control, bulk action bar, stepper, confirmation preview, comparison view, diff viewer.

Every component requires documented variants, states, responsive behaviour, keyboard/touch behaviour, accessibility semantics, loading/error/empty states and visual regression coverage.

## 11. Data visualization standards

- Every chart states metric, unit, time period and aggregation.
- Axes start/scale honestly; no misleading truncation.
- Distinguish actual, target, forecast and simulation.
- Forecast shows uncertainty range and model/data freshness.
- Tooltips provide exact values and source context.
- Colour is never the only encoding.
- Provide table/download alternative for key chart data.
- Clicking a chart segment opens permission-filtered underlying records.
- Do not display vanity metrics without a decision or action.

## 12. Motion and micro-interactions

Use motion to communicate state, hierarchy and continuity:
- Short transitions for drawer/panel navigation.
- Subtle state change on save, approval, status update.
- Skeleton shimmer only when it improves perceived loading; respect reduced motion.
- No looping decorative animations.
- No animation blocking critical actions.
- Provide reduced-motion mode.

## 13. Trust, privacy and safety in UI

- Show current user, role, sector and relevant permission context.
- Mask sensitive customer/financial data unless authorized.
- Sensitive reveal may require re-authentication according to policy.
- AI output visually distinguished from verified system facts.
- Show AI sources, confidence and generated timestamp.
- Approval preview lists exact records and before/after values.
- Dangerous action uses typed confirmation only when risk justifies it.
- Never use dark patterns, deceptive urgency or hidden opt-outs.
- Audit and history are discoverable by authorized users.

## 14. Accessibility and localization

- Target WCAG 2.2 AA for web; equivalent native Android accessibility.
- Keyboard-only completion for every critical workflow.
- Visible focus, logical focus order, semantic labels and announced errors.
- Text zoom and system font scaling without clipping.
- Contrast checked for all states.
- Touch targets appropriate to platform guidance.
- Bangla and English language switching without layout breakage.
- Locale-aware dates, number separators, currency and timezone.
- Avoid hard-coded text; use translation keys.
- Screen reader output must announce status, amount, validation and action result.

## 15. Responsive and device behaviour

Follow `PLATFORM_AND_RESPONSIVE_EXPERIENCE_BN.md`. Android native and Web are distinct presentation clients sharing backend/domain contracts. Define and test a supported matrix; do not claim universal compatibility. Test low-end Android, slow/intermittent network, landscape, tablet, keyboard, browser zoom and screen readers.

## 16. UI performance budgets

Initial targets, to be validated by instrumentation:
- App shell interactive quickly on representative low/mid-range devices.
- Avoid blocking main thread; monitor Android jank and ANR.
- Web monitor Core Web Vitals and route transition performance.
- Search and list use pagination/server filtering.
- Keep table virtualization for very large datasets where appropriate.
- Image lazy loading and responsive sizing.
- Optimistic UI only for reversible actions; financial/stock status waits for server confirmation.
- Preserve drafts across recoverable interruption.
- Track task completion time, error rate and abandonment, not only page load.

## 17. UI testing and acceptance

For every screen:
- Loading, success, empty, error, offline, stale and permission-denied states.
- Responsive layouts at phone/tablet/laptop/desktop widths.
- Keyboard, touch, screen reader, zoom and font scaling.
- Bangla and English content, long names and large numbers.
- Visual regression on critical routes.
- E2E tests for complete business journeys.
- No inaccessible hover-only critical action.
- No clipped text, overlapping controls or accidental horizontal overflow.
- No fake data presented as actual production data.
- No placeholder buttons or dead navigation in released scope.

Critical end-to-end journeys:
1. Login → choose sector → open assigned work → complete task.
2. Order search → detail → verify → reserve/fulfil → audit trail.
3. Warehouse scan → pick/pack → dispatch.
4. Finance reconciliation → discrepancy review → approval.
5. Reseller price → attributed order → margin calculation → settlement.
6. AI recommendation → evidence → approval → execution → verification.

## 18. UX research and design validation

Before locking visual direction:
- Review leading enterprise products and best-in-class task workflows.
- Interview owner, order operator, warehouse, finance, supplier/reseller manager and support roles.
- Observe actual tasks and capture time/error baseline.
- Prototype low-fidelity information architecture first.
- Test navigation labels and sector switching.
- Test high-fidelity screens on actual Android phones and desktop browsers.
- Run usability sessions in Bangla and English.
- Track task success, time-on-task, misclicks, error recovery and user confidence.
- Iterate from evidence, not personal taste.

## 19. Design deliverables required before implementation

1. Product UX principles and information architecture.
2. Role/sector navigation matrix.
3. User journey and task flow diagrams.
4. Responsive wireframes for core workflows.
5. High-fidelity design for core screens.
6. Design token and component library.
7. Interactive prototype with critical navigation.
8. Accessibility and responsive audit.
9. UI state inventory and content guidelines.
10. Handoff specs and visual regression baselines.

## 20. Release quality bar

A screen is not complete because it renders. It is complete only when:
- The intended user can finish the task efficiently.
- All permissions and sector boundaries are correct.
- All states are designed and tested.
- Responsive behaviour works at supported breakpoints.
- Accessibility checks pass.
- Data is accurate and clearly scoped.
- Errors are recoverable and explainable.
- Visual system is consistent.
- Analytics measure usability outcomes.
- No placeholder or misleading control remains.
