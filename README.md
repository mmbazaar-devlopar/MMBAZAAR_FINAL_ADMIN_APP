# MM BAZAAR Admin App

MM BAZAAR Admin App হলো Kotlin Native Android ও Supabase-ভিত্তিক business operating platform। Parent Admin App-এর মধ্যে তিনটি সম্পূর্ণ স্বতন্ত্র Business Application পরিচালিত হবে:

1. **MM BAZAAR Own Business**
2. **MM BAZAAR Supplier**
3. **MM BAZAAR Reseller**

প্রতিটি business-এর নিজস্ব dashboard, navigation, products, orders, customers, pricing, finance, permissions, workflows ও data ownership থাকবে। Cross-app integration explicit contract-এর মাধ্যমে হবে; operational ledger একীভূত হবে না।

## Agent ও project documentation

| File | দায়িত্ব |
|---|---|
| [PROJECT_GUIDE.md](PROJECT_GUIDE.md) | সব AI coding agent-এর execution, security, autonomy, Git ও reporting rules |
| [Master Blueprint](docs/MM_BAZAAR_MASTER_BLUEPRINT_BN.md) | একমাত্র product, business, architecture, feature ও UI/UX specification |
| [Agent Progress & Handoff](docs/AGENT_PROGRESS_AND_HANDOFF_BN.md) | সর্বশেষ implementation progress ও পরবর্তী agent-এর resume point |

## Agent workflow

1. PROJECT_GUIDE.md পড়ুন।
2. Master Blueprint থেকে relevant feature/business rules পড়ুন।
3. Progress & Handoff থেকে latest task নিন।
4. সর্বশেষ main branch-এ implementation চালিয়ে যান।
5. Project guide-এর CODE ONLY restriction মেনে চলুন।

## Current execution constraints

- Branch: main only.
- Current mode: CODE ONLY.
- Build, test, lint, audit, verification বা runtime checks চালানো নিষিদ্ধ।
- Unknown business/financial policies অনুমান করা যাবে না।
- তিনটি business application-এর operational data ও financial ledgers আলাদা রাখতে হবে।

বিস্তারিত নিয়মের জন্য [PROJECT_GUIDE.md](PROJECT_GUIDE.md) দেখুন।
