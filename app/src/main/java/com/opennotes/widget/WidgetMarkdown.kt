package com.opennotes.widget

/*
 *
 *  *  Copyright (c) 2026 Dhanush Sugganahalli <dhanush41230@gmail.com>
 *  *
 *  *  This program is free software; you can redistribute it and/or modify it under
 *  *  the terms of the GNU General Public License as published by the Free Software
 *  *  Foundation; either version 3 of the License, or (at your option) any later
 *  *  version.
 *  *
 *  *  This program is distributed in the hope that it will be useful, but WITHOUT ANY
 *  *  WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 *  *  PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *  *
 *  *  You should have received a copy of the GNU General Public License along with
 *  *  this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.text.FontFamily
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.opennotes.R
import com.opennotes.notes.presentation.addEditNote.components.markdown.*
import java.io.File

@Composable
fun WidgetText(
    modifier: GlanceModifier = GlanceModifier,
    markdown: String,
    fontSize: TextUnit = 15.sp,
    color: ColorProvider,
    noteId: Int? = null,
) {
    val lines = markdown.lines()
    MarkdownWidgetContent(
        modifier = modifier,
        content = parseMarkdownElements(markdown),
        lines = lines,
        fontSize = fontSize,
        color = color,
        noteId = noteId,
    )
}

@Composable
fun MarkdownWidgetContent(
    modifier: GlanceModifier,
    content: List<MarkdownElement>,
    lines: List<String>,
    color: ColorProvider,
    fontSize: TextUnit,
    noteId: Int?,
) {
    val context = LocalContext.current
    if (content.isEmpty()) {
        Text(
            text = context.getString(R.string.widget_no_content),
            style = TextStyle(color = color, fontSize = fontSize),
        )
        return
    }

    LazyColumn(
        modifier = modifier,
    ) {
        items(content.size) { index ->
            WidgetMarkdownElement(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                index = index,
                color = color,
                content = content,
                fontSize = fontSize,
                lines = lines,
                noteId = noteId,
            )
        }
    }
}

@Composable
fun WidgetMarkdownElement(
    modifier: GlanceModifier,
    lines: List<String>,
    content: List<MarkdownElement>,
    index: Int,
    color: ColorProvider,
    fontSize: TextUnit,
    noteId: Int?,
) {
    val element = content[index]
    val context = LocalContext.current

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        when (element) {
            is Heading -> {
                WidgetInlineMarkdown(
                    markdown = element.text,
                    fontSize = if (element.level in 1..6) (24 - 2 * element.level).sp else fontSize,
                    color = color,
                    bold = true,
                )
            }
            is ImageInsertion -> {
                val file = File(context.filesDir, element.photoUri)
                if (file.exists()) {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@Row
                    val maxFileSize = 15552000
                    if (bitmap.byteCount < maxFileSize) {
                        Image(
                            provider = ImageProvider(bitmap),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier =
                                GlanceModifier
                                    .padding(6.dp)
                                    .wrapContentHeight(),
                        )
                    } else {
                        Text(
                            text = "Unsupported image size",
                            style =
                                TextStyle(
                                    fontSize = fontSize,
                                    color = GlanceTheme.colors.error,
                                ),
                        )
                    }
                }
            }
            is NormalText -> {
                if (element.text.isNotBlank()) {
                    WidgetInlineMarkdown(element.text, color, fontSize)
                }
            }
            is CheckboxItem -> {
                MarkdownWidgetCheck(
                    content = {
                        WidgetInlineMarkdown(
                            markdown = element.text,
                            color = color,
                            fontSize = fontSize,
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight().padding(start = 4.dp),
                        )
                    },
                    checked = element.checked,
                    onCheckedChange = noteId?.let { id ->
                        actionRunCallback<ToggleNoteCheckboxAction>(
                            actionParametersOf(
                                ToggleNoteCheckboxAction.NoteId to id,
                                ToggleNoteCheckboxAction.LineIndex to element.index,
                                ToggleNoteCheckboxAction.ExpectedLine to lines[element.index],
                                ToggleNoteCheckboxAction.Checked to !element.checked,
                            ),
                        )
                    },
                )
            }
            is ListItem -> {
                val prefix = if (element.isNumbered && element.number != null) "${element.number}. " else "• "
                WidgetInlineMarkdown(prefix + element.text, color, fontSize)
            }
            is Quote -> {
                Row(
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Box(
                        modifier =
                            GlanceModifier
                                .height(22.dp)
                                .width(4.dp)
                                .background(color),
                    ) {}
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    WidgetInlineMarkdown(
                        markdown = element.text,
                        color = color,
                        fontSize = fontSize,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
            is CodeBlock -> {
                if (element.isEnded) {
                    MarkdownWidgetCodeBlock(color = GlanceTheme.colors.surfaceVariant) {
                        Text(
                            text = element.code.dropLast(1),
                            style =
                                TextStyle(
                                    fontSize = fontSize,
                                    fontFamily = FontFamily.Monospace,
                                    color = color,
                                ),
                        )
                    }
                } else {
                    Text(
                        text = element.firstLine,
                        style =
                            TextStyle(
                                fontSize = fontSize,
                                color = color,
                            ),
                    )
                }
            }
            is Link -> {
                WidgetInlineMarkdown(element.fullText, color, fontSize)
            }
            is HorizontalRule -> {
                Box(
                    modifier =
                        GlanceModifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(color),
                ) {}
            }
        }
    }
}

@Composable
fun MarkdownWidgetCheck(
    content: @Composable RowScope.() -> Unit,
    checked: Boolean,
    onCheckedChange: Action? = null,
) {
    Row(
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        CheckBox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = GlanceModifier.padding(end = 4.dp),
        )
        content()
    }
}

@Composable
fun MarkdownWidgetCodeBlock(
    color: ColorProvider,
    text: @Composable () -> Unit,
) {
    Box(
        modifier = GlanceModifier.padding(top = 6.dp),
    ) {
        Box(
            modifier =
                GlanceModifier
                    .padding(6.dp)
                    .cornerRadius(6.dp)
                    .background(color)
                    .fillMaxWidth(),
        ) {
            text()
        }
    }
}
