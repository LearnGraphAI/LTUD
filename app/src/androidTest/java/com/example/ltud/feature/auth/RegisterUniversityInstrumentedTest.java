package com.example.ltud.feature.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.widget.AutoCompleteTextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.ltud.R;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class RegisterUniversityInstrumentedTest {
    @Test
    public void selectedUniversityFollowsAppLanguageAfterRecreation() {
        try (ActivityScenario<RegisterActivity> scenario =
                     ActivityScenario.launch(RegisterActivity.class)) {
            LocaleListCompat original = AppCompatDelegate.getApplicationLocales();
            try {
                setLocales(LocaleListCompat.forLanguageTags("vi"));
                scenario.recreate();
                String[] selectedLabel = new String[1];
                scenario.onActivity(activity -> {
                    AutoCompleteTextView field = activity.findViewById(R.id.actvRegisterUniversity);
                    assertEquals(347, field.getAdapter().getCount());
                    selectedLabel[0] = field.getAdapter().getItem(0).toString();
                    assertTrue(selectedLabel[0].contains("BÁCH KHOA"));
                    field.setText(selectedLabel[0], false);
                });

                setLocales(LocaleListCompat.forLanguageTags("en"));
                scenario.recreate();
                scenario.onActivity(activity -> {
                    AutoCompleteTextView field = activity.findViewById(R.id.actvRegisterUniversity);
                    String english = field.getAdapter().getItem(0).toString();
                    assertNotEquals(selectedLabel[0], english);
                    assertEquals(english, field.getText().toString());
                });
            } finally {
                setLocales(original);
            }
        }
    }

    private static void setLocales(LocaleListCompat locales) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(
                () -> AppCompatDelegate.setApplicationLocales(locales));
    }
}
