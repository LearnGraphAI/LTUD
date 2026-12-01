package com.example.ltud.feature.scanner;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ltud.R;
import com.google.android.material.snackbar.Snackbar;

public class SlideScannerActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_IMAGE_URI = "state_selected_image_uri";

    private View rootScanner;
    private View topHeader;
    private View bottomCtaBar;
    private View btnBack;
    private TextView tvBannerPageSubject;
    private ImageView ivSlidePreview;
    private View chipRetakeAngle;
    private View chipUploadSlide;
    private View chipCropRotate;
    private LinearLayout layoutConceptNodes;
    private TextView tvWarningBody;
    private View btnPickImage;
    private View btnAnalyzeAi;

    @Nullable
    private Uri selectedImageUri;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    ivSlidePreview.setImageURI(uri);
                    Snackbar.make(rootScanner, R.string.scanner_image_selected, Snackbar.LENGTH_SHORT)
                            .setAnchorView(bottomCtaBar)
                            .show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_slide_scanner);
        initViews();
        applyInsets();
        if (savedInstanceState != null) {
            selectedImageUri = savedInstanceState.getParcelable(STATE_SELECTED_IMAGE_URI);
        }
        setupData();
        setupListeners();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedImageUri != null) {
            outState.putParcelable(STATE_SELECTED_IMAGE_URI, selectedImageUri);
        }
    }

    private void initViews() {
        rootScanner = findViewById(R.id.rootScanner);
        topHeader = findViewById(R.id.topHeader);
        bottomCtaBar = findViewById(R.id.bottomCtaBar);
        btnBack = findViewById(R.id.btnBack);
        tvBannerPageSubject = findViewById(R.id.tvBannerPageSubject);
        ivSlidePreview = findViewById(R.id.ivSlidePreview);
        chipRetakeAngle = findViewById(R.id.chipRetakeAngle);
        chipUploadSlide = findViewById(R.id.chipUploadSlide);
        chipCropRotate = findViewById(R.id.chipCropRotate);
        layoutConceptNodes = findViewById(R.id.layoutConceptNodes);
        tvWarningBody = findViewById(R.id.tvWarningBody);
        btnPickImage = findViewById(R.id.btnPickImage);
        btnAnalyzeAi = findViewById(R.id.btnAnalyzeAi);
    }

    private void applyInsets() {
        int headerLeft = topHeader.getPaddingLeft();
        int headerTop = topHeader.getPaddingTop();
        int headerRight = topHeader.getPaddingRight();
        int headerBottom = topHeader.getPaddingBottom();

        int footerLeft = bottomCtaBar.getPaddingLeft();
        int footerTop = bottomCtaBar.getPaddingTop();
        int footerRight = bottomCtaBar.getPaddingRight();
        int footerBottom = bottomCtaBar.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(rootScanner, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            topHeader.setPadding(headerLeft + bars.left, headerTop + bars.top,
                    headerRight + bars.right, headerBottom);
            bottomCtaBar.setPadding(footerLeft + bars.left, footerTop,
                    footerRight + bars.right, footerBottom + bars.bottom);
            return windowInsets;
        });
    }

    private void setupData() {
        if (selectedImageUri != null) {
            ivSlidePreview.setImageURI(selectedImageUri);
        }

        String prefix = getString(R.string.scanner_banner_page_prefix);
        String subject = getString(R.string.scanner_banner_subject);
        SpannableString bannerText = new SpannableString(prefix + subject);
        bannerText.setSpan(new StyleSpan(Typeface.BOLD), prefix.length(), bannerText.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        bannerText.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.home_text_primary)),
                prefix.length(), bannerText.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvBannerPageSubject.setText(bannerText);

        bindConceptNodes();
        bindWarningBody();
    }

    private void bindConceptNodes() {
        String[] titles = getResources().getStringArray(R.array.scanner_concept_titles);
        String[] descriptions = getResources().getStringArray(R.array.scanner_concept_descriptions);
        String[] badges = getResources().getStringArray(R.array.scanner_concept_badges);

        int[] dotColors = {
                R.color.status_indigo_dot,
                R.color.status_emerald_dot,
                R.color.status_rose_text,
                R.color.status_amber_dot
        };
        int[] badgeBackgrounds = {
                R.drawable.bg_badge_indigo_outlined,
                R.drawable.bg_badge_emerald_outlined,
                R.drawable.bg_badge_rose_outlined,
                R.drawable.bg_badge_amber_outlined
        };
        int[] badgeTextColors = {
                R.color.welcome_primary,
                R.color.status_emerald_text,
                R.color.status_rose_text,
                R.color.status_amber_text
        };

        layoutConceptNodes.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int count = Math.min(titles.length, Math.min(descriptions.length, badges.length));
        for (int i = 0; i < count; i++) {
            View row = inflater.inflate(R.layout.item_scanner_concept_node, layoutConceptNodes, false);
            View dot = row.findViewById(R.id.viewConceptDot);
            TextView tvTitle = row.findViewById(R.id.tvConceptTitle);
            TextView tvDescription = row.findViewById(R.id.tvConceptDescription);
            TextView tvBadge = row.findViewById(R.id.tvConceptBadge);

            int styleIndex = i % dotColors.length;
            dot.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, dotColors[styleIndex])));
            tvTitle.setText(titles[i]);
            tvDescription.setText(descriptions[i]);
            tvBadge.setText(badges[i]);
            tvBadge.setBackgroundResource(badgeBackgrounds[styleIndex]);
            tvBadge.setTextColor(ContextCompat.getColor(this, badgeTextColors[styleIndex]));

            layoutConceptNodes.addView(row);
        }
    }

    private void bindWarningBody() {
        String fullText = getString(R.string.scanner_warning_body);
        String algoToken = getString(R.string.scanner_warning_highlight_algo);
        String durationToken = getString(R.string.scanner_warning_highlight_duration);

        SpannableString styled = new SpannableString(fullText);
        int algoIndex = fullText.indexOf(algoToken);
        if (algoIndex >= 0) {
            int algoEnd = algoIndex + algoToken.length();
            styled.setSpan(new StyleSpan(Typeface.BOLD), algoIndex, algoEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new UnderlineSpan(), algoIndex, algoEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.status_rose_strong)),
                    algoIndex, algoEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        int durationIndex = fullText.indexOf(durationToken);
        if (durationIndex >= 0) {
            int durationEnd = durationIndex + durationToken.length();
            styled.setSpan(new StyleSpan(Typeface.BOLD), durationIndex, durationEnd,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        tvWarningBody.setText(styled);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        View.OnClickListener pickImageListener = v -> pickImageLauncher.launch("image/*");
        btnPickImage.setOnClickListener(pickImageListener);
        chipUploadSlide.setOnClickListener(pickImageListener);

        View.OnClickListener unavailableListener = v -> Snackbar.make(
                        rootScanner, R.string.scanner_ai_unavailable, Snackbar.LENGTH_SHORT)
                .setAnchorView(bottomCtaBar)
                .show();
        chipRetakeAngle.setOnClickListener(unavailableListener);
        chipCropRotate.setOnClickListener(unavailableListener);
        btnAnalyzeAi.setOnClickListener(unavailableListener);
    }
}
