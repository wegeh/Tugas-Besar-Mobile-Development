package com.example.purritify.ui.screens.soundcapsule

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.purritify.data.repository.AnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject
import android.app.Activity
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.core.content.FileProvider
import android.graphics.Bitmap
import android.util.Log
import java.io.File
import java.io.FileOutputStream

data class StreakShareUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val data: StreakShareData? = null
)

@HiltViewModel
class StreakShareViewModel @Inject constructor(
    private val analyticsRepo: AnalyticsRepository,
    @ApplicationContext private val ctx: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(StreakShareUiState())
    val uiState: StateFlow<StreakShareUiState> = _uiState.asStateFlow()

    init {
        loadStreakData()
    }

    fun loadStreakData() {
        viewModelScope.launch {
            _uiState.value = StreakShareUiState(loading = true)
            val monthKey = YearMonth.now().toString()
            try {
                val capsule = analyticsRepo.getMonthlyAnalytics(monthKey)
                val songId = capsule.streakSongId
                val songs = analyticsRepo.songRepository.getAllSongs(analyticsRepo.currentUserId()).first()
                val song = songs.firstOrNull { it.id.toString() == songId }

                val streak = song?.let {
                    StreakShareData(
                        days = capsule.dayStreak,
                        songTitle = it.title,
                        artistName = it.artist,
                        albumImageUrl = it.artworkPath,
                        dateRange = "${capsule.streakStartDate} – ${capsule.streakEndDate}"
                    )
                }

                _uiState.value = StreakShareUiState(data = streak, loading = false)
            } catch (e: Exception) {
                _uiState.value = StreakShareUiState(error = e.message, loading = false)
            }
        }
    }

    private fun makeUri(monthKey: String) = "purrytify://capsule/streak/$monthKey"

    fun copyLinkToClipboard(monthKey: String) {
        val uri = makeUri(monthKey)
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("Streak-Share Link", uri)
        cm.setPrimaryClip(clip)
        Toast.makeText(ctx, "Copied: $uri", Toast.LENGTH_SHORT).show()
    }

    fun sendLinkVia(pkg: String, monthKey: String) {
        val uri = makeUri(monthKey)
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, uri)
            `package` = pkg
            val chooser = Intent.createChooser(this, "Share your streak")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(if (resolveActivity(ctx.packageManager)==null) chooser else addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareStreakAsImage(hostView: View, targetPackageName: String?) {
        val activity = (hostView.context as? Activity).also {
            if (it == null) {
                Toast.makeText(ctx, "Not an Activity!", Toast.LENGTH_SHORT).show()
            }
        } ?: return

        val window = activity.window
        val loc = IntArray(2).also { hostView.getLocationInWindow(it) }
        val rect = Rect(loc[0], loc[1], loc[0] + hostView.width, loc[1] + hostView.height)
        val bitmap = Bitmap.createBitmap(hostView.width, hostView.height, Bitmap.Config.ARGB_8888)

        PixelCopy.request(window, rect, bitmap, { copyResult ->
            if (copyResult == PixelCopy.SUCCESS) {
                try {
                    val cacheDir = File(ctx.cacheDir, "shared_images").apply { mkdirs() }
                    val outFile = File(cacheDir, "streak_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", outFile)

                    ctx.grantUriPermission(targetPackageName ?: "", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)

                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (!targetPackageName.isNullOrEmpty()) setPackage(targetPackageName)
                    }

                    activity.startActivity(
                        Intent.createChooser(share, "Share your streak")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )

                } catch (e: Exception) {
                    Toast.makeText(ctx, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    Log.e("ShareDebug", "Error in shareStreakAsImage", e)
                }
            } else {
                Toast.makeText(ctx, "Snapshot failed (code $copyResult)", Toast.LENGTH_LONG).show()
            }
        }, Handler(Looper.getMainLooper()))
    }

}
