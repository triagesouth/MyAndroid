package com.myandroid.app.launcher.notifications

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Die "Insel": eine schwarze Pille oben in der Mitte, die bei einer neuen Mitteilung
 * federnd aufklappt (App-Symbol, Name, Text) und nach ein paar Sekunden wieder verschwindet.
 * Funktioniert über anderen Apps – braucht dafür die Erlaubnis "Über anderen Apps anzeigen".
 */
object IslandOverlay {

    private val handler = Handler(Looper.getMainLooper())
    private var current: View? = null

    fun canShow(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun show(context: Context, item: AppNotification) {
        if (!canShow(context)) return
        handler.post { showNow(context.applicationContext, item) }
    }

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()

    private fun showNow(context: Context, item: AppNotification) {
        val wm = context.getSystemService(WindowManager::class.java)
        current?.let { old -> runCatching { wm.removeView(old) } }
        handler.removeCallbacksAndMessages(null)

        val pm = context.packageManager
        val icon = runCatching { pm.getApplicationIcon(item.packageName) }.getOrNull()
        val appName = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(item.packageName, 0)).toString() }.getOrNull()

        // Aufbau: [Symbol] [Titel / Text]
        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = dp(context, 30f).toFloat()
            }
            setPadding(dp(context, 10f), dp(context, 8f), dp(context, 18f), dp(context, 8f))
            elevation = dp(context, 8f).toFloat()
        }
        val iconView = ImageView(context).apply {
            setImageDrawable(icon)
            layoutParams = LinearLayout.LayoutParams(dp(context, 36f), dp(context, 36f))
        }
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 12f), 0, 0, 0)
        }
        val titleView = TextView(context).apply {
            text = item.title.ifBlank { appName.orEmpty() }
            setTextColor(Color.WHITE)
            textSize = 15f
            paint.isFakeBoldText = true
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dp(context, 230f)
        }
        val bodyView = TextView(context).apply {
            text = item.text
            setTextColor(Color.argb(200, 255, 255, 255))
            textSize = 13f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dp(context, 230f)
        }
        texts.addView(titleView)
        texts.addView(bodyView)
        pill.addView(iconView)
        pill.addView(texts)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(context, 10f)
        }

        pill.setOnClickListener {
            NotificationHub.open(item)
            hide(wm, pill)
        }

        runCatching { wm.addView(pill, params) }.onFailure { return }
        current = pill

        // Federnd aufklappen: von einer kleinen Pille zur vollen Größe
        pill.scaleX = 0.35f
        pill.scaleY = 0.6f
        pill.alpha = 0f
        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(pill, View.SCALE_X, 0.35f, 1f),
                ObjectAnimator.ofFloat(pill, View.SCALE_Y, 0.6f, 1f),
                ObjectAnimator.ofFloat(pill, View.ALPHA, 0f, 1f),
            )
            duration = 450
            interpolator = OvershootInterpolator(1.6f)
            start()
        }
        handler.postDelayed({ hide(wm, pill) }, 4500)
    }

    /** Zusammenziehen und verschwinden. */
    private fun hide(wm: WindowManager, view: View) {
        if (current != view) return
        current = null
        view.animate()
            .scaleX(0.35f)
            .scaleY(0.6f)
            .alpha(0f)
            .setDuration(250)
            .withEndAction { runCatching { wm.removeView(view) } }
            .start()
    }
}
