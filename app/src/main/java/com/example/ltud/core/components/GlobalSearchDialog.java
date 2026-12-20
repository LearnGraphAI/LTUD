package com.example.ltud.core.components;

import android.content.Context;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.example.ltud.R;
import com.example.ltud.data.remote.dto.GlobalSearchResultDto;
import com.example.ltud.data.repository.AnalyticsRepository;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.feature.auth.AuthErrorText;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/** Shared dialog executing GET /search?q= for authenticated users. */
public final class GlobalSearchDialog {
    public interface OnResultClickListener {
        void onSubjectSelected(long subjectId, @NonNull String subjectName);
    }

    private GlobalSearchDialog() {
    }

    public static void show(@NonNull Context context,
                            @Nullable OnResultClickListener listener) {
        AuthRepository authRepository = AuthRepository.get(context);
        if (!authRepository.hasSession()) {
            new MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.search_dialog_title)
                    .setMessage(R.string.search_auth_required)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }

        int pad = dp(context, 20);
        android.widget.ScrollView scrollView = new android.widget.ScrollView(context);
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(context, 12), pad, pad);
        scrollView.addView(root);

        TextInputLayout inputLayout = new TextInputLayout(context);
        inputLayout.setHint(context.getString(R.string.search_dialog_hint));
        TextInputEditText edtQuery = new TextInputEditText(context);
        edtQuery.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        edtQuery.setSingleLine(true);
        inputLayout.addView(edtQuery, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(inputLayout);

        MaterialButton btnSearch = new MaterialButton(context);
        btnSearch.setText(R.string.search_action_button);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnParams.topMargin = dp(context, 10);
        root.addView(btnSearch, btnParams);

        ProgressBar progress = new ProgressBar(context);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams progParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        progParams.topMargin = dp(context, 12);
        root.addView(progress, progParams);

        TextView tvStatus = new TextView(context);
        tvStatus.setText(R.string.search_empty_prompt);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(context, 12);
        root.addView(tvStatus, statusParams);

        LinearLayout resultsContainer = new LinearLayout(context);
        resultsContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams resultsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resultsParams.topMargin = dp(context, 8);
        root.addView(resultsContainer, resultsParams);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.search_dialog_title)
                .setView(scrollView)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        AnalyticsRepository analyticsRepository = new AnalyticsRepository(context);
        Runnable runSearch = () -> {
            String query = edtQuery.getText() == null ? "" : edtQuery.getText().toString().trim();
            if (query.isEmpty()) {
                tvStatus.setText(R.string.search_empty_prompt);
                tvStatus.setVisibility(View.VISIBLE);
                resultsContainer.removeAllViews();
                return;
            }
            progress.setVisibility(View.VISIBLE);
            tvStatus.setVisibility(View.GONE);
            resultsContainer.removeAllViews();
            analyticsRepository.search(query, "all", 10, result -> {
                progress.setVisibility(View.GONE);
                if (!result.isSuccess() || result.value == null) {
                    tvStatus.setText(AuthErrorText.forResult(result));
                    tvStatus.setVisibility(View.VISIBLE);
                    return;
                }
                bindResults(context, dialog, resultsContainer, tvStatus, query,
                        result.value, listener);
            });
        };

        btnSearch.setOnClickListener(v -> runSearch.run());
        edtQuery.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                runSearch.run();
                return true;
            }
            return false;
        });

        dialog.show();
    }

    private static void bindResults(@NonNull Context context,
                                    @NonNull AlertDialog dialog,
                                    @NonNull LinearLayout container,
                                    @NonNull TextView tvStatus,
                                    @NonNull String query,
                                    @NonNull GlobalSearchResultDto data,
                                    @Nullable OnResultClickListener listener) {
        container.removeAllViews();
        if (data.totalCount() == 0) {
            tvStatus.setText(context.getString(R.string.search_no_results, query));
            tvStatus.setVisibility(View.VISIBLE);
            return;
        }
        tvStatus.setVisibility(View.GONE);

        if (!data.subjects.isEmpty()) {
            addSectionHeader(context, container, R.string.search_section_subjects);
            List<GlobalSearchResultDto.SubjectHit> subjects = data.subjects;
            for (GlobalSearchResultDto.SubjectHit item : subjects) {
                String label = item.code != null && !item.code.isEmpty()
                        ? item.name + " (" + item.code + ")"
                        : item.name;
                addRow(context, container, label, () -> {
                    dialog.dismiss();
                    if (listener != null) {
                        listener.onSubjectSelected(item.id, item.name);
                    }
                });
            }
        }
        if (!data.documents.isEmpty()) {
            addSectionHeader(context, container, R.string.search_section_documents);
            for (GlobalSearchResultDto.DocumentHit item : data.documents) {
                addRow(context, container, item.title + " — " + item.subjectName, () -> {
                    dialog.dismiss();
                    if (listener != null) {
                        listener.onSubjectSelected(item.subjectId, item.subjectName);
                    }
                });
            }
        }
        if (!data.concepts.isEmpty()) {
            addSectionHeader(context, container, R.string.search_section_concepts);
            for (GlobalSearchResultDto.ConceptHit item : data.concepts) {
                addRow(context, container, item.title + " — " + item.subjectName, () -> {
                    dialog.dismiss();
                    if (listener != null) {
                        listener.onSubjectSelected(item.subjectId, item.subjectName);
                    }
                });
            }
        }
    }

    private static void addSectionHeader(@NonNull Context context,
                                         @NonNull LinearLayout container,
                                         int titleRes) {
        TextView header = new TextView(context);
        header.setText(titleRes);
        header.setTextSize(13f);
        header.setTextColor(context.getColor(R.color.color_primary));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(context, 10);
        container.addView(header, lp);
    }

    private static void addRow(@NonNull Context context,
                               @NonNull LinearLayout container,
                               @NonNull String text,
                               @NonNull Runnable onClick) {
        TextView row = new TextView(context);
        row.setText(text);
        row.setTextSize(14f);
        row.setPadding(0, dp(context, 8), 0, dp(context, 8));
        row.setOnClickListener(v -> onClick.run());
        container.addView(row);
    }

    private static int dp(@NonNull Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
