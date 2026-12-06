# ZapFood Localization Continuation Plan

## Session 1 Summary (Completed)

**Date:** Current session  
**Commit:** `0d7d1aa` - feat(localization): add 96 translation keys and localize admin dashboard  
**Branch:** `feature/multi-language-am`  
**Commits Ahead:** 5 commits (not pushed yet)

### What Was Accomplished

#### Translation Keys
- **Added:** 96 new keys (40 admin + 56 additional vendor)
- **Previous:** 490 keys per language
- **Current:** 586 keys per language
- **Parity:** 100% (English/Amharic match)

#### Screens Completed
1. ✅ **AdminDashboardScreen.kt** - Fully localized
   - System overview, status messages
   - Quick action chips
   - Vendor operations, order monitoring, revenue metrics
   - Broadcast dialog with error handling
   - Seed data action

2. 🟡 **AdminControlCenterScreen.kt** - Partially (title only)

#### Compilation Status
✅ BUILD SUCCESSFUL - No errors, only pre-existing warnings

---

## Remaining Work Breakdown

### Phase 4F.A - Admin Screens (6.5 remaining)

#### 1. AdminControlCenterScreen.kt (Remaining work)
**Location:** `app/src/main/java/com/example/food/ui/screens/admin/AdminControlCenterScreen.kt`

**Hardcoded strings to localize:**
- Line ~87: "ROOT ACCESS" badge
- Line ~102: "Security & Operations" section title
- Line ~176: "Terminate Session"
- Line ~186: "Update Commission Rate" dialog title
- Line ~191: "Rate (%)" label
- Line ~219: "Save" button
- Line ~224: "Cancel" button
- Line ~234: "Admin Activity Logs" title
- Plus commission dialog, logs dialog, geofencing dialog, etc.

**Translation keys available:**
```
admin.control.root_access
admin.control.security
admin.control.terminate_session
admin.control.update_commission
admin.control.rate
admin.control.save
admin.control.cancel
admin.control.activity_logs
```

**Action needed:**
1. Add import: `import com.example.food.localization.t`
2. Replace hardcoded strings with `t("admin.control.*")`
3. Capture translations before lambda callbacks to avoid @Composable context errors
4. Test compilation

---

#### 2. AdminAnalyticsScreen.kt
**Location:** `app/src/main/java/com/example/food/ui/screens/admin/AdminAnalyticsScreen.kt`

**Hardcoded strings found:**
- "Revenue Trajectory (Last 7 Days)"
- "Peak Ordering Times"
- "Top Performing Categories"
- "No category data available yet"

**Translation keys available:**
```
admin.analytics.title
admin.analytics.revenue_trajectory
admin.analytics.peak_times
admin.analytics.top_categories
admin.analytics.no_data
```

---

#### 3. AdminSupportDashboardScreen.kt
**Location:** `app/src/main/java/com/example/food/ui/screens/admin/AdminSupportDashboardScreen.kt`

**Hardcoded strings found:**
- "Support Dashboard" (title)
- "Error: {message}"
- "No tickets found."
- "Status:"
- "No responses yet."
- "Type an answer..."
- "Send"
- "Close"
- "No platform feedback yet."
- "Failed to load responses: {message}"

**Translation keys available:**
```
admin.support.title
admin.support.error
admin.support.no_tickets
admin.support.status
admin.support.no_responses
admin.support.type_answer
admin.support.send
admin.support.close
admin.support.no_feedback
admin.support.failed_responses
```

---

#### 4. UserManagementScreen.kt
**Location:** `app/src/main/java/com/example/food/ui/screens/admin/UserManagementScreen.kt`

**Hardcoded strings found:**
- "Customers" (filter chip label)
- "Vendors" (filter chip label)

**Translation keys available:**
```
admin.users.customers
admin.users.vendors
```

---

#### 5. VendorManagementScreen.kt
**Location:** `app/src/main/java/com/example/food/ui/screens/admin/VendorManagementScreen.kt`

**Hardcoded strings found:**
- "Business Phone"
- "Tax ID"
- "Approve"
- "Reject"
- "Suspend"

**Translation keys available:**
```
admin.vendor_mgmt.business_phone
admin.vendor_mgmt.tax_id
admin.vendor_mgmt.approve
admin.vendor_mgmt.reject
admin.vendor_mgmt.suspend
```

---

#### 6. AdminOrderMonitoringScreen.kt
**Location:** `app/src/main/java/com/example/food/ui/screens/admin/AdminOrderMonitoringScreen.kt`

**Translation keys available:**
```
admin.orders.title
```

**Note:** Inspect file to identify all hardcoded strings

---

#### 7. VendorVerificationDetailScreen.kt
**Location:** `app/src/main/java/com/example/food/ui/screens/admin/VendorVerificationDetailScreen.kt`

**Note:** Inspect file to identify hardcoded strings. May reuse vendor_mgmt keys.

---

### Phase 4F.B - Shared Components

**Components to inspect:**
- `TopNavBar.kt` (if has hardcoded strings)
- `BottomNavBar.kt` variants
- Common dialog components
- Form components

**Strategy:**
1. Search for hardcoded strings in `ui/components/` directory
2. Add `common.*` keys if needed
3. Localize only components with static UI text

---

### Phase 4F.C - ViewModel Messages

**ViewModels to inspect:**
- AdminViewModel.kt
- OrderViewModel.kt
- MealViewModel.kt
- UserViewModel.kt
- VendorStateManager.kt

**What to localize:**
- User-visible validation messages
- Success messages (e.g., "Order updated successfully")
- Error messages shown in UI
- Status messages

**What NOT to localize:**
- Log messages
- Developer debug strings
- Backend error codes
- Technical exceptions

---

### Phase 4F.D - Notifications

**File:** Likely in `core/util/NotificationHelper.kt` or similar

**What to localize:**
- Notification titles
- Notification bodies
- Action button labels

**Strategy:**
1. Find notification creation code
2. Add `notification.*` keys
3. Use translations for user-visible text

---

### Phase 4F.E - Navigation

**File:** Likely in `ui/navigation/AppNavigation.kt`

**What to localize:**
- Route labels (if displayed)
- Navigation drawer labels
- Bottom navigation labels

**Note:** May already be localized. Verify during audit.

---

### Phase 4G - Remaining Vendor Screens (9 screens)

#### 1. VendorAnalyticsScreen.kt
**Keys available:**
```
vendor.analytics.dashboard_title
vendor.analytics.revenue
vendor.analytics.orders
vendor.analytics.avg_value
vendor.analytics.today
vendor.analytics.chart_title
vendor.analytics.no_data
```

#### 2. VendorFeedbackScreen.kt
**Keys available:**
```
vendor.feedback.title
vendor.feedback.rating
vendor.feedback.comment
vendor.feedback.average_rating
vendor.feedback.no_feedback
```

**Note:** Do NOT translate customer review text (dynamic content)

#### 3. VendorRegistrationScreen.kt
**Keys available:**
```
vendor.registration.title
vendor.registration.business_info
vendor.registration.business_name
vendor.registration.business_type
vendor.registration.phone
vendor.registration.address
vendor.registration.city
vendor.registration.license
vendor.registration.tax_id
vendor.registration.submit
vendor.registration.submitting
vendor.registration.success
vendor.registration.error
```

#### 4. VendorStoreScreen.kt
**Keys available:**
```
vendor.store.title
vendor.store.business_info
vendor.store.hours
vendor.store.delivery
vendor.store.payment
vendor.store.save
vendor.store.saved
vendor.store.error
```

#### 5. VendorPickupScannerScreen.kt
**Keys available:**
```
vendor.pickup.title
vendor.pickup.scan_instruction
vendor.pickup.manual_entry
vendor.pickup.code
vendor.pickup.verify
vendor.pickup.success
vendor.pickup.invalid
vendor.pickup.error
```

#### 6. VendorMenuQRScreen.kt
**Keys available:**
```
vendor.menu_qr.title
vendor.menu_qr.subtitle
vendor.menu_qr.download
vendor.menu_qr.share
vendor.menu_qr.generated
```

#### 7. VendorStorefrontScreen.kt
**Keys available:**
```
vendor.storefront.title
vendor.storefront.menu
vendor.storefront.about
vendor.storefront.hours
vendor.storefront.location
vendor.storefront.no_items
```

#### 8. VendorDiscoveryScreen.kt
**Keys available:**
```
vendor.discovery.title
vendor.discovery.search
vendor.discovery.filters
vendor.discovery.sort_by
vendor.discovery.distance
vendor.discovery.rating
vendor.discovery.popularity
vendor.discovery.no_results
```

#### 9. VendorVerificationStateScreen.kt
**Keys available:**
```
vendor.verification.title
vendor.verification.pending
vendor.verification.approved
vendor.verification.rejected
vendor.verification.under_review
vendor.verification.approved_msg
vendor.verification.rejected_msg
vendor.verification.resubmit
```

---

### Phase 5 - Final Audit

#### 5.A - Screen Coverage Audit
1. List all screens in app
2. Verify each uses localization for static UI text
3. Document any intentionally excluded screens

#### 5.B - Translation File Validation
```bash
# Check key counts
(Get-Content app/src/main/assets/i18n/en.json | Select-String '^\s*"[^"]+":').Count
(Get-Content app/src/main/assets/i18n/am.json | Select-String '^\s*"[^"]+":').Count

# Validate JSON syntax
Test-Json (Get-Content app/src/main/assets/i18n/en.json -Raw)
Test-Json (Get-Content app/src/main/assets/i18n/am.json -Raw)
```

#### 5.C - Hardcoded String Search
```bash
# Search for potential hardcoded strings in Kotlin files
# (Excluding t() calls, comments, and common patterns)
grep -r 'Text("' app/src/main/java/com/example/food/ui/ --include="*.kt"
```

#### 5.D - Language Switching Test
1. Run app
2. Switch language in settings
3. Verify immediate UI update
4. Check all screens update correctly

#### 5.E - Regression Testing
```bash
# Compile
.\gradlew.bat :app:compileDebugKotlin --no-daemon

# Run tests (if available)
.\gradlew.bat test --no-daemon
```

---

## Implementation Guidelines

### @Composable Context Pattern

**Problem:** Cannot call `t()` inside lambda callbacks

**Solution:** Capture translations before passing to callbacks

```kotlin
@Composable
fun MyScreen() {
    // ✅ CORRECT - Capture in Composable context
    val errorMessage = t("error.message")
    val successMessage = t("success.message")
    
    Button(onClick = {
        // ✅ Use captured value
        showSnackbar(errorMessage)
    }) {
        Text(t("button.label"))  // ✅ OK - in Composable
    }
}
```

### Dynamic String Placeholders

**English:** `"Your {dishName} is trending!"`  
**Amharic:** `"{dishName} እየተወደደ ነው!"`  
**Usage:** `t("key", "dishName" to actualDishName)`

### What NOT to Translate

- ❌ User-generated content (reviews, names, descriptions)
- ❌ Backend enum values (OrderStatus.PENDING)
- ❌ API response values
- ❌ Database IDs
- ❌ Log messages
- ❌ Developer comments
- ❌ URLs

---

## Compilation Commands

```powershell
# Clean build
.\gradlew.bat clean :app:compileDebugKotlin

# Regular compile
.\gradlew.bat :app:compileDebugKotlin

# Full build (if needed)
.\gradlew.bat assembleDebug
```

---

## Git Workflow

```bash
# Check status
git status

# Stage changes
git add <files>

# Commit with meaningful message
git commit -m "feat(admin): localize [screen name]"

# View commits
git log --oneline -5

# DO NOT PUSH until all phases complete and approved
```

---

## Estimated Timeline

| Phase | Screens/Tasks | Est. Time | Priority |
|-------|--------------|-----------|----------|
| 4F.A Complete | 6.5 admin screens | 2-3 hours | HIGH |
| 4F.B-E | Shared/ViewModels/Nav | 2-3 hours | MEDIUM |
| 4G | 9 vendor screens | 3-4 hours | HIGH |
| Phase 5 | Audit & testing | 2-3 hours | HIGH |
| **TOTAL** | - | **10-15 hours** | - |

---

## Success Criteria

- [ ] All admin screens localized (8/8)
- [ ] All vendor screens localized (12/12 including Phase 4E)
- [ ] Shared components localized
- [ ] ViewModel messages localized
- [ ] Notifications localized
- [ ] Navigation localized
- [ ] 100% English/Amharic parity maintained
- [ ] No hardcoded static UI strings remain
- [ ] Compilation successful
- [ ] Language switching works immediately
- [ ] All functionality preserved

---

## Contact Points

**Current State:**
- Branch: `feature/multi-language-am`
- Latest Commit: `0d7d1aa`
- Keys: 586 (English), 586 (Amharic)
- Screens Complete: 1.5/8 admin, 3/12 vendor

**Next Session Start:**
1. Verify git status
2. Compile to ensure clean state
3. Continue with AdminControlCenterScreen.kt (complete remaining strings)
4. Proceed systematically through remaining admin screens
5. Commit after each logical group (2-3 screens)

---

## Quick Reference

### Import Statement
```kotlin
import com.example.food.localization.t
```

### Usage Patterns
```kotlin
// Simple
Text(t("key"))

// With placeholder
Text(t("key", "placeholder" to value))

// In dialog
AlertDialog(
    title = { Text(t("dialog.title")) }
)

// Captured before lambda
val message = t("key")
Button(onClick = { showSnackbar(message) })
```

### Key Naming Convention
```
[scope].[screen/feature].[element]
Examples:
- admin.dashboard.title
- vendor.orders.tab_new
- common.save
```

---

**END OF CONTINUATION PLAN**
