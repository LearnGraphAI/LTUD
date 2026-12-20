package com.example.ltud;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.ltud.feature.welcome.WelcomeActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class WelcomeActivityTest {
    @Test
    public void nextShowsFinalStepWithLanguageSwitch() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences preferences =
                context.getSharedPreferences("learngraph_entry", Context.MODE_PRIVATE);
        boolean hadOnboarding = preferences.contains("onboarding_completed");
        boolean oldOnboarding = preferences.getBoolean("onboarding_completed", false);
        preferences.edit().remove("onboarding_completed").commit();

        Intent intent = new Intent(context, WelcomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        WelcomeActivity activity = (WelcomeActivity) InstrumentationRegistry.getInstrumentation()
                .startActivitySync(intent);
        try {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                activity.findViewById(R.id.btnNext).performClick();
                assertEquals(View.GONE, activity.findViewById(R.id.btnSkip).getVisibility());
                assertEquals(View.VISIBLE, activity.findViewById(R.id.btnSwitchLanguage).getVisibility());
                assertEquals(activity.getString(R.string.welcome_get_started),
                        ((TextView) activity.findViewById(R.id.btnNext)).getText().toString());
            });
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(activity::finish);
            SharedPreferences.Editor restore = preferences.edit();
            if (hadOnboarding) {
                restore.putBoolean("onboarding_completed", oldOnboarding);
            } else {
                restore.remove("onboarding_completed");
            }
            restore.commit();
        }
    }
}
