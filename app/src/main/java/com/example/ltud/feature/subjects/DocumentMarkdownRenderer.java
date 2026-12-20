package com.example.ltud.feature.subjects;

import android.os.Handler;
import android.os.Looper;
import android.text.Spanned;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.ltud.R;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.ext.latex.JLatexMathPlugin;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;

/** Renders extracted study notes with local Markdown spans and math drawables. */
final class DocumentMarkdownRenderer {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Pattern FENCE = Pattern.compile("^ {0,3}(`{3,}|~{3,})(.*)$");
    private static final Pattern DISPLAY = Pattern.compile("^ {0,3}\\$\\$\\s*(.+?)\\s*\\$\\$[ \\t]*$");
    private static final Pattern INLINE = Pattern.compile(
            "(?<!`)(`+)(?!`).*?(?<!`)\\1(?!`)"
                    + "|(?<![\\\\$])\\$(?![\\s$])((?:\\\\.|[^$\\\\])+?)(?<![\\s\\\\$])"
                    + "\\$(?![\\p{L}\\p{N}$])");

    private DocumentMarkdownRenderer() {}

    static void render(@NonNull TextView view, @NonNull String markdown) {
        int ink = view.getCurrentTextColor();
        int accent = ContextCompat.getColor(view.getContext(), R.color.lg_primary_accent);
        int codeSurface = ContextCompat.getColor(view.getContext(), R.color.lg_surface_pill);
        float textSize = view.getTextSize();
        Markwon renderer = Markwon.builder(view.getContext().getApplicationContext())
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
                        // Extracted content is untrusted. Only the explicit file action opens an external URL.
                        builder.linkResolver((widget, link) -> {});
                    }
                })
                .build();
        Handler mainThread = new Handler(Looper.getMainLooper());
        WORKER.execute(() -> {
            Spanned styled = renderer.toMarkdown(normalizeMath(markdown));
            mainThread.post(() -> {
                if (view.isAttachedToWindow()) renderer.setParsedMarkdown(view, styled);
            });
        });
    }

    /** OCR uses $...$ and single line $$...$$; Markwon uses double dollars and separate block fences. */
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
            Matcher display = DISPLAY.matcher(line);
            if (display.matches()) {
                lines[i] = "\n$$\n" + display.group(1) + "\n$$\n";
                continue;
            }
            Matcher inline = INLINE.matcher(line);
            StringBuffer converted = new StringBuffer();
            while (inline.find()) {
                String math = inline.group(2);
                String replacement = math == null ? inline.group() : "$$" + math + "$$";
                inline.appendReplacement(converted, Matcher.quoteReplacement(replacement));
            }
            lines[i] = inline.appendTail(converted).toString();
        }
        return String.join("\n", lines);
    }
}
