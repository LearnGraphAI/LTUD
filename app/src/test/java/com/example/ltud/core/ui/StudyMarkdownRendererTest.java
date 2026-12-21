package com.example.ltud.core.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class StudyMarkdownRendererTest {
    @Test public void normalizesExtractedInlineAndDisplayMath() {
        assertEquals("Let $$u=g(x)$$ and $$du=g'(x)\\,dx$$.",
                StudyMarkdownRenderer.normalizeMath("Let $u=g(x)$ and $du=g'(x)\\,dx$."));
        assertEquals("\n$$\n\\int f(x)\\,dx\n$$\n",
                StudyMarkdownRenderer.normalizeMath("$$\\int f(x)\\,dx$$"));
    }

    @Test public void leavesExistingMathAndCodeIntact() {
        String fence = Character.toString((char) 96);
        String code = "Run " + fence + "echo $x$" + fence + ".\n"
                + fence.repeat(3) + "sh\n"
                + "echo $y$\n"
                + fence.repeat(3) + "\n"
                + "$$\n\\text{Cost is $2$}\n$$\n"
                + "Already normalized: $$z$$.";
        assertEquals(code, StudyMarkdownRenderer.normalizeMath(code));
    }

    @Test public void normalizesLatexInlineAndDisplayDelimiters() {
        assertEquals("Use $$\\int_a^b f(x)\\,dx$$ with $$a<b$$.",
                StudyMarkdownRenderer.normalizeMath("Use \\( \\int_a^b f(x)\\,dx \\) with $a<b$."));
        String display = "\n$$\n\\int f(x)\\,dx\n$$\n";
        assertEquals(display, StudyMarkdownRenderer.normalizeMath("\\[\\int f(x)\\,dx\\]"));
        assertEquals(display, StudyMarkdownRenderer.normalizeMath("\\[\n\\int f(x)\\,dx\n\\]"));
    }

    @Test public void leavesLatexDelimitersInCodeOrEscapedTextIntact() {
        String tick = Character.toString((char) 96);
        String fence = tick.repeat(3);
        String text = "Example: " + tick + "\\(x\\) \\[y\\]" + tick + "\n"
                + fence + "\n\\[\nx\n\\]\n" + fence + "\n"
                + "    \\(indented\\)\n"
                + "Escaped \\\\(x\\\\) and unclosed \\(y.\n"
                + "Existing $$\\(x\\)$$ math.";
        assertEquals(text, StudyMarkdownRenderer.normalizeMath(text));
    }

    @Test public void normalizesQuizQuestionAndOptionLatex() {
        assertEquals(
                "Trong hồi quy tuyến tính với phương trình dự đoán $$\\hat{y} = w \\cdot x + b$$, "
                        + "tham số $$w$$ và $$b$$ biểu thị điều gì?",
                StudyMarkdownRenderer.normalizeMath(
                        "Trong hồi quy tuyến tính với phương trình dự đoán "
                                + "\\( \\hat{y} = w \\cdot x + b \\), tham số \\( w \\) và \\( b \\) biểu thị điều gì?"));
        assertEquals(
                "A. $$w$$ là hệ số góc và $$b$$ là hệ số chặn.",
                StudyMarkdownRenderer.normalizeMath(
                        "A. \\( w \\) là hệ số góc và \\( b \\) là hệ số chặn."));
    }
}
