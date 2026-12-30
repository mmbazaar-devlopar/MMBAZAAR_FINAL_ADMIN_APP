# MM BAZAAR — Cross-Platform & Responsive Experience Specification

**Version:** 1.0 | **Target:** Android Admin App + future Web/Desktop Admin experience

## 1. গুরুত্বপূর্ণ platform reality

বর্তমান repository-র root/app Gradle structure এবং Kotlin Android module থেকে বোঝা যায় এটি Android application project। Native Android APK নিজে থেকে iPhone, Windows, macOS বা browser-এ চলবে না। তাই “একই অ্যাপ সব ডিভাইসে ১০০% চলবে” বলে ভুল architecture তৈরি করা যাবে না।

সঠিক লক্ষ্য হবে:
- Android phone/tablet-এর জন্য native Android client।
- Desktop/laptop এবং browser-capable tablet-এর জন্য responsive Web Admin client (একই backend/domain contracts ব্যবহার করে)।
- প্রয়োজন হলে PWA installability, offline draft এবং desktop shortcut।
- iOS support ভবিষ্যতে দরকার হলে আলাদা iOS client বা cross-platform strategy-এর সিদ্ধান্ত।
- Android, Web, future clients একই business rules/API/security boundary ব্যবহার করবে; প্রতিটি client নিজস্ব UI ও platform integration রাখবে।

কোনো client সরাসরি অন্য client-এর private local database-কে source of truth হিসেবে ব্যবহার করবে না।

## 2. Supported device matrix (target, guarantee নয়)

| Device class | Primary experience | Critical validation |
|---|---|---|
| Android phone 4.7–6.9 inch | Native Android, one-hand workflow | Low-end RAM, slow network, portrait/landscape |
| Android tablet 7–14 inch | Adaptive native layout, split pane | Touch, keyboard, multi-window |
| iPhone/iPad (future) | Dedicated iOS client or approved shared UI strategy | Safari, safe areas, touch, accessibility |
| Windows laptop/desktop | Responsive Web Admin | Chrome/Edge/Firefox, keyboard, zoom |
| macOS laptop/desktop | Responsive Web Admin | Safari/Chrome, trackpad, keyboard |
| Linux desktop | Responsive Web Admin | Supported browser matrix |
| Chromebook | Web/PWA | Touch + keyboard, offline states |
| Large/ultrawide monitor | Web multi-column workspace | Max content width, density and readability |
| POS/kiosk/touch display | Dedicated restricted mode if justified | Large controls, session timeout, restricted permissions |
| Barcode scanner/printer/scale | Device adapter/integration | Hardware model certification and fallback |

“১০০% compatibility” কোনো বাস্তবসম্মত universal promise নয়। Versioned browser/device support matrix, automated tests এবং representative real-device tests দিয়ে measurable compatibility নিশ্চিত করতে হবে।

## 3. Layout behaviour
- Mobile-first but not mobile-only.
- Breakpoints content pressure অনুযায়ী নির্ধারণ; কোনো single device model hard-code নয়।
- Use fluid width, max-width containers, CSS grid/flex and responsive typography on web.
- Android-এ window size class/adaptive navigation ব্যবহার; orientation বদলালে layout ভেঙে যাবে না।
- Mobile primary nav: bottom navigation only for a few top-level destinations; otherwise navigation drawer/rail.
- Tablet: navigation rail + list/detail split pane.
- Desktop: collapsible sidebar, top command bar, dense table and multi-panel workspace.
- Very wide screen: max readable content width; excessive stretched form/table নয়.
- Respect system font scaling, display scaling, safe areas, status/navigation bars and keyboard insets.

## 4. Data table and form adaptation
- Desktop: sortable/filterable tables, configurable columns, sticky header, bulk selection.
- Tablet: compact table or master-detail view.
- Phone: structured cards or focused list; critical columns surfaced first; horizontal scroll only where justified.
- Never hide essential status, price, amount, customer identity or action behind hover-only UI.
- Forms: one-column on phone, two-column only when readable on larger screens.
- Field validation next to input; preserve entered data on recoverable error.
- Use numeric keypad, date picker, phone/email autocomplete and scanner input where appropriate.
- Large forms use sections, progress and save draft.
- Destructive action requires clear consequence and confirmation; money/stock actions may require reason and approval.

## 5. Interaction and accessibility
- Touch controls sized for comfortable use; no tiny icon-only critical action.
- Keyboard navigation, visible focus, shortcuts documented and configurable.
- Screen-reader semantics, labels, error announcement and logical focus order.
- Contrast and text scaling; target WCAG 2.2 AA for Web and equivalent platform accessibility practices on Android.
- Reduced motion preference and no colour-only status encoding.
- Support Bangla and English; prevent text clipping and broken line wrapping.
- Date/time, number, currency and timezone formatting must be locale-aware.
- Confirm destructive actions with accessible dialogs.
- Respect OS back navigation and browser history.

## 6. Responsive workflows by role
- Owner/Management: dashboard, approvals, financial overview, risk alerts; sensitive data protected.
- Order operator: fast queue, phone search, confirmation, assignment, packing/dispatch.
- Warehouse: scan-first receive/pick/pack/count workflows with large touch targets.
- Finance: reconciliation tables, evidence, approval, export and period close.
- Supplier manager: supplier profile, quote/PO/GRN and discrepancy.
- Reseller manager: onboarding, price/margin, attributed orders, commission and settlement.
- Support: ticket inbox, customer/order context, response templates and SLA.
Each role should see only its permitted navigation and data.

## 7. Network and offline behaviour
- Show connection state and last successful sync time.
- Retry transient failures with bounded backoff; never create duplicate order/payment due to retry.
- Offline: read-only cached data only where privacy policy permits; allow unsent notes/drafts only if clearly marked.
- Never silently confirm order, reserve stock, record payment, issue refund or approve payout offline.
- Conflict resolution must be explicit; stale data warnings before critical action.
- Background sync must be idempotent and observable.
- Preserve draft content when app is interrupted or process is killed.

## 8. Performance and reliability budgets (initial targets to validate)
- First meaningful screen should be prioritized; skeleton/loading states rather than blank screen.
- Paginate large lists; never download entire transaction history to render a page.
- Search should use server-side indexes and debounce.
- Images responsive/compressed/lazy loaded.
- Keep critical interaction responsive on low/mid-range Android hardware.
- Track p50/p95 API latency, crash-free sessions, ANR, Web Core Web Vitals, sync failure and queue lag.
- Targets must be baselined from real devices/network and revised from measured data, not marketing claims.

## 9. Testing matrix
- Android: minimum supported OS, current OS, low/mid/high memory devices, small/large screens, portrait/landscape, font scaling, keyboard, multi-window.
- Web: supported stable Chrome, Edge, Firefox and Safari versions; Windows/macOS/Linux where relevant.
- Viewports: narrow phone, large phone, small tablet, large tablet, laptop, 1080p, 1440p and ultrawide.
- Network: fast, slow, intermittent, offline, reconnect and duplicate request.
- Accessibility: keyboard-only, screen reader, zoom/text scaling, contrast.
- Critical business journeys: login, sector switch, create/confirm order, stock reserve, payment verify, dispatch, return/refund, reseller settlement, report export.
- Test both success and failure/permission-denied states.
- Use real devices for hardware-dependent features; emulators alone are insufficient.

## 10. Design system
- Design tokens: colour, typography, spacing, radius, elevation, motion, density.
- Components: buttons, inputs, select, date range, status badge, data table, card, drawer, modal, toast, alert, tabs, pagination, upload, timeline, empty/error states.
- Status colours must be paired with text/icon.
- Density modes: comfortable and compact, role preference where useful.
- Shared interaction specification across Android and Web; implementation may use platform-native components.
- Component versioning and visual regression tests.
- Brand identity and final visual theme require approved design direction; do not invent company brand assets as fact.

## 11. Cross-platform architecture
- Shared backend, domain logic, API schemas, permission semantics and event contracts.
- Android and Web are separate presentation clients.
- Use typed API client and consistent error envelope.
- Client-side validation improves UX; server remains authoritative.
- Feature flags and API versioning for gradual client rollout.
- Authentication/session model must support secure token storage on Android and secure browser session handling on Web.
- No secrets embedded in app binaries or frontend bundles.
- Device-specific integrations isolated behind adapters.
- Avoid duplicate business rules across clients; server/domain layer owns critical calculations.

## 12. Release gates
A release is not accepted until:
1. All critical user journeys pass on representative phone, tablet and desktop browser.
2. Role/sector authorization passes server-side tests.
3. Money, inventory and order operations pass idempotency/reconciliation tests.
4. Accessibility and responsive smoke tests pass.
5. No critical/high security issue remains unresolved.
6. Monitoring, support instructions, rollback and release notes exist.
