package com.example.purritify.ui.screens.soundcapsule

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import android.widget.Toast
import androidx.annotation.DrawableRes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.R
import com.example.purritify.data.repository.AnalyticsRepository
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import android.app.Activity
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.core.content.FileProvider

data class SoundCapsuleShareData(
    val month: String,
    val year: String,
    @DrawableRes val bannerRes: Int,
    val date: String,
    val timeListened: Int,
    val topArtists: List<Pair<Int, String>>,
    val topSongs:   List<Pair<Int, String>>
)

@HiltViewModel
class SoundCapsuleShareViewModel @Inject constructor(
    private val analyticsRepo: AnalyticsRepository,
    @ApplicationContext private val ctx: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<SoundCapsuleShareData?>(null)
    val uiState: StateFlow<SoundCapsuleShareData?> = _uiState.asStateFlow()

    init { loadCapsule() }

    private fun loadCapsule() = viewModelScope.launch {
        val now      = YearMonth.now()
        val monthKey = now.toString() // e.g. "2025-05"

        // 1) fetch raw analytics
        val repo       = analyticsRepo.getMonthlyAnalytics(monthKey)
        val timeDetail = analyticsRepo.getTimeListenedDetail(monthKey)

        // 2) banner from your res/drawable
        val bannerRes = R.drawable.share_sound_capsule

        // 3) human-readable month & year
        val monthName = now.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        val year      = now.year.toString()
        val date      = "$monthName $year"

        // 4) time listened in minutes
        val minutes = timeDetail.totalMinutes

        // 5) top artists & songs
        val artists = analyticsRepo
            .getTopArtistsDetail(monthKey)
            .artists
            .map { it.position to it.name }

        val songs = analyticsRepo
            .getTopSongsDetail(monthKey)
            .songs
            .map { it.position to it.title }

        _uiState.value = SoundCapsuleShareData(
            month         = monthName,
            year          = year,
            bannerRes     = bannerRes,
            date          = date,
            timeListened  = minutes,
            topArtists    = artists,
            topSongs      = songs
        )
    }

    fun copyLinkToClipboard(monthKey: String) {
        val uri = "purrytify://capsule/$monthKey"
        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("Sound Capsule Link", uri)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(ctx, "Copied link: $uri", Toast.LENGTH_SHORT).show()
    }

    fun shareCardAsImage(hostView: View, targetPackageName: String?) {
        val activity = (hostView.context as? Activity).also {
            if (it == null) {
                Log.e("ShareDebug", "hostView.context isn’t an Activity!")
                Toast.makeText(ctx, "Error: Unable to access Activity", Toast.LENGTH_SHORT).show()
            }
        } ?: return

        val window = activity.window

        val loc = IntArray(2).also { hostView.getLocationInWindow(it) }
        val rect = Rect(loc[0], loc[1],
            loc[0] + hostView.width,
            loc[1] + hostView.height)

        val bitmap = Bitmap.createBitmap(hostView.width,
            hostView.height,
            Bitmap.Config.ARGB_8888)

        PixelCopy.request(window, rect, bitmap, { copyResult ->
            if (copyResult == PixelCopy.SUCCESS) {
                try {
                    val cacheDir = File(ctx.cacheDir, "shared_images").apply { mkdirs() }
                    val outFile = File(cacheDir, "capsule_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    Log.d("ShareDebug", "Saved image: ${outFile.absolutePath}")

                    val uri = FileProvider.getUriForFile(
                        ctx,
                        "${ctx.packageName}.provider",
                        outFile
                    )
                    Log.d("ShareDebug", "Content URI: $uri")

                    ctx.grantUriPermission(
                        targetPackageName ?: "",
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )

                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (!targetPackageName.isNullOrEmpty()) setPackage(targetPackageName)
                    }

                    activity.startActivity(
                        Intent.createChooser(share, "Share Sound Capsule")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    Log.d("ShareDebug", "Share chooser launched")

                } catch (e: Exception) {
                    Log.e("ShareDebug", "Failed during share flow", e)
                    Toast.makeText(ctx, "Error sharing image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Log.e("ShareDebug", "PixelCopy failed with code $copyResult")
                Toast.makeText(ctx, "Snapshot failed, code: $copyResult", Toast.LENGTH_SHORT).show()
            }
        }, Handler(Looper.getMainLooper()))
    }
}
