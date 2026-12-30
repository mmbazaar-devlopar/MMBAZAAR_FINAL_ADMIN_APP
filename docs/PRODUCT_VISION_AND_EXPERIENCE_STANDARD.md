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

## 7. Approved visual foundation and color tokens

The following is the initial canonical palette for implementation. It is a coherent brand system, not a mandate to paint every surface gold or every screen with gradients. Use tokens only; do not scatter raw color literals through screens.

### 7.1 Dark appearance (primary Admin experience)

| Token | Hex | Purpose |
|---|---|---|
| `brand.gold` | `#E7B95C` | MM BAZAAR brand accent, selected highlights and premium emphasis |
| `brand.goldStrong` | `#F2CC7A` | High-contrast gold highlight on dark surfaces |
| `brand.ink` | `#17130B` | Text/icon on gold-filled controls |
| `surface.canvas` | `#0A1220` | Main app background |
| `surface.base` | `#101B2B` | Primary cards and panels |
| `surface.raised` | `#17263A` | Elevated cards, menus and dialogs |
| `surface.overlay` | `#203149` | Hover/pressed/selected overlay where appropriate |
| `border.subtle` | `#293A50` | Dividers and low-emphasis outlines |
| `border.strong` | `#496078` | Focus and high-emphasis outlines |
| `text.primary` | `#F4F7FB` | Main text |
| `text.secondary` | `#B7C3D2` | Supporting text |
| `text.tertiary` | `#8797AA` | Metadata and hints, subject to contrast validation |
| `icon.default` | `#D6DFEA` | Neutral icons |

### 7.2 Sector signatures

| Workspace | Accent | Hex | Usage |
|---|---|---|---|
| Own Business | Emerald teal | `#39C6B0` | Own workspace identity, chart series and selected sector controls |
| Supplier Business | Clear cobalt blue | `#6AA8FF` | Supplier identity, sync and supply-chain visualization |
| Reseller Business | Soft electric violet | `#B49AFF` | Reseller identity, partner and payout visualization |

Sector accents identify workspace ownership only. They must not communicate success, warning, error or payment status. Never use color as the only status signal; pair it with text/icon/shape.

### 7.3 Semantic colors

| Token | Hex | Meaning |
|---|---|---|
| `status.success` | `#36C98F` | Confirmed success / reconciled |
| `status.warning` | `#F2B95F` | Attention / pending review |
| `status.error` | `#F07178` | Failed / rejected / critical |
| `status.info` | `#69BDF2` | Informational / in progress |
| `status.neutral` | `#A7B4C5` | Unknown / not configured / unavailable |

Do not render unknown, unavailable or unconfigured financial values as zero. Use a neutral state and an explicit explanation.

### 7.4 Light appearance

| Token | Hex | Purpose |
|---|---|---|
| `light.canvas` | `#F3F6FA` | App background |
| `light.surface` | `#FFFFFF` | Cards and panels |
| `light.raised` | `#FFFFFF` | Menus and dialogs with elevation |
| `light.textPrimary` | `#142033` | Main text |
| `light.textSecondary` | `#526276` | Supporting text |
| `light.border` | `#D7E0EA` | Borders and dividers |
| `light.brandGold` | `#8A5A08` | Gold text/icon accent with readable contrast |
| `light.own` | `#087F73` | Own accent |
| `light.supplier` | `#245FC2` | Supplier accent |
| `light.reseller` | `#7045B8` | Reseller accent |

Light and dark themes must use semantic token mappings. Do not reuse a dark-theme text color blindly on a light surface.

### 7.5 Charts and data visualization

Use a stable chart palette: Own teal `#39C6B0`, Supplier blue `#6AA8FF`, Reseller violet `#B49AFF`, supporting gold `#E7B95C`, and neutral slate `#8797AA`. Semantic positive/negative values use the semantic status tokens. Every chart must expose its unit, period, source, legend where needed, empty/error state and accessible summary. Avoid decorative chart motifs that could be mistaken for measured business values.

## 8. Typography, spacing, shape and motion tokens

- Bengali must render cleanly using the Android system Noto Sans Bengali fallback; English and numerals use a consistent modern sans-serif. Prefer existing platform fonts and avoid adding a font dependency without a measured benefit.
- Use a restrained type scale: 12sp metadata, 14sp supporting/body compact, 16sp standard body, 20sp section heading, 24sp page heading, 28–32sp hero/KPI emphasis. Values must scale and wrap safely.
- Use a 4dp base spacing grid. Standard spacing steps: 4, 8, 12, 16, 20, 24, 32 and 40dp. Do not create arbitrary per-screen spacing values without reason.
- Radius tokens: 8dp compact controls, 12dp fields, 16dp cards, 20dp hero/large panels, fully rounded only for chips and icon controls.
- Elevation: 0dp flat, 2dp subtle, 4dp card, 8dp menu, 12dp modal. Prefer tonal surface layering over heavy shadows.
- Borders: 1dp default; 1.5–2dp only for focus, selected or key brand frames. Avoid thick borders around every component.
- Motion: 120–180ms for small feedback, 180–260ms for transitions, 280–360ms for deliberate reveals. Respect system reduced-motion preferences. Never animate continuously without an operational purpose.
- Touch targets must be at least 48dp. Focus, pressed, disabled, selected, loading and error states must be visibly distinct.

## 9. Component and screen composition rules

- Each screen has one clear page title, contextual subtitle only when useful, one primary action and a predictable secondary-action location.
- Dashboard headers stay compact; information density should come from well-grouped content, not oversized cards or empty padding.
- KPI cards show a concise label, value, unit, time/source context where relevant and a drill-through destination. A chart decoration must never imply an actual trend.
- Forms use explicit labels, appropriate keyboard/input types, inline validation, dirty-state protection and a clear save/cancel outcome.
- Lists and tables provide meaningful search, filters, sort, bounded paging, stable empty states and safe row actions. Bulk actions require selection count and confirmation.
- Dialogs explain consequences for destructive/financial actions and show the exact target/amount before confirmation.
- Navigation must preserve workspace context and prevent unauthorized routes from appearing actionable.
- Errors must identify the failed operation, offer a safe retry when possible and never leak secrets or raw backend diagnostics.

## 10. Design implementation and acceptance gate

1. Implement tokens in the existing app theme/design foundation before restyling individual screens.
2. Migrate existing screens in coherent batches, preserving behavior and permissions.
3. Use the same neutral component primitives but separate workspace accent mappings and sector-specific business screens.
4. Validate contrast for actual text/background pairs (WCAG 2.2 AA target: 4.5:1 normal text, 3:1 large text and meaningful UI graphics); do not assume a palette passes from hex values alone.
5. Verify compact phone, large phone and tablet layouts, Bengali long labels, large numbers, empty/error/loading/permission states and reduced motion.
6. Do not mark the design system complete until tokens are implemented, screens consume them, accessibility checks are evidenced and no high-priority overflow/contrast defects remain.

