# MM BAZAAR — Product Vision & Experience Standard

**Status:** Binding product and design direction, owner-approved 2026-12-30.

## Product ambition
Build a category-leading, enterprise-grade business operating platform for Own Business, Supplier Business and Reseller Business. The product must combine distinctive visual identity, operational completeness, speed, accessibility, financial correctness and trust. The owner is non-technical; the agent is accountable for implementation, integration, documentation and verification.

## Visual design principles
1. Distinctive premium identity, not a generic admin template.
2. Futuristic restraint: layered surfaces, refined gradients, selective glass/translucency, dimensional elevation, subtle luminous edges and restrained metallic accents. Avoid visual noise and excessive neon.
3. Strong hierarchy: primary task, current context, key status and next action are immediately clear.
4. Data-first visualization: every chart uses real defined data and shows title, unit, time range, legend where needed, loading/empty/error states and an accessible textual summary.
5. Central design tokens for color, typography, spacing, radius, elevation, border, motion and component states.
6. Responsive behavior across compact phones, large phones, tablets and applicable desktop/web surfaces. No clipped text or accidental overflow.
7. Accessibility: strong contrast, scalable typography, adequate touch targets, focus and screen-reader semantics, reduced-motion support.
8. Performance before spectacle: effects must not cause jank, slow startup, excessive recomposition, unnecessary network calls or battery drain.

## Design language
Maintain a token system for brand foundation, neutral surfaces, sector accent signatures, semantic status colors, Bengali/English typography, surface elevation, interaction states, purposeful motion and chart series. Sector accents must never replace semantic status colors. Validate exact palette and contrast against real screens rather than choosing fashionable colors blindly.

## Workspace identities
- Own Business: premium commerce and inventory operations, stock, purchasing, sales, fulfilment and finance.
- Supplier Business: supply-chain intelligence, supplier health, catalogue sync, handoff, delivery evidence, receivables and remittance.
- Reseller Business: partner commerce operations, onboarding, catalogue eligibility, pricing policy, order fulfilment, collection and payout.
Shared design primitives are allowed; business state, calculations, permissions and repositories are not shared.

## Required experience patterns
- Clear app shell, workspace and role context.
- Permission-scoped global search and sector-local search.
- Consistent page title, primary action and secondary actions.
- KPI definitions and source/time context where ambiguity is possible.
- Tables/lists with useful filters, sort, bounded pagination, safe bulk actions and row actions.
- Inline form validation, explicit save outcomes and safe draft handling.
- Confirmation and audit for destructive or financially material actions.
- Correct distinction between booked values, cash received, receivables, payables, expenses, refunds and adjustments.
- Loading skeletons, empty/error/offline/retry/success and permission-denied states.
- Searchable activity history, actionable notifications and controlled exports.

## Screen acceptance bar
A screen is complete only when its purpose is obvious; hierarchy and spacing work at supported sizes; Bengali/English labels and long values fit; controls have real behavior or a clear disabled reason; data, units and freshness are accurate; loading/empty/error/success/denied states exist; accessibility and performance are addressed; and it follows the design system and sector identity.

## Implementation direction
Use modern, maintainable native Android patterns compatible with the repository: state-driven UI, lifecycle-aware data, typed contracts, secure networking, bounded pagination, structured errors, safe caching and automated tests. Add dependencies only for justified requirements. Do not claim a technology is “the world's best” without evidence.

3D, glass, glow, gradients and animation are tools, not mandatory decoration. Use them selectively. Avoid heavy blur, continuously animated backgrounds, unreadable metallic text and effects that reduce battery life or interaction clarity.

## Definition of done
The design system is complete only when tokens, components, states, responsive behavior and accessibility guidance are implemented and used consistently. A screen is complete only when it meets this acceptance bar and is wired to its real business contract.
