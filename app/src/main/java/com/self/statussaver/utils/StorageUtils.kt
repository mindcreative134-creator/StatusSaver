package com.self.statussaver.utils

import android.net.Uri
import android.os.Build

object StorageUtils {
    // Android 11+ Specific scoped storage URIs
    private const val WHATSAPP_URI_ANDROID_11 = "content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia%2Fcom.whatsapp%2FWhatsApp%2FMedia%2F.Statuses"
    private const val WHATSAPP_BIZ_URI_ANDROID_11 = "content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia%2Fcom.whatsapp.w4b%2FWhatsApp%20Business%2FMedia%2F.Statuses"

    fun getInitialUri(isBusiness: Boolean = false): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return if (isBusiness) {
                Uri.parse(WHATSAPP_BIZ_URI_ANDROID_11)
            } else {
                Uri.parse(WHATSAPP_URI_ANDROID_11)
            }
        }
        return null
    }
}
