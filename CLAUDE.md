# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Easy Kitchen — single-module (`:app`) Jetpack Compose recipe app (package `com.kvrae.easykitchen`). Kotlin, Ktor client, Room, Koin, Coil, DataStore, Credential Manager Google Sign-In. minSdk 26, compile/target SDK 36, JVM 21. Dependency versions live in `gradle/libs.versions.toml` (a few test deps are hardcoded in `app/build.gradle.kts`).

## Commands

```bash
./gradlew assembleDebug                      # build debug APK
./gradlew lint                               # lint (abortOnError = false; CI doesn't fail on lint)
./gradlew testDebugUnitTest                  # JVM unit tests (what CI runs, plus Release variant)
./gradlew testDebugUnitTest --tests "com.kvrae.easykitchen.data.repository.RegisterRepositoryTest"
./gradlew testDebugUnitTest --tests "*RegisterRepositoryTest.someTestName"
./gradlew connectedDebugAndroidTest          # instrumented tests (device/emulator required; disabled in CI)
```

## Required local configuration

`app/build.gradle.kts` reads `local.properties` and injects these as `BuildConfig` fields: `BASE_URL`, `BASE_URL_TEST`, `CHAT_BASE_URL`. Missing values become the string `"null"`, so the app compiles but networking breaks at runtime. They are re-exposed as constants in `utils/Uris.kt` (e.g. `MEALS_URL = "${BASE_URL}food"`) — add new endpoints there. The Google Sign-In OAuth client ID is in `app/src/main/res/values/strings.xml`.

## Architecture

Clean-architecture layering inside one module under `app/src/main/java/com/kvrae/easykitchen/`:

- `data/remote/datasource` — interface + `*Impl` per feature, each taking the shared Ktor `HttpClient`. Data sources throw exceptions; list endpoints parse defensively: non-2xx → error DTO message; else wrapper DTO (`{message, data, error}`) → bare array. `AiRemoteDataSource` calls the backend's `/api/ai` endpoints (chef and photo scans); the Gemini key, prompts and daily limits are on the backend. Its failures are `AiException`s, which `aiErrorText` turns into translated messages.
- `data/repository` — interface + `*Impl`, return Kotlin `Result<T>`. Meal/Ingredient/Category repos are **cache-then-network** (`CacheThenNetwork.kt`), because the backend sleeps when idle and takes about a minute to wake: `observeX()` emits the Room rows at once, then the server's (saved atomically via the DAO's `@Transaction replaceAll()`), and only emits a failure when nothing is cached; `getX()` returns the first of these. Recipes go further (`MealRepository`): the server is asked with the saved ETag (`CatalogueVersion`) and answers 304 when nothing changed, screens asking at the same time share one download, and a phone without recipes first shows a page of 40, which is never saved. HTTP timeouts and retries are in `data/remote/utils/HttpClientConfig.kt`. DTO ↔ entity conversion is in `data/mapper`. Note: some domain-facing interfaces (`MessageLimitRepository`, `UserPreferencesRepository`) live in `domain/repository`, while most repository interfaces are declared in the same file as their impl in `data/repository`.
- `data/local` — Room `EasyKitchenDb` (version 12, `exportSchema = false`, manual `MIGRATION_x_y` objects plus `fallbackToDestructiveMigration()`). Adding an entity/column requires bumping the version and adding a migration in that file.
- `domain/usecases` — thin use cases (mostly one repository call or pure filtering logic). `domain/exceptions` holds what the server refused (`AuthException`) or answered (`ServerException`).
- `presentation/<feature>` — Compose screens + ViewModels exposing `StateFlow`. Screens obtain ViewModels via Koin `koinViewModel()` and receive the `NavController` directly.
- `utils/` — cross-cutting app glue: navigation graph, URL constants, `UserPreferencesManager` (DataStore: login/session/onboarding flags), network connectivity observer, permissions/location helpers.

### Dependency injection

All wiring is manual in `di/modules.kt` (`networkModule`, `databaseModule`, `dataModule`, `domainModule`, `presentationModule`), started in `EasyKitchenApp`. Any new data source / repository / use case / ViewModel must be registered there or Koin fails at runtime. Use cases are `factory`, repos/data sources `single`. `IngredientViewModel` is intentionally a `single` (shared basket state across screens).

### Navigation

`utils/Navigation.kt` defines route constants, the `Screen` sealed class and the single `NavHost` (start: splash → onboarding/login → main). Arguments are passed as path segments (`details/{mealId}`, `filtered_meals/{ingredients}` as comma-joined names, `filtered_meals/category/{category}`). The meal details route looks the meal up from the shared `MealsViewModel` rather than fetching by ID.

`MainScreen` hosts the bottom-nav tabs (Home, Meals, Planner, Chief/chat) by switching on a selected route string — they are **not** separate NavHost destinations.

In a short window (phone in landscape) the tabs move to `SideNavRail` and bars and pictures shrink: use `isShortWindow()`, `tabsOnSide()` and `recipeColumns()` from `presentation/miscellaneous/kit/WindowSize.kt`. Side insets (camera cutout, button bar) are applied once in `MainActivity`.

### Icons

The app's own icons are `food_icon_*` vector drawables, shown with `FoodIcon`: line icons on a 24 grid with a 1.6 line, one colour given by the app and a 20% second tone. Keep them plain: no faces, emojis or several colours. `IconBadge` and `SectionHeader` take these. The bottom tabs are `tab_*_outline` / `tab_*_selected`. Use Material icons for tools: back, search, close, settings. Recipes and ingredients without a photo show `placeholder_*` line icons, tinted by `mealPlaceholder` and `ingredientPlaceholder`.

### Cards

Cards are `KitchenCard` (`presentation/miscellaneous/kit/KitchenCard.kt`): one plain surface with a thin line. Put related rows in the same card, split by `CardDivider`, instead of adding tinted boxes. `CardRow` opens a screen, `ActionTile` is an action. Recipes are `RecipeCard` in rows and `RecipeTile` in grids, with the name under the photo. Colour is for icons, progress, the next step and what can't wait. Lists that can get long use `Modifier.kitchenCardRow` on lazy items, which joins the rows into one card.

### Messages

Use `LocalAppSnackbar.current.show(...)` for messages, not `Toast` or `AlertDialog`: one snackbar above all screens, which stays while the screen changes. Do what can be undone at once and offer "Undo" (`undo...` functions in the ViewModels are `suspend`, so they work after the screen is gone); ask first only for what can't, such as logging out. Dialogs are for forms (`AddToPlanDialog`, `LogCookedDialog`).

### Error texts

Never show an exception's or the server's message: they are technical, in English and can be long. Pick a translated text by the kind of error, with `requestErrorText(error, fallback)`, `authErrorText`, `aiErrorText` or `accountErrorText`. `UiText` has no plain text kind for this reason. Throw `ServerException(status)` for error answers, and don't recognise errors by words in their message.

### Recipe texts in French and Arabic

Recipe data stays in English in the DTOs, Room, the planner and the pantry, because diet checks, pantry matching, timers and pictures read the English text. `RecipeTexts` (`domain/model`) translates when showing: use `LocalRecipeTexts.current` in screens, and `UiText.Ingredient/Area/Category` in ViewModels. Never store or compare a translated text. `RecipeTextsRepository` downloads `/api/translations/{fr|ar}` for the app's language and keeps it in `filesDir/translations`. It asks again when new recipes arrive (`MealRepository.downloads`), because shared recipes come with their own translations. Missing texts show in English. Translate a measure before scaling it.

Numbers are always 0-9, also in Arabic: `MainActivity.useLocales` sets the `nu=latn` locale, so format with the default locale or string resources and don't write ٠-٩ in `values-ar`.

Changing the language doesn't restart the activity (`configChanges` in the manifest): `ProvideLanguage` redraws every screen, behind the greeting of `LanguageTransitionHost`. So never keep a formatted text or a formatter in a `remember` without the locale as its key, and keep texts out of ViewModels (use `UiText`).

### AI chat

`ChefRepository` (shared by the Chef tab and cook mode) sends questions to the backend and keeps the questions left today, which the server returns with every answer. The app only displays the limit. Requests carry `X-Device-Id`, a hash of the phone's Android id (`UserPreferencesManager.aiDeviceId`), and the account's token: the server counts both and answers 403 `email_unverified` until the email is confirmed.

Photo scans share `FoodScanScreen`/`FoodScanViewModel`: `ScanSource.FRIDGE` and `RECEIPT` fill the pantry, `MEAL` shows calories and nutrients. A scanned meal goes in the food log at once, and `FoodScanViewModel` keeps that row the same as the screen until it is closed or undone. The user can name the dish before or after (`correctDish` sends the photo again with the name, which counts as a scan) and say how much of it they ate. Food in the log is changed with `EditFoodSheet`.

### My nutrition

Everything eaten is one `FoodLog` row (`food_log`), kept on the phone: from a meal scan, servings of a cooked recipe, a planned meal ticked as eaten, or typed by hand. The plan and My nutrition both show these rows, so never copy them into `planned_meals`. A null nutrient means unknown, not zero: recipes without amounts only have calories, and `FoodTotal.isMissingNutrients` makes the screen say so. `EatingTime` is the planner's meals plus snacks. `CalculateDailyNeedsUseCase` holds the calorie and nutrient formulas and their safety limits (adults only, no weight loss when underweight, a minimum); don't loosen them. `BodyProfile` is in its own DataStore. Drinks are `WaterLog` rows; the target is `DailyNeeds.drinksMl`.

`SuggestMealsUseCase` picks recipes for the next meal on the phone, from what is left of the day, the goal and the user's likes. The diet and allergies must always rule a recipe out, and recipes without known nutrients aren't suggested. Once the day's target is reached it only gives light ideas: never tell the user not to eat.

`DietAnalyzer` finds allergens by words in English ingredient names. When recipes with new ingredients are added, check that it knows them: a missed allergen is worse than a false one.

### Shared recipes

Users share recipes from the form in `presentation/community`; `CommunityRepository` keeps the unsent `RecipeDraft` in a file. The backend has Gemini check, correct and translate each one, looks for a free photo, and then sends it with `/api/food` like any other recipe, with `credit.author` set. So a recipe can also disappear from the catalogue: screens must cope with a saved, planned or logged `mealId` that no longer exists. Only show the name in `credit.author`, never the account's email. A scanned meal opens the same form with its dish and foods (`openRecipeForm`), and "Fill in with AI" (`ChefRepository.fillRecipe`) completes what is missing, with Undo. The user's own photo (`RecipeDraft.photo`, from the scan or the form) is sent with the recipe; the server checks both in one AI request, so don't add separate ones. Nothing is shared before the user agrees in `ShareConsentDialog`. "Report a problem" on every recipe page emails the owner; reports carry `X-Device-Id`, because several accounts on one phone count as one report.

### Accounts

`SessionManager` (`data/session`) holds the tokens and renews them; use `sessionManager.authorized { token -> ... }` for requests that need the account. They are stored encrypted with a Keystore key and left out of backups. Signing up is two steps: details, then the emailed code (`EmailCodeFlow`), which creates the account. `ConfirmEmailScreen` does the same for accounts made before 1.2.

## Testing notes

Unit tests use JUnit4, MockK, `kotlinx-coroutines-test` (`runTest`) and `ktor-client-mock`. Code under test calls `android.util.Log`, so tests must `mockkStatic(Log::class)` (see `RegisterRepositoryTest`). Shared fixtures are in `app/src/test/.../data/remote/datasource/utils/TestDataBuilder.kt`.

## CI / branching

`.github/workflows/ci.yml`: PRs target `develop`, `test`, or `main`. Pipeline = lint → assemble + unit tests for Debug and Release. Push to `main` publishes a signed APK/AAB as the GitHub Release `v<versionName>`, then uploads a second APK, built with `GOOGLE_SIGN_IN=false` (no Google button on the login screen), to AppGallery as a draft (`scripts/appgallery_draft.py`; never submitted for review). Bump `versionName` and `versionCode` before merging to `main`; CI checks this. Setup and secrets: `RELEASING.md`. Firebase steps are placeholders.
