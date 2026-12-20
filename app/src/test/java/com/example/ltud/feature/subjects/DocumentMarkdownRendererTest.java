package com.example.ltud.feature.subjects;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class DocumentMarkdownRendererTest {
    @Test public void normalizesExtractedInlineAndDisplayMath() {
        assertEquals("Let $$u=g(x)$$ and $$du=g'(x)\\,dx$$.",
                DocumentMarkdownRenderer.normalizeMath("Let $u=g(x)$ and $du=g'(x)\\,dx$."));
        assertEquals("\n$$\n\\int f(x)\\,dx\n$$\n",
                DocumentMarkdownRenderer.normalizeMath("$$\\int f(x)\\,dx$$"));
    }

    @Test public void leavesExistingMathAndCodeIntact() {
        String fence = Character.toString((char) 96);
        String code = "Run " + fence + "echo $x$" + fence + ".\n"
                + fence.repeat(3) + "sh\n"
                + "echo $y$\n"
                + fence.repeat(3) + "\n"
                + "$$\n\\text{Cost is $2$}\n$$\n"
                + "Already normalized: $$z$$.";
        assertEquals(code, DocumentMarkdownRenderer.normalizeMath(code));
    }
}
