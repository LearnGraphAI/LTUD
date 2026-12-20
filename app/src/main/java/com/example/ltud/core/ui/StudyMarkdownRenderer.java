package com.example.ltud.core.ui;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.Spanned;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.ltud.R;

import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.SoftBreakAddsNewLinePlugin;
import io.noties.markwon.core.CorePlugin;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.ext.latex.JLatexMathPlugin;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;

/** Renders study content with local Markdown spans and math drawables. */
public final class StudyMarkdownRenderer {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Pattern FENCE = Pattern.compile("^ {0,3}(`{3,}|~{3,})(.*)$");
    private static final Pattern DISPLAY = Pattern.compile("^ {0,3}\\$\\$\\s*(.+?)\\s*\\$\\$[ \\t]*$");
    private static final Pattern INLINE = Pattern.compile(
            "(?<!`)(`+)(?!`).*?(?<!`)\\1(?!`)"
                    + "|(?<![\\\\$])\\$(?![\\s$])((?:\\\\.|[^$\\\\])+?)(?<![\\s\\\\$])"
                    + "\\$(?![\\p{L}\\p{N}$])"
                    + "|(?<![\\\\$])\\$\\$(?:\\\\.|[^$\\\\])+?\\$\\$"
                    + "|(?<!\\\\)\\\\\\(((?:\\\\.|[^\\\\])+?)\\\\\\)"
                    + "|(?<!\\\\)\\\\\\[((?:\\\\.|[^\\\\])+?)\\\\\\]");

    private StudyMarkdownRenderer() {}

    public static void render(@NonNull TextView view, @Nullable String markdown) {
        if (markdown == null || markdown.isEmpty()) {
            setPlainText(view, markdown);
            return;
        }
        Object request = new Object();
        view.setTag(R.id.study_markdown_request, request);
        view.setText(null);
        WeakReference<TextView> target = new WeakReference<>(view);
        Context context = view.getContext().getApplicationContext();
        int ink = view.getCurrentTextColor();
        int accent = ContextCompat.getColor(view.getContext(), R.color.lg_primary_accent);
        int codeSurface = ContextCompat.getColor(view.getContext(), R.color.lg_surface_pill);
        float textSize = view.getTextSize();
        Handler mainThread = new Handler(Looper.getMainLooper());
        WORKER.execute(() -> {
            try {
                Markwon renderer = createRenderer(context, ink, accent, codeSurface, textSize);
                Spanned styled = renderer.toMarkdown(normalizeMath(markdown));
                mainThread.post(() -> {
                    TextView current = target.get();
                    if (current != null && current.getTag(R.id.study_markdown_request) == request) {
                        renderer.setParsedMarkdown(current, styled);
                    }
                });
            } catch (RuntimeException invalidMarkup) {
                mainThread.post(() -> {
                    TextView current = target.get();
                    if (current != null && current.getTag(R.id.study_markdown_request) == request) {
                        current.setText(markdown);
                    }
                });
            }
        });
    }

    /** Replaces the content and invalidates any render still queued for this view. */
    public static void setPlainText(@NonNull TextView view, @Nullable CharSequence text) {
        view.setTag(R.id.study_markdown_request, null);
        view.setText(text);
    }

    private static Markwon createRenderer(Context context, int ink, int accent, int codeSurface,
                                          float textSize) {
        return Markwon.builderNoCore(context)
                .usePlugin(CorePlugin.create().hasExplicitMovementMethod(true))
                .usePlugin(SoftBreakAddsNewLinePlugin.create())
                .usePlugin(MarkwonInlineParserPlugin.create())
                .usePlugin(JLatexMathPlugin.create(textSize, builder -> {
                    builder.inlinesEnabled(true);
                    builder.executorService(WORKER);
                    builder.theme().textColor(ink).blockFitCanvas(true);
                }))
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                        builder.linkColor(accent).listItemColor(accent)
                                .codeTextColor(ink).codeBlockTextColor(ink)
                                .codeBackgroundColor(codeSurface).codeBlockBackgroundColor(codeSurface)
                                .headingBreakColor(codeSurface)
                                .headingTextSizeMultipliers(new float[]{1.55F, 1.3F, 1.15F, 1.05F, 1F, 1F});
                    }

                    @Override public void configureConfiguration(@NonNull MarkwonConfiguration.Builder builder) {
                        // Study content is untrusted. Link text is displayed without opening URLs.
                        builder.linkResolver((widget, link) -> {});
                    }
                })
                .build();
    }

    /** Markwon uses double dollars for inline math and separate fences for display math. */
    static String normalizeMath(String markdown) {
        String[] lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        String fence = "";
        boolean mathBlock = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (mathBlock) {
                if (trimmed.equals("$$")) mathBlock = false;
                continue;
            }
            Matcher marker = FENCE.matcher(line);
            if (!fence.isEmpty()) {
                if (marker.matches() && marker.group(1).startsWith(fence)
                        && marker.group(2).trim().isEmpty()) fence = "";
                continue;
            }
            if (marker.matches()) {
                fence = marker.group(1);
                continue;
            }
            if (line.startsWith("    ") || line.startsWith("\t")) continue;
            if (trimmed.equals("$$")) {
                mathBlock = true;
                continue;
            }
            if (trimmed.equals("\\[")) {
                int end = i + 1;
                while (end < lines.length) {
                    String candidate = lines[end].trim();
                    if (candidate.equals("\\]") || candidate.equals("\\[") || candidate.equals("$$")
                            || FENCE.matcher(lines[end]).matches()) break;
                    end++;
                }
                if (end < lines.length && end > i + 1 && lines[end].trim().equals("\\]")) {
                    lines[i] = "\n$$";
                    lines[end] = "$$\n";
                    i = end;
                    continue;
                }
            }
            Matcher display = DISPLAY.matcher(line);
            if (display.matches()) {
                lines[i] = "\n$$\n" + display.group(1) + "\n$$\n";
                continue;
            }
            Matcher inline = INLINE.matcher(line);
            StringBuffer converted = new StringBuffer();
            while (inline.find()) {
                String dollarMath = inline.group(2);
                String parenthesized = inline.group(3);
                String bracketed = inline.group(4);
                String replacement = inline.group();
                if (dollarMath != null) replacement = "$$" + dollarMath + "$$";
                if (parenthesized != null && !parenthesized.trim().isEmpty()) {
                    replacement = "$$" + parenthesized.trim() + "$$";
                }
                if (bracketed != null && !bracketed.trim().isEmpty()) {
                    replacement = "\n$$\n" + bracketed.trim() + "\n$$\n";
                }
                inline.appendReplacement(converted, Matcher.quoteReplacement(replacement));
            }
            lines[i] = inline.appendTail(converted).toString();
        }
        return String.join("\n", lines);
    }
}
