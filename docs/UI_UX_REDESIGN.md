# Sromik Sathi — Premium Finance UI/UX Redesign

## Approved direction
- Style: Premium Blue Finance (Style A)
- Navigation: Material 3 bottom navigation plus modal side drawer
- Theme: Light, Dark, and System
- Primary language: Bengali-first, retaining the existing English localization

## Design tokens
- Brand blue: #2563EB
- Executive navy: #111C2E
- Supporting sky: #0EA5E9
- Light background/surface: #F8FAFC / #FFFFFF
- Dark background/surface: #0B1120 / #111C2E
- Income: #10B981
- Expense: #F97316
- Due/error: #DC2626
- Shape scale: 8, 12, 16, 20, and 28 dp
- Existing font assets and typography family are retained.

## Navigation
- Bottom destinations: Home, Calendar, Hisab, Reports, Profile.
- Side drawer provides direct access to all existing destinations, including Overtime, Salary Calculator, Income/Expense, Shop Credit, Lent, Borrowed, Reports, and Profile.
- Existing route identifiers and navigation state behavior must remain stable.
- Detail routes continue to use their existing screen-level back behavior.

## Preservation constraints
This work is a presentation-layer redesign only. Do not modify:
- Firestore schema, collections, documents, or Security Rules
- Firebase initialization, Auth flows, anonymous guest session, or UID mapping
- Repository/ViewModel data contracts and financial calculation formulas
- Backup/restore JSON format
- Existing route names, test tags, or business logic
- Android signing configuration or release build settings

## Implementation phases
1. Audit current screens, routes, tests, theme and persistence.
2. Establish shared color, typography, shape, spacing and component tokens.
3. Implement drawer + bottom navigation without changing routes.
4. Redesign dashboard using existing summary and transaction data.
5. Redesign Hisab Hub, income/expense, overtime, salary, shop credit and loans.
6. Redesign reports, calendar, profile, settings and authentication surfaces.
7. Run unit, UI and Firebase regression checks; verify release build and device layouts.

## Current branch status
Branch: `feature/finance-pro-ui`

Completed in the current implementation pass:
- Premium blue finance light/dark palette
- Refined Material 3 shape scale
- Modal side drawer integrated alongside existing bottom navigation
- Dashboard hierarchy refined with a greeting/name header, increased content rhythm, and premium hero/transaction card treatment
- Existing dashboard data sources, callbacks, calculation values, and test tags retained
- Hisab Hub, Income/Expense, Loans, Overtime, Salary Calculator, Shop Credit, Reports, Calendar, Profile, and Authentication screens received consistent spacing, card shape/elevation, and component-surface refinements
- Existing screen parameters, actions, data models, route identifiers, and financial calculation code were not intentionally changed

Remaining:
- Refine remaining screen-specific hierarchy and component layouts after device preview
- Add/adjust UI regression coverage while preserving existing test tags
- Complete Android build and automated tests, then review PR before merge
