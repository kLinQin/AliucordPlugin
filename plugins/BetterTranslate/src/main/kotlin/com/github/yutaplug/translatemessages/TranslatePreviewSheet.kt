package com.github.yutaplug.translatemessages

import android.content.res.ColorStateList
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.aliucord.Constants
import com.aliucord.utils.DimenUtils
import com.aliucord.views.Button
import com.aliucord.views.DangerButton
import com.aliucord.widgets.BottomSheet
import com.lytefast.flexinput.R

class TranslatePreviewSheet(
    private val original: String,
    private val translated: String,
    private val targetLanguage: String,
    private val onSend: (String) -> Unit,
) : BottomSheet() {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setPadding(20)
        val ctx = requireContext()

        val scroll = ScrollView(ctx)
        val list = LinearLayout(ctx)
        list.orientation = LinearLayout.VERTICAL
        scroll.addView(list)

        val title = TextView(ctx, null, 0, R.i.UiKit_Settings_Item_Header)
        title.text = "Translation preview"
        title.setTextColor(themedTextColor(ctx))
        title.setTypeface(ResourcesCompat.getFont(ctx, Constants.Fonts.whitney_semibold))
        list.addView(title)

        val originalLabel = TextView(ctx)
        originalLabel.text = "Original"
        originalLabel.setTextSize(14f)
        originalLabel.setTextColor(themedTextColor(ctx))
        originalLabel.setTypeface(ResourcesCompat.getFont(ctx, Constants.Fonts.whitney_medium))
        list.addView(originalLabel)

        val originalView = TextView(ctx)
        originalView.text = original
        originalView.setTextColor(themedColor(ctx, "colorMuted"))
        originalView.setTextIsSelectable(true)
        originalView.setPadding(0, DimenUtils.dpToPx(2), 0, DimenUtils.dpToPx(8))
        list.addView(originalView)

        val editLabel = TextView(ctx)
        editLabel.text = "Translated (${Languages.name(targetLanguage)})"
        editLabel.setTextSize(14f)
        editLabel.setTextColor(themedTextColor(ctx))
        editLabel.setTypeface(ResourcesCompat.getFont(ctx, Constants.Fonts.whitney_medium))
        list.addView(editLabel)

        val input = EditText(ctx)
        input.setText(translated)
        input.setSingleLine(false)
        input.setMinLines(2)
        input.setTypeface(ResourcesCompat.getFont(ctx, Constants.Fonts.whitney_medium))
        input.setTextColor(themedTextColor(ctx))
        input.setBackgroundTintList(ColorStateList.valueOf(themedColor(ctx, "colorMuted")))
        val pad = DimenUtils.dpToPx(8)
        input.setPadding(pad, pad, pad, pad)
        list.addView(input, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val send = Button(ctx)
        send.text = "Send"
        send.setOnClickListener {
            val finalText = input.text.toString().trim()
            if (finalText.isNotEmpty()) onSend(finalText)
            dismiss()
        }
        val sendLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        sendLp.topMargin = DimenUtils.dpToPx(12)
        send.layoutParams = sendLp
        list.addView(send)

        val cancel = DangerButton(ctx)
        cancel.text = "Cancel"
        cancel.setOnClickListener { dismiss() }
        val cancelLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        cancelLp.topMargin = DimenUtils.dpToPx(8)
        cancel.layoutParams = cancelLp
        list.addView(cancel)

        addView(scroll)
    }

    private fun themedColor(ctx: android.content.Context, attr: String): Int {
        val tValue = TypedValue()
        val id = com.aliucord.Utils.getResId(attr, "attr")
        return if (id != 0 && ctx.theme.resolveAttribute(id, tValue, true)) tValue.data
        else ((themedTextColor(ctx) and 0x00FFFFFF) or 0x80000000.toInt())
    }

    private fun themedTextColor(ctx: android.content.Context): Int {
        val tValue = TypedValue()
        val attr = com.aliucord.Utils.getResId("colorTextNormal", "attr")
        return if (attr != 0 && ctx.theme.resolveAttribute(attr, tValue, true)) tValue.data
        else ctx.resources.getColor(android.R.color.white)
    }
}
