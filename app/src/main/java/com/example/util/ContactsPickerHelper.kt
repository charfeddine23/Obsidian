package com.example.util

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat
import com.example.BuildConfig

data class ImportedContact(
    val name: String,
    val phone: String
)

object ContactsPickerHelper {

    fun hasReadContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Ordered list of standard Android Contact Picker intents.
     * - When READ_CONTACTS is granted, Contacts.CONTENT_URI is preferred so contacts
     *   both with and without phone numbers can be picked cleanly.
     * - When READ_CONTACTS is not granted, Phone.CONTENT_URI is preferred first because
     *   the returned data URI includes DISPLAY_NAME and NUMBER directly via temporary grant.
     */
    fun buildCandidatePickerIntents(hasPermission: Boolean): List<Intent> {
        val rawIntents = if (hasPermission) {
            listOf(
                Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI),
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI),
                Intent(Intent.ACTION_PICK).apply {
                    type = ContactsContract.Contacts.CONTENT_TYPE
                },
                Intent(Intent.ACTION_PICK).apply {
                    type = ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
                },
                Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                },
                Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
                }
            )
        } else {
            listOf(
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI),
                Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI),
                Intent(Intent.ACTION_PICK).apply {
                    type = ContactsContract.Contacts.CONTENT_TYPE
                },
                Intent(Intent.ACTION_PICK).apply {
                    type = ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
                },
                Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                },
                Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
                }
            )
        }

        return rawIntents.map { intent ->
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Attempts to open the system Contacts picker using resolved candidates first,
     * and falling back across all candidate intents if needed.
     */
    fun tryLaunchExternalPicker(
        context: Context,
        launcher: ActivityResultLauncher<Intent>,
        hasPermission: Boolean
    ): Boolean {
        val candidates = buildCandidatePickerIntents(hasPermission)
        val pm = context.packageManager

        val resolved = try {
            candidates.filter { it.resolveActivity(pm) != null }
        } catch (e: Exception) {
            Log.w("ContactsPickerHelper", "resolveActivity failed (${e.javaClass.simpleName})")
            emptyList()
        }

        val orderedToTry = (resolved + candidates).distinct()
        for (intent in orderedToTry) {
            try {
                launcher.launch(intent)
                return true
            } catch (e: ActivityNotFoundException) {
                if (BuildConfig.DEBUG) {
                    Log.d("ContactsPickerHelper", "Picker intent unavailable (${e.javaClass.simpleName})")
                }
            } catch (e: SecurityException) {
                Log.w("ContactsPickerHelper", "Picker intent security exception (${e.javaClass.simpleName})")
            } catch (e: Exception) {
                Log.w("ContactsPickerHelper", "Picker intent launch failed (${e.javaClass.simpleName})")
            }
        }
        return false
    }

    /**
     * Extracts contact name and phone number from either:
     * - A CommonDataKinds.Phone URI (data/#) which carries DISPLAY_NAME & NUMBER directly
     * - A Contacts URI (contacts/lookup/# or contacts/#) with optional secondary Phone query
     */
    fun extractContactFromUri(context: Context, contactUri: Uri): ImportedContact? {
        var contactName = ""
        var contactPhone = ""
        var contactId: String? = null
        var lookupKey: String? = null
        var hasPhone = 0

        try {
            context.contentResolver.query(contactUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        .takeIf { it != -1 }
                        ?: cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    if (nameIdx != -1) {
                        contactName = cursor.getString(nameIdx)?.trim().orEmpty()
                    }

                    val mimeIdx = cursor.getColumnIndex(ContactsContract.Data.MIMETYPE)
                    val mimeType = if (mimeIdx != -1) cursor.getString(mimeIdx) else null
                    val phoneColIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val hasPhoneColIdx = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)

                    // Direct Phone/Data URI row contains Phone.NUMBER directly (no Contacts.HAS_PHONE_NUMBER)
                    if (phoneColIdx != -1 && (
                            mimeType == ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE ||
                                hasPhoneColIdx == -1
                            )
                    ) {
                        contactPhone = cursor.getString(phoneColIdx)?.trim().orEmpty()
                    }

                    val contactIdIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                        .takeIf { it != -1 }
                        ?: cursor.getColumnIndex(ContactsContract.Contacts._ID)
                    if (contactIdIdx != -1) {
                        contactId = cursor.getString(contactIdIdx)
                    }

                    val lookupIdx = cursor.getColumnIndex(ContactsContract.Contacts.LOOKUP_KEY)
                    if (lookupIdx != -1) {
                        lookupKey = cursor.getString(lookupIdx)
                    }

                    if (hasPhoneColIdx != -1) {
                        hasPhone = cursor.getInt(hasPhoneColIdx)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("ContactsPickerHelper", "extractContactFromUri primary query failed (${e.javaClass.simpleName})")
            return null
        }

        // Secondary Phone lookup when URI was a Contacts URI (not a Phone data URI)
        if (contactPhone.isBlank() && (!contactId.isNullOrBlank() || !lookupKey.isNullOrBlank())) {
            val shouldQueryPhones = hasPhone > 0 || !contactId.isNullOrBlank()
            if (shouldQueryPhones) {
                try {
                    val currentContactId = contactId?.takeIf { it.isNotBlank() }
                    val currentLookupKey = lookupKey?.takeIf { it.isNotBlank() }
                    val querySpec = when {
                        currentContactId != null ->
                            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?" to arrayOf(currentContactId)
                        currentLookupKey != null ->
                            "${ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY} = ?" to arrayOf(currentLookupKey)
                        else -> null
                    }

                    if (querySpec != null) {
                        context.contentResolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                            querySpec.first,
                            querySpec.second,
                            null
                        )?.use { phoneCursor ->
                            if (phoneCursor.moveToFirst()) {
                                val numIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                if (numIdx != -1) {
                                    contactPhone = phoneCursor.getString(numIdx)?.trim().orEmpty()
                                }
                            }
                        }
                    }
                } catch (e: SecurityException) {
                    Log.w("ContactsPickerHelper", "Secondary phone query denied (${e.javaClass.simpleName})")
                } catch (e: Exception) {
                    Log.w("ContactsPickerHelper", "Secondary phone query failed (${e.javaClass.simpleName})")
                }
            }
        }

        if (contactName.isBlank() && contactPhone.isBlank()) {
            return null
        }
        return ImportedContact(name = contactName, phone = contactPhone)
    }

    /**
     * Queries device contacts directly for the in-app fallback contacts selector
     * when READ_CONTACTS is granted.
     */
    fun loadDeviceContacts(context: Context): List<ImportedContact> {
        if (!hasReadContactsPermission(context)) return emptyList()

        val result = mutableListOf<ImportedContact>()
        val seenKeys = mutableSetOf<String>()

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val name = if (nameIdx != -1) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    val phone = if (numIdx != -1) cursor.getString(numIdx)?.trim().orEmpty() else ""
                    if (name.isNotBlank() || phone.isNotBlank()) {
                        val key = "${name.lowercase()}|${phone.filter { it.isDigit() || it == '+' }}"
                        if (seenKeys.add(key)) {
                            result.add(ImportedContact(name = name.ifBlank { phone }, phone = phone))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("ContactsPickerHelper", "Phone contacts query failed (${e.javaClass.simpleName})")
        }

        // Also include contacts without phone numbers if they aren't already listed by name
        try {
            val existingNames = result.map { it.name.lowercase() }.toSet()
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                null,
                null,
                "${ContactsContract.Contacts.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val name = if (nameIdx != -1) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    if (name.isNotBlank() && name.lowercase() !in existingNames) {
                        result.add(ImportedContact(name = name, phone = ""))
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("ContactsPickerHelper", "Display-name contacts query failed (${e.javaClass.simpleName})")
        }

        return result.sortedBy { it.name.lowercase() }
    }

    fun openAppSettings(context: Context): Boolean {
        return try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w("ContactsPickerHelper", "Failed opening app settings (${e.javaClass.simpleName})")
            false
        }
    }
}
