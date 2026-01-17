package com.bts.app.utils

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.bts.app.R

/**
 * Merkezi loading state yönetim sınıfı
 * Tüm data işlemlerinde kullanılır
 */
object LoadingManager {

    private var loadingDialog: Dialog? = null
    private val fragmentLoadingStates = mutableMapOf<String, Boolean>()

    /**
     * Loading dialog göster
     */
    fun showLoading(context: Context?, message: String = "Yükleniyor...") {
        if (context == null) return

        try {
            // Mevcut dialog varsa kapat
            dismissLoading()

            // Yeni dialog oluştur
            loadingDialog = Dialog(context).apply {
                setContentView(R.layout.dialog_loading)
                setCancelable(false)
                window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

                // Mesajı ayarla
                findViewById<TextView>(R.id.tv_loading_message)?.text = message

                show()
            }
        } catch (e: Exception) {
            ErrorHandler.logWarning("LoadingManager", "Failed to show loading dialog: ${e.message}")
        }
    }

    /**
     * Loading dialog kapat
     */
    fun dismissLoading() {
        try {
            loadingDialog?.dismiss()
            loadingDialog = null
        } catch (e: Exception) {
            ErrorHandler.logWarning("LoadingManager", "Failed to dismiss loading dialog: ${e.message}")
        }
    }

    /**
     * Loading durumunu kontrol et
     */
    fun isLoading(): Boolean {
        return loadingDialog?.isShowing == true
    }

    /**
     * Fragment için loading state
     */
    fun setFragmentLoading(fragment: Fragment, isLoading: Boolean) {
        val fragmentId = fragment.javaClass.simpleName
        fragmentLoadingStates[fragmentId] = isLoading
    }

    /**
     * Fragment loading durumunu kontrol et
     */
    fun isFragmentLoading(fragment: Fragment): Boolean {
        val fragmentId = fragment.javaClass.simpleName
        return fragmentLoadingStates[fragmentId] == true
    }

    /**
     * Tüm loading state'leri temizle
     */
    fun clearAll() {
        dismissLoading()
        fragmentLoadingStates.clear()
    }

    /**
     * Loading ile işlem çalıştır
     */
    inline fun <T> withLoading(
        context: Context?,
        message: String = "Yükleniyor...",
        crossinline block: () -> T
    ): T? {
        if (context == null) return null

        return try {
            showLoading(context, message)
            val result = block()
            dismissLoading()
            result
        } catch (e: Exception) {
            dismissLoading()
            ErrorHandler.handleException(e, context, "İşlem başarısız", true, true)
            null
        }
    }

    /**
     * Async loading ile işlem çalıştır (coroutine desteği için)
     */
    suspend inline fun <T> withLoadingAsync(
        context: Context?,
        message: String = "Yükleniyor...",
        crossinline block: suspend () -> T
    ): T? {
        if (context == null) return null

        return try {
            showLoading(context, message)
            val result = block()
            dismissLoading()
            result
        } catch (e: Exception) {
            dismissLoading()
            ErrorHandler.handleException(e, context, "İşlem başarısız", true, true)
            null
        }
    }

    /**
     * Progress bar visibility helper
     */
    fun showProgressBar(progressBar: ProgressBar?) {
        progressBar?.visibility = View.VISIBLE
    }

    fun hideProgressBar(progressBar: ProgressBar?) {
        progressBar?.visibility = View.GONE
    }

    /**
     * Multiple views için loading state
     */
    fun setViewsEnabled(enabled: Boolean, vararg views: View) {
        views.forEach { view ->
            view.isEnabled = enabled
            view.alpha = if (enabled) 1.0f else 0.5f
        }
    }

    /**
     * ViewGroup içindeki tüm child'ları enable/disable et
     */
    fun setViewGroupEnabled(viewGroup: ViewGroup?, enabled: Boolean) {
        if (viewGroup == null) return

        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)
            child.isEnabled = enabled

            if (child is ViewGroup) {
                setViewGroupEnabled(child, enabled)
            }
        }
    }

    /**
     * Fragment extension - loading state yönetimi
     */
    fun Fragment.showFragmentLoading(message: String = "Yükleniyor...") {
        if (isAdded && !isDetached && !isRemoving && context != null) {
            showLoading(requireContext(), message)
            setFragmentLoading(this, true)
        }
    }

    fun Fragment.hideFragmentLoading() {
        dismissLoading()
        setFragmentLoading(this, false)
    }

    /**
     * Safe loading wrapper for fragments
     */
    inline fun <T> Fragment.withFragmentLoading(
        message: String = "Yükleniyor...",
        crossinline block: () -> T
    ): T? {
        if (!isAdded || isDetached || isRemoving || context == null) return null

        return withLoading(requireContext(), message, block)
    }
}

/**
 * Extension functions for easier usage
 */
fun Context.showLoading(message: String = "Yükleniyor...") {
    LoadingManager.showLoading(this, message)
}

fun Context.hideLoading() {
    LoadingManager.dismissLoading()
}

fun Fragment.showLoading(message: String = "Yükleniyor...") {
    LoadingManager.showLoading(requireContext(), message)
}

fun Fragment.hideLoading() {
    LoadingManager.dismissLoading()
}
