package com.bts.app.utils

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.bts.app.R
import com.google.android.material.button.MaterialButton

/**
 * Empty state yönetim helper sınıfı
 * Boş liste ve ekranlar için kullanılır
 */
object EmptyStateManager {

    /**
     * Empty state türleri
     */
    enum class EmptyStateType(
        val icon: String,
        val title: String,
        val description: String
    ) {
        NO_INCOME("💰", "Gelir Kaydı Yok", "Bu ay henüz gelir eklenmemiş"),
        NO_EXPENSE("💸", "Gider Kaydı Yok", "Bu ay henüz gider eklenmemiş"),
        NO_CARDS("💳", "Kredi Kartı Yok", "Henüz kredi kartı eklenmemiş"),
        NO_DEBTS("📋", "Borç Kaydı Yok", "Henüz borç kaydı eklenmemiş"),
        NO_CATEGORIES("📂", "Kategori Yok", "Gelir veya gider kategorisi eklenmemiş"),
        NO_TRANSACTIONS("📊", "İşlem Yok", "Bu kategoride henüz işlem yok"),
        NO_BUDGET("🎯", "Bütçe Yok", "Henüz bütçe tanımlanmamış"),
        NO_RECURRING("🔄", "Tekrarlayan İşlem Yok", "Otomatik ödeme veya gelir tanımlanmamış"),
        NO_PAYMENTS("💵", "Ödeme Yok", "Bu ay ödeme kaydı bulunmuyor"),
        NO_SEARCH_RESULTS("🔍", "Sonuç Bulunamadı", "Aramanızla eşleşen kayıt yok"),
        NO_DATA("📭", "Veri Yok", "Henüz kayıt bulunmuyor"),
        NO_GOLD("🥇", "Altın Fiyatı Yok", "Altın fiyatları henüz yüklenmemiş"),
        NO_CURRENCY("💱", "Döviz Kuru Yok", "Döviz kurları henüz yüklenmemiş"),
        NO_UPCOMING("📅", "Yaklaşan Ödeme Yok", "7 gün içinde ödeme bulunmuyor")
    }

    /**
     * Empty state view oluştur ve göster
     */
    fun showEmptyState(
        container: ViewGroup,
        type: EmptyStateType,
        actionText: String? = null,
        onActionClick: (() -> Unit)? = null
    ) {
        // Mevcut child'ları temizle
        container.removeAllViews()

        // Empty state layout'u inflate et
        val emptyView = LayoutInflater.from(container.context)
            .inflate(R.layout.view_empty_state, container, false)

        // Icon
        emptyView.findViewById<TextView>(R.id.tv_empty_icon)?.text = type.icon

        // Title
        emptyView.findViewById<TextView>(R.id.tv_empty_title)?.text = type.title

        // Description
        emptyView.findViewById<TextView>(R.id.tv_empty_description)?.text = type.description

        // Action button
        val btnAction = emptyView.findViewById<MaterialButton>(R.id.btn_empty_action)
        if (actionText != null && onActionClick != null) {
            btnAction?.apply {
                text = actionText
                visibility = View.VISIBLE
                setOnClickListener { onActionClick() }
            }
        } else {
            btnAction?.visibility = View.GONE
        }

        container.addView(emptyView)
        container.visibility = View.VISIBLE
    }

    /**
     * Custom empty state göster
     */
    fun showCustomEmptyState(
        container: ViewGroup,
        icon: String,
        title: String,
        description: String,
        actionText: String? = null,
        onActionClick: (() -> Unit)? = null
    ) {
        container.removeAllViews()

        val emptyView = LayoutInflater.from(container.context)
            .inflate(R.layout.view_empty_state, container, false)

        emptyView.findViewById<TextView>(R.id.tv_empty_icon)?.text = icon
        emptyView.findViewById<TextView>(R.id.tv_empty_title)?.text = title
        emptyView.findViewById<TextView>(R.id.tv_empty_description)?.text = description

        val btnAction = emptyView.findViewById<MaterialButton>(R.id.btn_empty_action)
        if (actionText != null && onActionClick != null) {
            btnAction?.apply {
                text = actionText
                visibility = View.VISIBLE
                setOnClickListener { onActionClick() }
            }
        } else {
            btnAction?.visibility = View.GONE
        }

        container.addView(emptyView)
        container.visibility = View.VISIBLE
    }

    /**
     * Empty state'i gizle, container'ı temizle
     */
    fun hideEmptyState(container: ViewGroup) {
        container.removeAllViews()
        container.visibility = View.GONE
    }

    /**
     * Liste boş mu kontrol et ve empty state göster/gizle
     */
    fun <T> handleListEmptyState(
        list: List<T>,
        emptyContainer: ViewGroup,
        contentView: View,
        type: EmptyStateType,
        actionText: String? = null,
        onActionClick: (() -> Unit)? = null
    ) {
        if (list.isEmpty()) {
            // Liste boş - empty state göster
            showEmptyState(emptyContainer, type, actionText, onActionClick)
            contentView.visibility = View.GONE
        } else {
            // Liste dolu - empty state gizle
            hideEmptyState(emptyContainer)
            contentView.visibility = View.VISIBLE
        }
    }

    /**
     * Inline empty state (küçük mesaj)
     */
    fun createInlineEmptyView(context: Context, message: String): TextView {
        return TextView(context).apply {
            text = message
            textSize = 14f
            setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.text_secondary))
            gravity = android.view.Gravity.CENTER
            setPadding(32, 48, 32, 48)
        }
    }

    /**
     * Extension function - ViewGroup için empty state
     */
    fun ViewGroup.showEmpty(
        type: EmptyStateType,
        actionText: String? = null,
        onActionClick: (() -> Unit)? = null
    ) {
        showEmptyState(this, type, actionText, onActionClick)
    }

    fun ViewGroup.hideEmpty() {
        hideEmptyState(this)
    }

    /**
     * Extension function - List için empty state check
     */
    fun <T> List<T>.handleEmptyState(
        emptyContainer: ViewGroup,
        contentView: View,
        type: EmptyStateType,
        actionText: String? = null,
        onActionClick: (() -> Unit)? = null
    ) {
        handleListEmptyState(this, emptyContainer, contentView, type, actionText, onActionClick)
    }
}
