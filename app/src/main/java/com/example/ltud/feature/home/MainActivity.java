package com.example.ltud.feature.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ltud.R;
import com.example.ltud.feature.scanner.SlideScannerActivity;
import com.example.ltud.feature.welcome.WelcomeActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

public class MainActivity extends AppCompatActivity {

    private View rootMain;
    private View topAppBar;
    private View btnSearch;
    private View ivAvatar;
    private View btnViewGraphDetails;
    private View btnStartPath;
    private View cardQuickScan;
    private TextView btnManageSubjects;
    private LinearLayout layoutSubjects;
    private View fabScanSlide;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        initViews();
        applyInsets();
        setupData();
        setupListeners();
    }

    private void initViews() {
        rootMain = findViewById(R.id.main);
        topAppBar = findViewById(R.id.topAppBar);
        btnSearch = findViewById(R.id.btnSearch);
        ivAvatar = findViewById(R.id.ivAvatar);
        btnViewGraphDetails = findViewById(R.id.btnViewGraphDetails);
        btnStartPath = findViewById(R.id.btnStartPath);
        cardQuickScan = findViewById(R.id.cardQuickScan);
        btnManageSubjects = findViewById(R.id.btnManageSubjects);
        layoutSubjects = findViewById(R.id.layoutSubjects);
        fabScanSlide = findViewById(R.id.fabScanSlide);
        bottomNav = findViewById(R.id.bottomNav);
    }

    private void applyInsets() {
        int barLeft = topAppBar.getPaddingLeft();
        int barTop = topAppBar.getPaddingTop();
        int barRight = topAppBar.getPaddingRight();
        int barBottom = topAppBar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(topAppBar, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(barLeft + bars.left, barTop + bars.top, barRight + bars.right, barBottom);
            return windowInsets;
        });
    }

    private void setupData() {
        String[] titles = getResources().getStringArray(R.array.home_subject_titles);
        String[] gpas = getResources().getStringArray(R.array.home_subject_gpas);
        int[] coverages = getResources().getIntArray(R.array.home_subject_coverages);

        int count = Math.min(titles.length, Math.min(gpas.length, coverages.length));
        btnManageSubjects.setText(getString(R.string.home_subjects_manage, count));

        layoutSubjects.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < count; i++) {
            View itemView = inflater.inflate(R.layout.item_home_subject, layoutSubjects, false);
            TextView tvTitle = itemView.findViewById(R.id.tvSubjectTitle);
            TextView tvGpa = itemView.findViewById(R.id.tvSubjectGpa);
            TextView tvPercent = itemView.findViewById(R.id.tvSubjectPercent);
            LinearProgressIndicator progressBar = itemView.findViewById(R.id.progressSubjectCoverage);

            tvTitle.setText(titles[i]);
            tvGpa.setText(getString(R.string.home_subject_gpa_format, gpas[i]));
            tvPercent.setText(getString(R.string.home_subject_percent_format, coverages[i]));
            progressBar.setProgress(coverages[i]);

            itemView.setOnClickListener(v -> showInDevelopmentMessage());
            layoutSubjects.addView(itemView);
        }

        bottomNav.setSelectedItemId(R.id.nav_home);
    }

    private void setupListeners() {
        View.OnClickListener openScannerListener = v -> openSlideScanner();
        fabScanSlide.setOnClickListener(openScannerListener);
        cardQuickScan.setOnClickListener(openScannerListener);

        View.OnClickListener inDevelopmentListener = v -> showInDevelopmentMessage();
        btnSearch.setOnClickListener(inDevelopmentListener);
        btnViewGraphDetails.setOnClickListener(inDevelopmentListener);
        btnStartPath.setOnClickListener(inDevelopmentListener);
        btnManageSubjects.setOnClickListener(inDevelopmentListener);

        ivAvatar.setOnClickListener(v -> showReplayWelcomePrompt());

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                return true;
            }
            if (itemId == R.id.nav_profile) {
                showReplayWelcomePrompt();
                return false;
            }
            showInDevelopmentMessage();
            return false;
        });
    }

    private void openSlideScanner() {
        startActivity(new Intent(this, SlideScannerActivity.class));
    }

    private void showInDevelopmentMessage() {
        Snackbar.make(rootMain, R.string.home_feature_in_development, Snackbar.LENGTH_SHORT)
                .setAnchorView(fabScanSlide)
                .show();
    }

    private void showReplayWelcomePrompt() {
        Snackbar.make(rootMain, R.string.home_profile_replay_prompt, Snackbar.LENGTH_LONG)
                .setAnchorView(fabScanSlide)
                .setAction(R.string.home_replay_welcome, v -> {
                    Intent intent = new Intent(this, WelcomeActivity.class);
                    intent.putExtra(WelcomeActivity.EXTRA_FORCE_SHOW, true);
                    startActivity(intent);
                })
                .show();
    }
}
