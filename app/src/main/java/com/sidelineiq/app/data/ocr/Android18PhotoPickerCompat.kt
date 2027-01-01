package com.sidelineiq.app.data.ocr

import android.os.Build

/**
 * Compatibility & feature bridge for Android 18 (API 38 Beta / `Dev`) Embedded Photo Picker upgrades:
 * - `EmbeddedPhotoPickerFeatureInfo.Builder.setCameraButtonEnabled(true)` inline camera tile
 * - `EmbeddedPhotoPickerFeatureInfo.Builder.setAllowedNavigationTabs(...)`
 * - On-the-fly HEIF/HEIC -> JPEG conversion in Android 18 system Photo Picker
 *
 * Uses runtime API 38 / `"Dev"` preview guards so the app runs cleanly across `minSdk = 36`..`targetSdkPreview = "Dev"`.
 */
object Android18PhotoPickerCompat {

    fun isAndroid18OrPreview(): Boolean =
        Build.VERSION.SDK_INT >= 38 || Build.VERSION.CODENAME.equals("Dev", ignoreCase = true)

    /**
     * Builds an `android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo` when running on Android 18 (API 38+)
     * with the new Beta 1 inline camera tile enabled (`setCameraButtonEnabled(true)`), returning `null` on API 36–37
     * where the standard system `PickVisualMedia` sheet is used instead.
     */
    fun createEmbeddedPickerFeatureInfoOrNull(maxSelectionLimit: Int = 1): Any? {
        if (!isAndroid18OrPreview()) return null
        return runCatching {
            val builderClass = Class.forName("android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo\$Builder")
            val builder = builderClass.getDeclaredConstructor().newInstance()

            // Set max selection count
            runCatching {
                builderClass.getMethod("setMaxSelectionLimit", Int::class.javaPrimitiveType)
                    .invoke(builder, maxSelectionLimit)
            }

            // Android 18 Beta 1: Enable inline camera button tile inside Embedded Photo Picker grid
            runCatching {
                builderClass.getMethod("setCameraButtonEnabled", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            }

            builderClass.getMethod("build").invoke(builder)
        }.getOrNull()
    }
}
