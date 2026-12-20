package com.example.ltud;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.core.ui.TextSpanHelper;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class SharedInfrastructureTest {
    @Test
    public void onboardingCompletedPersistsAcrossInstances() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences preferences = context.getSharedPreferences("learngraph_entry", Context.MODE_PRIVATE);
        boolean hadOnboarding = preferences.contains("onboarding_completed");
        boolean oldOnboarding = preferences.getBoolean("onboarding_completed", false);
        try {
            preferences.edit().remove("onboarding_completed").commit();
            assertFalse(new AppPreferences(context).isOnboardingCompleted());
            new AppPreferences(context).completeOnboarding();
            assertTrue(new AppPreferences(context).isOnboardingCompleted());
        } finally {
            SharedPreferences.Editor restore = preferences.edit();
            if (hadOnboarding) restore.putBoolean("onboarding_completed", oldOnboarding);
            else restore.remove("onboarding_completed");
            restore.commit();
        }
    }

    @Test
    public void systemBarPaddingIsBasedOnOriginalPaddingOnRepeatedDispatch() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            View view = new View(context);
            view.setPadding(3, 5, 7, 11);
            SystemBarInsets.applyToPadding(view);
            WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                    .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(2, 4, 6, 8))
                    .build();
            ViewCompat.dispatchApplyWindowInsets(view, insets);
            ViewCompat.dispatchApplyWindowInsets(view, insets);
            assertEquals(5, view.getPaddingLeft());
            assertEquals(9, view.getPaddingTop());
            assertEquals(13, view.getPaddingRight());
            assertEquals(19, view.getPaddingBottom());
        });
    }

    @Test
    public void directionalSystemBarInsetsPreserveUnselectedEdgesAndMargins() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                    .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(2, 4, 6, 8))
                    .build();

            View topBar = new View(context);
            topBar.setPadding(10, 10, 10, 10);
            SystemBarInsets.applyTopBarPadding(topBar);
            ViewCompat.dispatchApplyWindowInsets(topBar, insets);
            assertEquals(14, topBar.getPaddingTop());
            assertEquals(10, topBar.getPaddingBottom());

            View bottomBar = new View(context);
            bottomBar.setPadding(10, 10, 10, 10);
            SystemBarInsets.applyBottomBarPadding(bottomBar);
            ViewCompat.dispatchApplyWindowInsets(bottomBar, insets);
            assertEquals(10, bottomBar.getPaddingTop());
            assertEquals(18, bottomBar.getPaddingBottom());

            View floatingControls = new View(context);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(40, 40);
            params.rightMargin = 16;
            params.bottomMargin = 16;
            floatingControls.setLayoutParams(params);
            SystemBarInsets.applyBottomEndMargin(floatingControls);
            ViewCompat.dispatchApplyWindowInsets(floatingControls, insets);
            FrameLayout.LayoutParams updated = (FrameLayout.LayoutParams) floatingControls.getLayoutParams();
            assertEquals(22, updated.rightMargin);
            assertEquals(24, updated.bottomMargin);
        });
    }

    @Test
    public void formValidatorAndTextSpanHelperHandleBoundariesCleanly() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            assertEquals("", FormValidator.getRawText(null));
            assertEquals("", FormValidator.getTrimmedText(null));

            EditText editText = new EditText(context);
            editText.setText("  LearnGraph  ");
            assertEquals("  LearnGraph  ", FormValidator.getRawText(editText));
            assertEquals("LearnGraph", FormValidator.getTrimmedText(editText));

            String full = "Learn with Socratic AI today";
            SpannableString spannable = new SpannableString(full);
            TextSpanHelper.applyBold(spannable, full, "Socratic AI");
            TextSpanHelper.applyBold(spannable, full, "Missing");
            StyleSpan[] spans = spannable.getSpans(0, full.length(), StyleSpan.class);
            assertEquals(1, spans.length);
            assertEquals(11, spannable.getSpanStart(spans[0]));
            assertEquals(22, spannable.getSpanEnd(spans[0]));
        });
    }
}
