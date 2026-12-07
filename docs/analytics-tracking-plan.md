# Phone Cleaner – Analytics tracking plan

GA4 property: `properties/558931520` (Firebase project `storage-saver-6e424`).
All events are sent through `analytics/AnalyticsHelper.kt`; names and parameter keys are
constants there (`AnalyticsHelper.Event`, `.Param`, `.UserProp`).

## Funnel

```
first_open (auto)
 └ splash_start → consent_result → splash_ad_result → splash_complete
    └ onboarding_step_view (step 1..5) ─┬─ onboarding_skip ─┐
                                        └──────────────────┴→ onboarding_complete
       └ paywall_view (source=onboarding) → paywall_cta_tap →
            subscription_purchase_success | subscription_purchase_cancel | subscription_purchase_fail
            (or paywall_close)
          └ screen_view: dashboard → cleaner / duplicates / compression / …
             └ permission_request → permission_granted
                └ duplicate_scan_complete
                   └ clean_action_completed   ← core "value delivered" moment
```

## Events

| Event | When | Parameters | Where |
|---|---|---|---|
| `screen_view` | Every screen. New names: `splash`, `onboarding`, `paywall` (plus existing `dashboard`, `cleaner`, …) | `screen_name` | `AnalyticsHelper`, `MainActivity` |
| `splash_start` | Splash created | – | `SplashActivity.onCreate` |
| `consent_result` | UMP consent resolved | `can_request_ads` (true/false), `timed_out` (true/false) | `SplashActivity.onConsentResolved` |
| `splash_ad_result` | Splash leaves | `ad_shown` (interstitial / app_open / none) | `SplashActivity.navigate` |
| `splash_complete` | Splash leaves | `duration_ms` | `SplashActivity.navigate` |
| `onboarding_step_view` | Each onboarding page shown | `step` (1-based), `total_steps` | `OnboardingScreen` |
| `onboarding_skip` | "Skip" tapped | `step` | `OnboardingScreen` |
| `onboarding_complete` | Onboarding finished | `skipped` (true/false) | `OnboardingScreen` |
| `paywall_view` | Paywall opened (non-premium) | `source` (onboarding / drawer / dashboard), `has_trial`, `price_loaded` | `InAppScreen` |
| `paywall_cta_tap` | Subscribe / Start trial tapped | `source`, `has_trial`, `plan_id` | `InAppScreen` |
| `paywall_restore_tap` | Restore tapped | `source` | `InAppScreen` |
| `paywall_close` | Paywall closed without buying | `source`, `seconds_on_screen` | `InAppScreen.dismissWithAd` |
| `subscription_purchase_success` | Play purchase completed (user-started flow only) | `source`, `plan_id`, `has_trial` | `FunsolBillingManager.onProductsPurchased` |
| `subscription_purchase_cancel` | User cancelled Play sheet | `source` | `FunsolBillingManager.onBillingError` |
| `subscription_purchase_fail` | Purchase error | `source`, `error` (e.g. OFFER_NOT_EXIST) | `FunsolBillingManager.onBillingError` |
| `permission_request` | User sent to Settings to grant | `permission` (all_files_access / usage_access), `source` (screen) | Duplicates, File manager, Apps, App usage screens |
| `permission_granted` | Permission newly granted (detected on return) | `permission` | `MainActivity.onResume` → `checkPermissionChanges` |
| `duplicate_scan_complete` | Duplicate scan finished | `category`, `groups_found`, `duration_ms` | `DuplicateViewModel.scanDuplicates` |
| `clean_action_completed` | Space actually freed | `action_type` (junk_clean / duplicate_delete / compress_picture / compress_video / compress_audio / compress_file), `size_freed_bytes`, `item_count` | `CleanerViewModel`, `DuplicateViewModel` |

User properties: `is_premium`, `storage_access`, `usage_access` (all "true"/"false").

## GA4 setup (one-time, in GA4 Admin – cannot be done from code)

### 1. Custom definitions (Admin → Data display → Custom definitions)
Parameters are collected without this, but cannot be used in reports until registered.
Registration is not retroactive, so do it before releasing this build.

**Event-scoped custom dimensions** (dimension name = parameter name):
`can_request_ads`, `timed_out`, `ad_shown`, `step`, `skipped`, `source`, `has_trial`,
`price_loaded`, `plan_id`, `error`, `permission`, `category`, `action_type`

**User-scoped custom dimensions:** `is_premium`, `storage_access`, `usage_access`

**Custom metrics (event scope):**
| Parameter | Unit |
|---|---|
| `duration_ms` | Milliseconds |
| `seconds_on_screen` | Seconds |
| `size_freed_bytes` | Standard |
| `item_count` | Standard |
| `groups_found` | Standard |
| `total_steps` | Standard |

### 2. Key events (Admin → Data display → Events → Key events)
- **Mark as key event:** `onboarding_complete`, `clean_action_completed`, `subscription_purchase_success`
- **Unmark / delete:** `ad_impression`, `session_start` (inflate conversions), and the unused
  e-commerce / lead events `add_to_cart`, `add_to_wishlist`, `begin_checkout`, `view_item`,
  `view_item_list`, `view_search_results`, `qualify_lead`, `close_convert_lead`.
- Then in each linked Google Ads account (7421622500, 8664934903) check which GA4 key events
  are imported as conversions and used for bidding.

### 3. Funnel exploration (Explore → Funnel exploration, open funnel)
1. `first_open`
2. `splash_complete`
3. `onboarding_complete`
4. `paywall_view`
5. `screen_view` where `screen_name` = `dashboard`
6. `clean_action_completed`

Breakdowns worth saving: `first_user_medium`, `app_version`, `country`, `ad_shown`.
Separate paywall funnel: `paywall_view` → `paywall_cta_tap` → `subscription_purchase_success`,
broken down by `source` and `has_trial`.

## Consent mode v2

How it works:
- **Outside the EU/EEA/UK:** the manifest defaults apply. `analytics_storage` and `ad_storage`
  are granted; `ad_user_data` and `ad_personalization` use `eu_consent_policy`, which only
  denies them for users the EU User Consent Policy covers.
- **EU/EEA/UK users:** the UMP SDK (4.0.0, Google requires 3.2.0+) writes the user's choices from
  the consent form into Firebase consent mode itself: ad storage, ad personalization,
  ad user data and analytics storage. Advanced consent mode: when consent is denied, Firebase
  still sends cookieless pings and GA4 models the missing data.
- Order matters: Firebase starts at process launch (before `SplashActivity` runs UMP), as Google requires.
- **Known gap (open decision):** `eu_consent_policy` is only supported for `ad_user_data` and
  `ad_personalization`. `analytics_storage` and `ad_storage` default to granted for everyone, so
  for EEA/UK users the first events (`first_open`, `splash_start`, …) are sent with storage granted
  before the consent form. Defaulting them to `false` would deny them for every user worldwide
  until something grants them, which affects all GA4 data; decide this with whoever owns privacy
  compliance before changing it.

**Required one-time step (AdMob UI, cannot be done from code):** AdMob → Privacy & messaging →
GDPR / European regulations settings → turn **consent mode** on. Without it, UMP does not pass
choices to Firebase and EU users stay on the manifest defaults.

Don't call `FirebaseAnalytics.setConsent()` manually alongside UMP, and don't set
`google_analytics_tcf_data_enabled` to false; both would override what UMP writes.

Check it on a device: in Logcat, filter for `FA` and look for the consent values after the
consent form closes. A debug build always shows the form (EEA debug geography).

## Verifying on a device (DebugView)

```powershell
adb shell setprop debug.firebase.analytics.app com.arfa_zuha.phonecleaner.ms321
```
Run the debug build, then watch GA4 → Admin → DebugView. Turn it off with:
```powershell
adb shell setprop debug.firebase.analytics.app .none.
```
Logcat also shows every event: filter by tag `AnalyticsHelper`.
