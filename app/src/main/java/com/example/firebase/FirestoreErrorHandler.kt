package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun provideFirestore(context: Context): FirebaseFirestore {
    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
    return FirebaseFirestore.getInstance(dbId)
}

fun logFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val user = Firebase.auth.currentUser
    val payload = JSONObject().apply {
        put("error", error.localizedMessage ?: error.toString())
        put("operationType", operationType.value)
        put("path", path ?: "")
        put("authInfo", JSONObject().apply {
            put("userId", user?.uid ?: JSONObject.NULL)
            put("email", user?.email ?: JSONObject.NULL)
        })
    }
    Log.e("FirestoreError", payload.toString(), error)
    return error.localizedMessage ?: "A database error occurred."
}
