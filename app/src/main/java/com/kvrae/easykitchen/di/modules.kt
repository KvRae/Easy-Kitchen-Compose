package com.kvrae.easykitchen.di

import android.util.Log
import com.kvrae.easykitchen.BuildConfig
import com.kvrae.easykitchen.data.local.dao.MealDao
import com.kvrae.easykitchen.data.local.database.EasyKitchenDb
import com.kvrae.easykitchen.data.local.datasource.MessageLimitLocalDataSource
import com.kvrae.easykitchen.data.local.datasource.MessageLimitStorage
import com.kvrae.easykitchen.data.remote.datasource.CategoryRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.CategoryRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.ForgetPasswordRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.ForgetPasswordRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.GeminiRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.GeminiRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.IngredientRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.IngredientRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.LoginRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.LoginRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.MealRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.MealsRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.RegisterRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.RegisterRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.ResetPasswordRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.ResetPasswordRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.ServerHealthRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.ServerHealthRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.VerifyOtpRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.VerifyOtpRemoteDataSourceImpl
import com.kvrae.easykitchen.data.repository.AuthRepository
import com.kvrae.easykitchen.data.repository.AuthRepositoryImpl
import com.kvrae.easykitchen.data.repository.CategoryRepository
import com.kvrae.easykitchen.data.repository.CategoryRepositoryImpl
import com.kvrae.easykitchen.data.repository.ForgetPasswordRepository
import com.kvrae.easykitchen.data.repository.ForgetPasswordRepositoryImpl
import com.kvrae.easykitchen.data.repository.GeminiRepository
import com.kvrae.easykitchen.data.repository.GeminiRepositoryImpl
import com.kvrae.easykitchen.data.repository.IngredientRepository
import com.kvrae.easykitchen.data.repository.IngredientRepositoryImpl
import com.kvrae.easykitchen.data.repository.LocationRepository
import com.kvrae.easykitchen.data.repository.LocationRepositoryImpl
import com.kvrae.easykitchen.data.repository.LoginRepository
import com.kvrae.easykitchen.data.repository.LoginRepositoryImpl
import com.kvrae.easykitchen.data.repository.MealRepository
import com.kvrae.easykitchen.data.repository.MealRepositoryImpl
import com.kvrae.easykitchen.data.repository.MealPlanRepository
import com.kvrae.easykitchen.data.repository.MealPlanRepositoryImpl
import com.kvrae.easykitchen.data.repository.MessageLimitRepositoryImpl
import com.kvrae.easykitchen.data.repository.RegisterRepository
import com.kvrae.easykitchen.data.repository.RegisterRepositoryImpl
import com.kvrae.easykitchen.data.repository.SavedMealRepository
import com.kvrae.easykitchen.data.repository.ServerHealthRepository
import com.kvrae.easykitchen.data.repository.ServerHealthRepositoryImpl
import com.kvrae.easykitchen.data.repository.UserPreferencesRepositoryImpl
import com.kvrae.easykitchen.data.util.SystemDateProvider
import com.kvrae.easykitchen.domain.repository.MessageLimitRepository
import com.kvrae.easykitchen.domain.repository.UserPreferencesRepository
import com.kvrae.easykitchen.domain.usecases.AddMealToPlanUseCase
import com.kvrae.easykitchen.domain.usecases.BuildGoogleCredentialRequestUseCase
import com.kvrae.easykitchen.domain.usecases.BuildShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.ClearShoppingChecksUseCase
import com.kvrae.easykitchen.domain.usecases.ClearWeekPlanUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveMealPlanUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveShoppingCheckedUseCase
import com.kvrae.easykitchen.domain.usecases.RemovePlannedMealUseCase
import com.kvrae.easykitchen.domain.usecases.ToggleShoppingItemUseCase
import com.kvrae.easykitchen.domain.usecases.ClearSavedMealsUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteSavedMealUseCase
import com.kvrae.easykitchen.domain.usecases.FilterMealsByAreaUseCase
import com.kvrae.easykitchen.domain.usecases.MatchMealsToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.AddToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.RemoveFromPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ClearPantryUseCase
import com.kvrae.easykitchen.domain.usecases.SetPantryExpiryUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveShoppingExtrasUseCase
import com.kvrae.easykitchen.domain.usecases.AddToShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.RemoveShoppingExtraUseCase
import com.kvrae.easykitchen.domain.usecases.MoveBoughtToPantryUseCase
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.DietProfileRepositoryImpl
import com.kvrae.easykitchen.data.repository.RecipeInfoRepository
import com.kvrae.easykitchen.data.repository.RecipeInfoRepositoryImpl
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRemoteDataSourceImpl
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetRecipeInfoUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.SaveDietProfileUseCase
import com.kvrae.easykitchen.presentation.diet.DietProfileViewModel
import com.kvrae.easykitchen.presentation.meal_detail.RecipeInfoViewModel
import com.kvrae.easykitchen.data.repository.PantryRepositoryImpl
import com.kvrae.easykitchen.domain.usecases.ForgetPasswordUseCase
import com.kvrae.easykitchen.domain.usecases.GeminiChatUseCase
import com.kvrae.easykitchen.domain.usecases.GetCategoryUseCase
import com.kvrae.easykitchen.domain.usecases.GetIngredientsUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetMessageLimitStatusUseCase
import com.kvrae.easykitchen.domain.usecases.GetSavedMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetUserLocationUseCase
import com.kvrae.easykitchen.domain.usecases.HandleGoogleCredentialResultUseCase
import com.kvrae.easykitchen.domain.usecases.LoginUseCase
import com.kvrae.easykitchen.domain.usecases.PingServerUseCase
import com.kvrae.easykitchen.domain.usecases.RegisterUseCase
import com.kvrae.easykitchen.domain.usecases.ResetPasswordUseCase
import com.kvrae.easykitchen.domain.usecases.SaveMealUseCase
import com.kvrae.easykitchen.domain.usecases.TryConsumeMessageUseCase
import com.kvrae.easykitchen.domain.usecases.VerifyResetCodeUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import com.kvrae.easykitchen.presentation.chat.ChatViewModel
import com.kvrae.easykitchen.presentation.filtered_meals.FilteredMealsViewModel
import com.kvrae.easykitchen.presentation.forget_password.ForgetPasswordViewModel
import com.kvrae.easykitchen.presentation.home.HomeViewModel
import com.kvrae.easykitchen.presentation.ingrendient.IngredientViewModel
import com.kvrae.easykitchen.presentation.login.GoogleAuthViewModel
import com.kvrae.easykitchen.presentation.login.LoginViewModel
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.meals.SavedMealsViewModel
import com.kvrae.easykitchen.presentation.onboarding.OnboardingViewModel
import com.kvrae.easykitchen.presentation.planner.MealPlannerViewModel
import com.kvrae.easykitchen.presentation.register.RegisterViewModel
import com.kvrae.easykitchen.presentation.splash.SplashViewModel
import com.kvrae.easykitchen.utils.UserPreferencesManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.observer.ResponseObserver
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val networkModule = module {
    single {
        HttpClient(Android) {
            install(ContentNegotiation) {
                json(Json {
                    prettyPrint = true
                    isLenient = true
                    ignoreUnknownKeys = true

                })
            }
            install(Logging) {
                // Never log request/response bodies (passwords, OTPs, tokens) in release builds
                level = if (BuildConfig.DEBUG) LogLevel.ALL else LogLevel.NONE
            }
            install(ResponseObserver) {
                onResponse { response ->
                    Log.i("HTTP status:", "${response.status.value}")
                }
            }
            install(DefaultRequest) {
                header("Content-Type", "application/json")
                header("Accept", "application/json")
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 10000
                connectTimeoutMillis = 10000
                socketTimeoutMillis = 10000
            }
            engine {
                connectTimeout = 10_000
            }
        }
    }
}

val dataModule = module {

    single<LoginRemoteDataSource> { LoginRemoteDataSourceImpl(get()) }
    single<LoginRepository> { LoginRepositoryImpl(get()) }

    single<RegisterRemoteDataSource> { RegisterRemoteDataSourceImpl(get()) }
    single<RegisterRepository> { RegisterRepositoryImpl(get()) }

    single<IngredientRemoteDataSource> { IngredientRemoteDataSourceImpl(get()) }
    single<IngredientRepository> { IngredientRepositoryImpl(get(), get()) }

    single<CategoryRemoteDataSource> {CategoryRemoteDataSourceImpl(get())}
    single<CategoryRepository> { CategoryRepositoryImpl(get(), get()) }

    single<MealRemoteDataSource> {MealsRemoteDataSourceImpl(get())}

    single<MealRepository> {
        MealRepositoryImpl(
            get<MealRemoteDataSource>(),
            get<MealDao>(),
            get()
        )
    }

    single { SavedMealRepository(get()) }
    single<com.kvrae.easykitchen.data.remote.datasource.FoodScanRemoteDataSource> {
        com.kvrae.easykitchen.data.remote.datasource.FoodScanRemoteDataSourceImpl()
    }
    single<com.kvrae.easykitchen.data.repository.FoodScanRepository> {
        com.kvrae.easykitchen.data.repository.FoodScanRepositoryImpl(get())
    }

    single<MealPlanRepository> { MealPlanRepositoryImpl(get()) }
    single<PantryRepository> { PantryRepositoryImpl(get(), get(), get()) }
    single<RecipeInfoRemoteDataSource> { RecipeInfoRemoteDataSourceImpl() }
    single<RecipeInfoRepository> { RecipeInfoRepositoryImpl(get(), get()) }
    single<DietProfileRepository> { DietProfileRepositoryImpl(get()) }
    single<com.kvrae.easykitchen.data.repository.CookLogRepository> {
        com.kvrae.easykitchen.data.repository.CookLogRepositoryImpl(get())
    }

    single<AuthRepository> { AuthRepositoryImpl(get()) }

    single<GeminiRemoteDataSource> { GeminiRemoteDataSourceImpl() }
    single<GeminiRepository> { GeminiRepositoryImpl(get()) }

    single<LocationRepository> { LocationRepositoryImpl(get()) }

    single { UserPreferencesManager(get()) }
    single<UserPreferencesRepository> { UserPreferencesRepositoryImpl(get<UserPreferencesManager>()) }

    // Server Health
    single<ServerHealthRemoteDataSource> { ServerHealthRemoteDataSourceImpl(get()) }
    single<ServerHealthRepository> { ServerHealthRepositoryImpl(get()) }

    // Forget Password
    single<ForgetPasswordRemoteDataSource> { ForgetPasswordRemoteDataSourceImpl(get()) }
    single<VerifyOtpRemoteDataSource> { VerifyOtpRemoteDataSourceImpl(get()) }
    single<ResetPasswordRemoteDataSource> { ResetPasswordRemoteDataSourceImpl(get()) }
    single<ForgetPasswordRepository> {
        ForgetPasswordRepositoryImpl(
            get<ForgetPasswordRemoteDataSource>(),
            get<VerifyOtpRemoteDataSource>(),
            get<ResetPasswordRemoteDataSource>()
        )
    }

    single { MessageLimitLocalDataSource(get()) }
    single<MessageLimitStorage> { get<MessageLimitLocalDataSource>() }
    single<DateProvider> { SystemDateProvider() }
    single<MessageLimitRepository> { MessageLimitRepositoryImpl(get(), get()) }
}

val domainModule = module {
    factory { LoginUseCase(get()) }
    factory { RegisterUseCase(get()) }
    factory { GetIngredientsUseCase(get()) }
    factory { GetCategoryUseCase(get()) }
    factory { GetMealsUseCase(get()) }
    factory { GetUserLocationUseCase(get()) }
    factory { FilterMealsByAreaUseCase() }
    factory { MatchMealsToPantryUseCase() }
    factory { GetRecipeInfoUseCase(get()) }
    factory { ObserveDietProfileUseCase(get()) }
    factory { SaveDietProfileUseCase(get()) }
    factory { CheckMealDietUseCase() }
    factory { com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase() }
    factory { com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase(get()) }
    factory { com.kvrae.easykitchen.domain.usecases.LogCookedMealUseCase(get()) }
    factory { com.kvrae.easykitchen.domain.usecases.DeleteCookLogUseCase(get()) }
    factory { com.kvrae.easykitchen.domain.usecases.ObserveRecipeCookHistoryUseCase(get()) }
    factory { com.kvrae.easykitchen.domain.usecases.ComputeCookingStatsUseCase() }
    factory { ObservePantryUseCase(get()) }
    factory { AddToPantryUseCase(get()) }
    factory { RemoveFromPantryUseCase(get()) }
    factory { ClearPantryUseCase(get()) }
    factory { SetPantryExpiryUseCase(get()) }
    factory { ObserveShoppingExtrasUseCase(get()) }
    factory { AddToShoppingListUseCase(get()) }
    factory { RemoveShoppingExtraUseCase(get()) }
    factory { MoveBoughtToPantryUseCase(get()) }
    factory { BuildGoogleCredentialRequestUseCase() }
    factory { HandleGoogleCredentialResultUseCase(get()) }
    factory { GeminiChatUseCase(get()) }
    factory { SaveMealUseCase(get()) }
    factory { DeleteSavedMealUseCase(get()) }
    factory { GetSavedMealsUseCase(get()) }
    factory { ClearSavedMealsUseCase(get()) }
    factory { com.kvrae.easykitchen.domain.usecases.ScanFoodUseCase(get()) }
    factory { com.kvrae.easykitchen.domain.usecases.PrepareScanCandidatesUseCase() }
    factory { ForgetPasswordUseCase(get()) }
    factory { VerifyResetCodeUseCase(get()) }
    factory { ResetPasswordUseCase(get()) }
    factory { PingServerUseCase(get()) }
    factory { GetMessageLimitStatusUseCase(get()) }
    factory { TryConsumeMessageUseCase(get()) }
    factory { ObserveMealPlanUseCase(get()) }
    factory { AddMealToPlanUseCase(get()) }
    factory { RemovePlannedMealUseCase(get()) }
    factory { ClearWeekPlanUseCase(get()) }
    factory { ObserveShoppingCheckedUseCase(get()) }
    factory { ToggleShoppingItemUseCase(get()) }
    factory { ClearShoppingChecksUseCase(get()) }
    factory { BuildShoppingListUseCase() }
}

val presentationModule = module {
    viewModel { SplashViewModel(get<PingServerUseCase>(), get<UserPreferencesRepository>()) }
    viewModel { OnboardingViewModel(get<UserPreferencesRepository>()) }
    viewModel { MealsViewModel(get(), get(), get(), get(), get(), get()) }
    single { IngredientViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { FilteredMealsViewModel(get(), get(), get(), get(), get()) }
    viewModel { LoginViewModel(
        get<LoginUseCase>(),
        get<UserPreferencesManager>()
    ) }
    viewModel { RegisterViewModel(get()) }
    viewModel {
        HomeViewModel(
            get<GetMealsUseCase>(),
            get<GetCategoryUseCase>(),
            get<GetUserLocationUseCase>(),
            get<FilterMealsByAreaUseCase>(),
            get<ObserveDietProfileUseCase>(),
            get<CheckMealDietUseCase>(),
            get<ObserveMealPlanUseCase>(),
            get<ObservePantryUseCase>(),
            get<com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase>(),
            get<com.kvrae.easykitchen.domain.usecases.ComputeCookingStatsUseCase>(),
            get<MatchMealsToPantryUseCase>(),
            get<DateProvider>(),
        )
    }
    viewModel {
        GoogleAuthViewModel(
            get<BuildGoogleCredentialRequestUseCase>(),
            get<HandleGoogleCredentialResultUseCase>(),
            get<UserPreferencesManager>(),
            get()
        )
    }
    viewModel {
        ChatViewModel(
            get<GeminiChatUseCase>(),
            get<TryConsumeMessageUseCase>(),
            get<GetMessageLimitStatusUseCase>(),
            get<ObserveDietProfileUseCase>(),
            get<ObservePantryUseCase>(),
            get<com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase>(),
            get<DateProvider>(),
        )
    }
    viewModel { SavedMealsViewModel(get(), get(), get(), get()) }
    viewModel { com.kvrae.easykitchen.presentation.scan.FoodScanViewModel(get(), get(), get(), get()) }
    viewModel {
        MealPlannerViewModel(
            get(), get(), get(), get(), get(), get(), get(), get(), get(), get(),
            get(), get(), get(), get(), get(), get()
        )
    }
    viewModel { DietProfileViewModel(get(), get()) }
    viewModel { com.kvrae.easykitchen.presentation.cook.CookModeViewModel() }
    viewModel {
        com.kvrae.easykitchen.presentation.cook.CookChefViewModel(
            get<GeminiChatUseCase>(),
            get<TryConsumeMessageUseCase>(),
            get<GetMessageLimitStatusUseCase>(),
            get<ObserveDietProfileUseCase>(),
            get<ObservePantryUseCase>(),
            get<com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase>(),
            get<DateProvider>(),
        )
    }
    viewModel {
        com.kvrae.easykitchen.presentation.journal.CookJournalViewModel(get(), get(), get(), get(), get(), get())
    }
    viewModel { RecipeInfoViewModel(get(), get(), get(), get(), get()) }
    viewModel {
        ForgetPasswordViewModel(
            get<ForgetPasswordUseCase>(),
            get<VerifyResetCodeUseCase>(),
            get<ResetPasswordUseCase>()
        )
    }
}

val databaseModule = module {
    single { EasyKitchenDb.getInstance(get()) }
    single { get<EasyKitchenDb>().mealDao }
    single { get<EasyKitchenDb>().savedMealDao }
    single { get<EasyKitchenDb>().ingredientDao }
    single { get<EasyKitchenDb>().categoryDao }
    single { get<EasyKitchenDb>().mealPlanDao }
    single { get<EasyKitchenDb>().pantryDao }
    single { get<EasyKitchenDb>().recipeInfoDao }
    single { get<EasyKitchenDb>().cookLogDao }
}