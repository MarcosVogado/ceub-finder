package com.example.ceubfinder.camera

import android.content.Context
import android.net.Uri
import com.example.ceubfinder.util.FileUtils
import java.io.File

object CameraCaptureManager {

    fun createImageFileAndUri(context: Context): Pair<File, Uri>? {
        return try {
            val file = FileUtils.createCameraImageFile(context)
            val uri = FileUtils.getUriForFile(context, file)
            Pair(file, uri)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
