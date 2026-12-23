# ZapFood Android App: Beginner's Foundation Guide

This guide starts at the beginning: what the Android app is built with, how it starts, where its code lives, and how one piece of data travels from Firestore to the screen. It uses the meal list on the Home screen as a real example.

It is intentionally a learning path, not a description of every feature in one sitting. Follow the chapters in order, then use the file map at the end to continue into sign-in, cart, checkout, orders, and vendor tools.

## 1. What is this project?

ZapFood is a food discovery and ordering product with more than one interface:

- The Android app is written in **Kotlin** and displays its interface with **Jetpack Compose**.
- The Android app uses **Firebase Authentication** for accounts and **Cloud Firestore** for shared app data such as meals and orders.
- `admin-web/` is a separate Next.js/TypeScript admin website. It is not part of the Android screen tree.

This guide is about the Android app under `app/`. The Android app's application ID is `com.example.food`; its Kotlin source files are under `app/src/main/java/com/example/food/`.

At a high level, the app has three responsibilities:

1. **Show a screen** and respond when the user taps or types.
2. **Apply app rules** such as which meals to show or whether a vendor may create a meal.
3. **Read and write data** through Firebase.

The code separates these responsibilities into UI, domain, and data areas. These are organizational boundaries inside one Android app, not separate programs or servers.

## 2. The technologies, in plain language

| Technology | What it means here |
| --- | --- |
| **Android** | The operating system and application platform the mobile app runs on. |
| **Kotlin** | The programming language used for the Android app. |
| **Jetpack Compose** | Android's UI toolkit. Screens are Kotlin functions that describe what should be drawn for the current state. |
| **Material 3** | Ready-made UI building blocks and visual styling, used through Compose. |
| **Navigation Compose** | Moves between screens using named routes. |
| **ViewModel** | Holds screen-related state and work across UI redraws, and is scoped to an Android lifecycle. |
| **Coroutines** | Run work that may wait, such as a network request, without freezing the screen. |
| **Flow / StateFlow** | Streams of values. They let the app publish data or screen state whenever it changes. |
| **Firebase Authentication** | Signs users in and identifies the current account. |
| **Cloud Firestore** | A cloud document database. The app reads and writes collections and documents through Firebase's Android SDK. |
| **DataStore** | Stores small preferences on the device, such as the selected theme. It is not the shared meals database. |
| **Coil** | Loads images for Compose. ZapFood also has its own `MealImage` component for meal image data and fallbacks. |

The Android dependency list is in [`app/build.gradle.kts`](../app/build.gradle.kts); many AndroidX versions are named in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml). For example, `compose = true` enables Compose, while the Firebase dependencies let app code use Auth, Firestore, and Messaging.

## 3. Start at the Android entry point

When Android launches ZapFood, it opens `MainActivity`, declared in [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml). The manifest is Android's app configuration: it declares the launch activity, permissions, and the Firebase messaging service.

The startup path is:

1. Android creates `MainActivity`.
2. `MainActivity.onCreate()` creates notification channels and asks `FCMTokenManager` to sync the device's push token.
3. It checks whether the app was opened from a notification or payment deep link.
4. `setContent { ... }` starts the Compose UI.
5. The activity reads the user's theme preference from `SettingsRepository`, wraps the app in `FoodTheme`, and creates a navigation controller.
6. `AppNavigation` builds the navigation graph. Its start route is the splash screen.
7. The splash screen chooses where to go next based on its startup checks. Other navigation code can later route a signed-in user based on their role.

The first files to read are [`MainActivity.kt`](../app/src/main/java/com/example/food/MainActivity.kt), [`AppNavigation.kt`](../app/src/main/java/com/example/food/ui/navigation/AppNavigation.kt), and [`Screen.kt`](../app/src/main/java/com/example/food/ui/navigation/Screen.kt).

### A few startup terms

- **Activity**: an Android entry point that hosts the app's UI. This app uses `MainActivity`.
- **Manifest**: an XML declaration of Android components, permissions, and app metadata.
- **Composable**: a Kotlin function marked `@Composable` that contributes UI.
- **Route**: a string name for a destination, such as `home_screen`.
- **Navigation controller**: keeps track of the current destination and moves between routes.

## 4. How the source folders fit together

The package root is `app/src/main/java/com/example/food/`.

| Folder | Responsibility | Example |
| --- | --- | --- |
| `ui/screens/` | Full screens and their Compose UI | `screens/home/HomeScreen.kt` |
| `ui/components/` | Smaller UI pieces shared by screens | `components/MealImage.kt` |
| `ui/navigation/` | Route names and screen connections | `navigation/AppNavigation.kt` |
| `ui/viewmodel/` | UI state and screen actions | `viewmodel/MealViewModel.kt` |
| `data/model/` | Kotlin data shapes representing app concepts | `data/model/Meal.kt` |
| `domain/usecase/` | App actions and business rules | `domain/usecase/MealUseCase.kt` |
| `data/repository/` | Reads/writes data and translates Firebase results | `data/repository/MealRepository.kt` |
| `data/remote/` | Firebase messaging and other remote integrations | `data/remote/AppFirebaseMessagingService.kt` |
| `data/datastore/` | Local device preferences | `data/datastore/SettingsRepository.kt` |
| `core/` | Reusable utilities and app-wide helpers | `core/util/CoreUtils.kt` |

The usual direction for a screen's data is:

```text
Compose screen -> ViewModel -> Use case -> Repository -> Firebase
       UI        presentation    app rules     data access   cloud
```

Data comes back in the other direction:

```text
Firebase -> Repository -> Use case -> ViewModel state -> Compose screen
```

Not every feature has every layer, and some classes construct their dependencies with defaults. This is a practical separation of responsibilities, not a rule that every feature must have exactly five classes.

## 5. First important idea: the screen displays state

In Compose, the screen is drawn from values. If a value changes, Compose redraws the parts of the UI that read it. This is called **recomposition**; it is normal and does not mean the whole app restarts.

In [`MealViewModel.kt`](../app/src/main/java/com/example/food/ui/viewmodel/MealViewModel.kt), the meals screen state is:

```kotlin
private val _mealsState =
    MutableStateFlow<Resource<List<Meal>>>(Resource.Loading())
val mealsState: StateFlow<Resource<List<Meal>>> = _mealsState.asStateFlow()
```

Read this in pieces:

- `List<Meal>` means a list of meal objects.
- `Resource` wraps the result in one of three states: `Loading`, `Success`, or `Error`. Its definition is in [`CoreUtils.kt`](../app/src/main/java/com/example/food/core/util/CoreUtils.kt).
- `MutableStateFlow` is the ViewModel's writable state.
- The private `_mealsState` is changed by the ViewModel.
- The public `mealsState` is read-only to the screen. This prevents the screen from changing the ViewModel's state directly.

The screen subscribes to it using `collectAsState()`. When a new value arrives, the screen recomposes and displays the appropriate content.

## 6. Follow one real example: showing meals on Home

Use these files together:

- UI: [`HomeScreen.kt`](../app/src/main/java/com/example/food/ui/screens/home/HomeScreen.kt)
- State holder: [`MealViewModel.kt`](../app/src/main/java/com/example/food/ui/viewmodel/MealViewModel.kt)
- App action: [`MealUseCase.kt`](../app/src/main/java/com/example/food/domain/usecase/MealUseCase.kt)
- Firebase access: [`MealRepository.kt`](../app/src/main/java/com/example/food/data/repository/MealRepository.kt)
- Data shape and filters: [`Meal.kt`](../app/src/main/java/com/example/food/data/model/Meal.kt)

### Step 1: Navigation opens the Home screen

`AppNavigation` maps the `home_screen` route to `HomeScreen`. It passes the shared `MealViewModel` into that screen. Navigation tells the app which screen is visible; it does not fetch meals itself.

### Step 2: The screen observes state

`HomeScreen` calls:

```kotlin
val mealsState by mealViewModel.mealsState.collectAsState()
```

This means: “Keep the screen's `mealsState` value synchronized with the ViewModel's `StateFlow`.” Initially the value is `Loading`, so there are no successful meal rows to display yet.

### Step 3: The screen requests data

The Home screen runs `mealViewModel.fetchMeals()` inside `LaunchedEffect`. `LaunchedEffect` starts coroutine work associated with the screen's Compose lifecycle; it lets the UI call suspend/streaming work without blocking drawing.

`MealViewModel.fetchMeals()` launches a coroutine in `viewModelScope` and collects the `Flow` returned by `MealUseCase`. Each emitted result replaces `_mealsState`.

### Step 4: The use case passes on the request

`MealUseCase.getFilteredMeals(filters)` currently delegates to `MealRepository.getFilteredMeals(filters)`. This method is also the place for app rules when an action needs checks, such as `createMeal()` verifying vendor role, approval, and input before saving.

### Step 5: The repository talks to Firestore

`MealRepository` selects the Firestore `meals` collection. It creates a `callbackFlow` and registers a Firestore snapshot listener. The listener first emits `Loading`, then emits `Success` when Firestore returns data, or `Error` if the listener reports a query failure.

A **snapshot listener** is a live subscription: Firestore can send another snapshot when matching data changes. `callbackFlow` adapts Firebase's callback-based listener into Kotlin's `Flow` interface. When collection is cancelled, `awaitClose` removes the listener so it does not keep running unnecessarily.

The initial Firestore query uses `available == true` for the general meal list. The repository then converts each Firestore document into a `Meal` and applies the remaining `MealFilters` locally with `Meal.matches()`. In the vendor-owned menu case, it first checks whether the requested vendor is the signed-in, approved owner, then queries that vendor's meals.

### Step 6: Results travel back to the screen

Each repository emission travels back through the use case and into the ViewModel's `collect` block:

```text
Firestore snapshot
  -> callbackFlow emits Resource<List<Meal>>
  -> MealUseCase returns the Flow
  -> MealViewModel stores the latest Resource
  -> HomeScreen observes StateFlow
  -> Compose redraws the meal section
```

The Home screen takes the list from `Resource.Success`, filters to available meals for display, and passes each meal to a meal card. A tap on a meal calls the navigation callback with its ID. Navigation then opens the details route containing that ID.

### Step 7: A filter is a new request

When a user taps a filter chip, Home calls `updateFilters(...)`. The ViewModel stores a new `MealFilters` value and calls `fetchMeals()` again. It cancels the previous collection job before starting the new one, so the screen follows the currently selected filters rather than keeping multiple active meal queries.

The `Meal` class is the data model; `MealFilters` is a separate description of what the user wants to see. Neither class draws UI nor queries Firestore.

## 7. What happens when data is written?

Reads and writes use the same basic direction: UI event -> ViewModel action -> use case -> repository -> Firebase.

For example, creating a meal goes through `MealViewModel.createMeal()` to `MealUseCase.createMeal()`. The use case resolves vendor details, checks the role and approval state, validates name and price, and sets vendor identity. Then `MealRepository.saveMeal()` checks that the meal is valid and writes it to the Firestore document whose ID is `meal.id`.

This separation matters:

- The **screen** collects input and starts the action.
- The **ViewModel** runs it without blocking the UI and forwards its result.
- The **use case** applies the business rules.
- The **repository** performs the Firestore write.
- The UI can show success or an error based on the returned `Resource`.

## 8. Important beginner concepts to remember

### Data model is not the database itself

`Meal` is a Kotlin class that describes the fields the app expects. Firestore stores documents in a cloud collection. The repository maps between Firestore documents and Kotlin objects.

### A `Flow` is a stream; a suspend function usually returns one result

`getFilteredMeals()` returns a `Flow` because snapshots can arrive more than once. `saveMeal()` is `suspend` and returns a single `Resource<Unit>` result. `Unit` means “there is no useful data payload,” just success or failure.

### The ViewModel is not the screen

The screen draws and forwards user actions. The ViewModel holds screen state and coordinates work. Keeping network calls out of composable UI functions makes the screen easier to redraw and test.

### Firebase SDK calls are network/data operations

Firestore is not a Kotlin object that only exists inside the app. Requests can take time or fail because of connectivity, permissions, or data. That is why the app uses coroutines/Flows and represents loading and error states.

### Authentication and authorization are different

Authentication answers “which account is signed in?” Firebase Auth provides the account identity. Authorization answers “is this account allowed to do this?” App logic and Firestore security rules must protect restricted operations. A check in a screen or use case alone should not be treated as a replacement for database security rules.

## 9. Where to continue learning

Read these in sequence. Trace a single feature all the way from its screen to its repository before jumping between unrelated files.

1. **Kotlin and UI basics**: `MainActivity.kt`, `HomeScreen.kt`, `Meal.kt`.
2. **Navigation**: `Screen.kt`, then the matching `composable` in `AppNavigation.kt`.
3. **State and async work**: `MealViewModel.kt`, `CoreUtils.kt`, then the meal repository's `Flow`.
4. **Business rules**: `MealUseCase.kt`, then its validators/mappers as needed.
5. **Sign-in and profiles**: `ui/screens/auth/`, `AuthRepository.kt`, `UserRepository.kt`, and `UserViewModel.kt`.
6. **Cart and placing an order**: `CartViewModel.kt`, `CartScreen.kt`, `CheckoutViewModel.kt`, `CheckoutScreen.kt`, `OrderViewModel.kt`, and `OrderRepository.kt`.
7. **Live order updates**: `OrderTrackingViewModel.kt`, `OrderTrackingScreen.kt`, and the relevant order repository methods.
8. **Vendor workflows**: `VendorMenuManagementScreen.kt`, `VendorRegistrationViewModel.kt`, and `VendorRepository.kt`.
9. **Permissions and notifications**: `AndroidManifest.xml`, `FCMTokenManager.kt`, `AppFirebaseMessagingService.kt`, and `LocalNotificationHelper.kt`.

## 10. A simple way to trace code yourself

When you want to understand a feature, ask these questions in order:

1. Which route opens this screen?
2. Which composable draws it?
3. Which values does the screen observe?
4. Which user action calls a ViewModel function?
5. Does that ViewModel call a use case, a repository, or both?
6. Which repository method reads/writes Firebase or local storage?
7. What type comes back: a one-time result, `Flow`, or `StateFlow`?
8. Where is loading/success/error turned into visible UI?

For the meal list, the answers are `AppNavigation` -> `HomeScreen` -> `MealViewModel.mealsState` -> `fetchMeals`/`updateFilters` -> `MealUseCase` -> `MealRepository` -> Firestore snapshots -> `Resource<List<Meal>>` -> Compose recomposition.

That path is the foundation. Once it feels familiar, the other features use the same ideas with different data models and business rules.
