package com.opennotes.widget

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.style.BackgroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.wrapContentHeight
import androidx.glance.unit.ColorProvider
import com.opennotes.R
import com.opennotes.notes.presentation.addEditNote.components.markdown.buildAnnotatedMarkdownString

private val markdownLink = Regex("""\[([^\[\]\n]+)]\(([^\s()]+)\)""")

@Composable
internal fun WidgetInlineMarkdown(
    markdown: String,
    color: ColorProvider,
    fontSize: TextUnit,
    modifier: GlanceModifier = GlanceModifier,
    bold: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) {
    val context = LocalContext.current
    val views = RemoteViews(context.packageName, R.layout.widget_markdown_text).apply {
        setTextViewText(R.id.widget_markdown_text, widgetMarkdownSpans(markdown, bold))
        setTextViewTextSize(R.id.widget_markdown_text, TypedValue.COMPLEX_UNIT_SP, fontSize.value)
        setTextColor(R.id.widget_markdown_text, color.getColor(context).toArgb())
        setInt(R.id.widget_markdown_text, "setMaxLines", maxLines)
    }
    // Give the title and each list row only the height their text needs.
    AndroidRemoteViews(views, modifier = modifier.wrapContentHeight())
}

// Standard Android spans survive parceling to the launcher. Keep note taps on the widget action.
private fun widgetMarkdownSpans(markdown: String, bold: Boolean): CharSequence {
    val result = SpannableStringBuilder()
    var offset = 0
    if (markdown.length <= 5000) {
        for (link in markdownLink.findAll(markdown)) {
            result.appendMarkdown(markdown.substring(offset, link.range.first))
            val start = result.length
            result.appendMarkdown(link.groupValues[1])
            result.setSpan(UnderlineSpan(), start, result.length, SPAN_EXCLUSIVE_EXCLUSIVE)
            offset = link.range.last + 1
        }
    }
    result.appendMarkdown(markdown.substring(offset))
    if (bold && result.isNotEmpty()) {
        result.setSpan(StyleSpan(Typeface.BOLD), 0, result.length, SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    return result
}

private fun SpannableStringBuilder.appendMarkdown(markdown: String) {
    val parsed = buildAnnotatedMarkdownString(markdown)
    val offset = length
    append(parsed.text)
    for ((style, start, end) in parsed.spanStyles) {
        val spans = listOfNotNull(
            StyleSpan(Typeface.BOLD).takeIf { style.fontWeight == FontWeight.Bold },
            StyleSpan(Typeface.ITALIC).takeIf { style.fontStyle == FontStyle.Italic },
            TypefaceSpan("monospace").takeIf { style.fontFamily == FontFamily.Monospace },
            UnderlineSpan().takeIf { style.textDecoration == TextDecoration.Underline },
            StrikethroughSpan().takeIf { style.textDecoration == TextDecoration.LineThrough },
            style.background.takeUnless { it == Color.Unspecified }?.let { BackgroundColorSpan(it.toArgb()) },
        )
        for (span in spans) {
            setSpan(span, offset + start, offset + end, SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}
