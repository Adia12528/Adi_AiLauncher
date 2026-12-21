package com.aioperatingsys.adi.data.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactInfo(
  val name: String,
  val phoneNumber: String,
)

class ContactRepository(private val context: Context) {

  fun hasPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.READ_CONTACTS,
    ) == PackageManager.PERMISSION_GRANTED
  }

  suspend fun loadContacts(): List<ContactInfo> = withContext(Dispatchers.IO) {
    if (!hasPermission()) return@withContext emptyList()

    val results = mutableListOf<ContactInfo>()
    val seenNames = HashSet<String>()
    val projection = arrayOf(
      ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
      ContactsContract.CommonDataKinds.Phone.NUMBER,
    )

    runCatching {
      context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        projection,
        null,
        null,
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
      )?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
        while (cursor.moveToNext() && results.size < 500) {
          val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
          val number = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
          if (name.isNotEmpty() && number.isNotEmpty() && seenNames.add(name.lowercase())) {
            results += ContactInfo(name = name, phoneNumber = number)
          }
        }
      }
    }
    results
  }
}
