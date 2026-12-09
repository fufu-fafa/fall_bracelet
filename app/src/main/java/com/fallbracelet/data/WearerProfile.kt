package com.fallbracelet.data

import org.json.JSONObject
import java.util.Calendar

/**
 * What a caregiver reads to the 119 operator: set on the wearer phone, kept on the relay and sent
 * with every alarm. All optional; the alarm screen leaves out what's blank.
 */
data class WearerProfile(
    val fullName: String = "",
    val birthYear: Int? = null,
    val address: String = "",
    val conditions: String = "",
) {
    val isEmpty get() = fullName.isBlank() && birthYear == null && address.isBlank() && conditions.isBlank()

    fun age(now: Calendar = Calendar.getInstance()): Int? = birthYear?.let { now.get(Calendar.YEAR) - it }

    fun toJson(): JSONObject = JSONObject()
        .put("fullName", fullName)
        .put("birthYear", birthYear ?: JSONObject.NULL)
        .put("address", address)
        .put("conditions", conditions)

    companion object {
        fun from(o: JSONObject?): WearerProfile? = o?.let {
            WearerProfile(
                fullName = it.optString("fullName").takeUnless { s -> s == "null" }.orEmpty(),
                birthYear = it.optInt("birthYear").takeIf { y -> y > 0 },
                address = it.optString("address").takeUnless { s -> s == "null" }.orEmpty(),
                conditions = it.optString("conditions").takeUnless { s -> s == "null" }.orEmpty(),
            )
        }

        /** From a flattened FCM data message. */
        fun from(data: Map<String, String>): WearerProfile? = WearerProfile(
            fullName = data["fullName"].orEmpty(),
            birthYear = data["birthYear"]?.toIntOrNull(),
            address = data["address"].orEmpty(),
            conditions = data["conditions"].orEmpty(),
        ).takeUnless { it.isEmpty }
    }
}
