package com.example.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

/**
 * Returns the default [FirebaseAuth] instance safely wrapped in [runCatching],
 * avoiding startup crashes if Firebase / google-services.json is unconfigured.
 */
fun safeFirebaseAuth(): FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()

fun safeAuthStateFlow(): Flow<FirebaseUser?> {
    val auth = safeFirebaseAuth() ?: return flowOf(null)
    return auth.authStateFlow()
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    trySend(runCatching { currentUser }.getOrNull())
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(runCatching { firebaseAuth.currentUser }.getOrNull())
    }
    runCatching { addAuthStateListener(listener) }
    awaitClose { runCatching { removeAuthStateListener(listener) } }
}

@Suppress("DiscouragedApi")
fun resolveDefaultWebClientId(context: Context): String? {
    return runCatching {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
    }.getOrNull()
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val auth = safeFirebaseAuth()
    if (auth == null) {
        onUnauthenticated()
        return
    }
    if (runCatching { auth.currentUser }.getOrNull() != null) {
        onAuthSuccess()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val activityContext = context as? Activity ?: run {
                onUnauthenticated()
                return@launch
            }
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val auth = safeFirebaseAuth()
    if (auth == null) {
        onAuthError(
            "خدمة Firebase Auth غير مهيأة حالياً.\n" +
                "يرجى مراجعة ملف google-services.json أو استخدام زر «المتابعة كضيف» حالياً."
        )
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onAuthError(
            "تسجيل الدخول عبر Google غير مفعّل بعد في إعدادات Firebase.\n" +
                "يرجى تفعيل Google Sign-In في Firebase Console أو استخدام زر «المتابعة كضيف» حالياً."
        )
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activityContext = context as? Activity
                ?: throw IllegalStateException("Activity context required for Google Sign-In")
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد المستلم غير مدعوم. حاول مجدداً أو تابع كضيف.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onAuthError(
                "تم إلغاء نافذة تسجيل الدخول بـ Google. تأكد من اختيار حساب Google أو اضغط «المتابعة كضيف».\n" +
                    "(Google Sign-In was dismissed — verify SHA-1 in Firebase Console or continue as Guest.)"
            )
        } catch (e: NoCredentialException) {
            Log.e(AUTH_TAG, "No Google credentials found", e)
            onAuthError(
                "لم يتم العثور على حساب Google جاهز على الجهاز أو أن بصمة SHA-1 غير مضافة في Firebase Console. يمكنك المتابعة كضيف الآن!"
            )
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            val detail = e.localizedMessage ?: "Unknown authentication error"
            onAuthError(
                "فشل تسجيل الدخول بـ Google: $detail\n" +
                    "تأكد من إضافة بصمة SHA-1 في Firebase Console أو استخدم «المتابعة كضيف»."
            )
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { safeFirebaseAuth()?.signOut() }
                onSignOutComplete()
            }
        }
    }
}
