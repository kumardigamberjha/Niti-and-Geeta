package com.nitigeeta.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.view.ViewGroup
import android.webkit.*
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * Keeps the page alive when Android recreates the activity. Changing the wallpaper
 * triggers a system re-theme that always recreates it, which would reset the Studio.
 */
class PageHolder : ViewModel() {
    var webView: WebView? = null
    var filePathCallback: ValueCallback<Array<Uri>>? = null

    override fun onCleared() {
        webView?.destroy()
        webView = null
    }
}

class MainActivity : AppCompatActivity() {

    private lateinit var holder: PageHolder
    private lateinit var webView: WebView

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = holder.filePathCallback ?: return@registerForActivityResult
        holder.filePathCallback = null
        if (result.resultCode != Activity.RESULT_OK || result.data == null) {
            callback.onReceiveValue(null)
            return@registerForActivityResult
        }
        val data = result.data!!
        val uris = mutableListOf<Uri>()
        data.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { uris.add(it) }
            }
        } ?: data.data?.let { uris.add(it) }
        callback.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        holder = ViewModelProvider(this)[PageHolder::class.java]
        val existing = holder.webView
        webView = existing ?: WebView(MutableContextWrapper(this)).also { holder.webView = it }
        (webView.context as MutableContextWrapper).baseContext = this
        (webView.parent as? ViewGroup)?.removeView(webView)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            databaseEnabled = true
            cacheMode = WebSettings.LOAD_NO_CACHE
            blockNetworkLoads = true // Strictly 100% offline
        }

        webView.addJavascriptInterface(AndroidBridge(applicationContext), "AndroidBridge")

        // Intercept data:image/png downloads from canvas.toDataURL() and save directly to Gallery
        webView.setDownloadListener { url, _, _, _, _ ->
            if (url.startsWith("data:image/png;base64,")) {
                AndroidBridge(applicationContext).saveWallpaper(url, "niti-geeta-${System.currentTimeMillis()}.png")
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                holder.filePathCallback?.onReceiveValue(null)
                holder.filePathCallback = filePathCallback
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
                fileChooserLauncher.launch(intent)
                return true
            }
        }

        webView.webViewClient = WebViewClient()
        if (existing == null) webView.loadUrl("file:///android_asset/index.html")

        // Back closes an open dialog, then returns to Today, then leaves the app
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                webView.evaluateJavascript("!!(window.ngHandleBack && window.ngHandleBack())") { handled ->
                    if (handled != "true") finish()
                }
            }
        })
    }

    override fun onDestroy() {
        // Release this activity but keep the page; PageHolder destroys it when the app really closes
        (webView.parent as? ViewGroup)?.removeView(webView)
        (webView.context as MutableContextWrapper).baseContext = applicationContext
        super.onDestroy()
    }
}

/** Called from the page. Uses the application context so it never outlives an activity. */
class AndroidBridge(private val context: Context) {

    @JavascriptInterface
    fun saveWallpaper(dataUrl: String, filename: String) {
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NitiAndGeeta")
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Gallery is unavailable")
            val out = resolver.openOutputStream(uri) ?: error("Gallery is unavailable")
            out.use { it.write(decode(dataUrl)) }
            toast("Wallpaper saved to Pictures/NitiAndGeeta")
        } catch (e: Exception) {
            toast("Save failed: ${e.message}")
        }
    }

    @JavascriptInterface
    fun setAsWallpaper(dataUrl: String) {
        try {
            val bytes = decode(dataUrl)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            WallpaperManager.getInstance(context).setBitmap(bitmap)
            toast("Wallpaper applied!")
        } catch (e: Exception) {
            toast("Could not set wallpaper: ${e.message}")
        }
    }

    private fun decode(dataUrl: String): ByteArray =
        Base64.decode(dataUrl.substringAfter("base64,"), Base64.DEFAULT)

    private fun toast(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
}
