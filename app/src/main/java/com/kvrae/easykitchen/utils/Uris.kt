package com.kvrae.easykitchen.utils
import com.kvrae.easykitchen.BuildConfig


//const val BASE_URL_TEST = BuildConfig.BASE_URL_TEST
const val BASE_URL =  BuildConfig.BASE_URL

const val INGREDIENT_IMAGE_URL = "https://www.themealdb.com/images/ingredients/"
const val CATEGORIES_URL = "${BASE_URL}categories"
const val TRANSLATIONS_URL = "${BASE_URL}translations"
const val INGREDIENTS_URL = "${BASE_URL}ingredients"
const val MEALS_URL = "${BASE_URL}food"

const val LOGIN_URL = "${BASE_URL}login"
const val GOOGLE_LOGIN_URL = "${BASE_URL}auth/google"
const val SIGN_UP_URL = "${BASE_URL}signup"
const val CONFIRM_SIGN_UP_URL = "${BASE_URL}signup/confirm"
const val EMAIL_CODE_URL = "${BASE_URL}email/code"
const val CONFIRM_EMAIL_URL = "${BASE_URL}email/confirm"
const val REFRESH_URL = "${BASE_URL}refresh"
const val LOGOUT_URL = "${BASE_URL}logout"

const val FORGET_PASSWORD_URL = "${BASE_URL}forgot"
const val VERIFY_OTP_URL = "${BASE_URL}verify"
const val RESET_PASSWORD_URL = "${BASE_URL}reset"

// AI chef and photo scans
const val AI_CHAT_URL = "${BASE_URL}ai/chat"
const val AI_SCAN_URL = "${BASE_URL}ai/scan"
const val AI_RECIPE_URL = "${BASE_URL}ai/recipe"
const val AI_LIMITS_URL = "${BASE_URL}ai/limits"

// Recipes shared by users
const val COMMUNITY_RECIPES_URL = "${BASE_URL}community/recipes"
const val COMMUNITY_REPORTS_URL = "${BASE_URL}community/reports"

// Server Health Check
const val HEALTH_CHECK_URL = BASE_URL  // Ping base URL to wake up server

