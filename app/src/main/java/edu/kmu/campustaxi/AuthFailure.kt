package edu.kmu.campustaxi

internal fun authFailureMessage(code: String?, detail: String?, register: Boolean): String {
    // Some SDK failures arrive as generic internal errors. Never display raw server text.
    val message = detail.orEmpty().uppercase()
    return when {
        code == "ERROR_INVALID_API_KEY" || "API KEY NOT VALID" in message ||
            "API_KEY_INVALID" in message || "API_KEY_EXPIRED" in message ->
            "Firebase rejected the API key. Check the exact capitalization of the Android client's current_key and rebuild."
        code == "ERROR_APP_NOT_AUTHORIZED" || "API_KEY_SERVICE_BLOCKED" in message ||
            "API_KEY_ANDROID_APP_BLOCKED" in message || "ARE BLOCKED" in message ->
            "Firebase blocked this app. Check the API key restrictions, package name and signing certificate."
        code == "ERROR_OPERATION_NOT_ALLOWED" || "OPERATION_NOT_ALLOWED" in message ->
            "Email/password access is disabled. Check Firebase Authentication sign-in providers."
        code == "ERROR_CONFIGURATION_NOT_FOUND" || "CONFIGURATION_NOT_FOUND" in message ->
            "Check Firebase Authentication setup and the project selected by the API key."
        code == "ERROR_NETWORK_REQUEST_FAILED" ->
            "Cannot reach Firebase. Check the device's connection and try again."
        code == "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait before trying again."
        code == "ERROR_USER_DISABLED" -> "This account is disabled. Contact the project administrator."
        code == "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
        code == "ERROR_WEAK_PASSWORD" || "PASSWORD_DOES_NOT_MEET_REQUIREMENTS" in message ->
            "The password does not meet this project's password policy."
        code == "ERROR_EMAIL_ALREADY_IN_USE" -> "Try signing in or resetting your password."
        code in listOf("ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS",
            "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND") || "INVALID_LOGIN_CREDENTIALS" in message ->
            "Check your email and password or reset your password."
        register -> "Could not create the account. Try again or contact the project administrator."
        else -> "Could not sign in. Try again or contact the project administrator."
    }
}
