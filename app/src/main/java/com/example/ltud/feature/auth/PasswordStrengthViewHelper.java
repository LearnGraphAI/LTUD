package com.example.ltud.feature.auth;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.ltud.R;

/** Renders the password strength bar, summary label, and five-rule checklist for auth forms. */
final class PasswordStrengthViewHelper {
    private static final int GOOD_STRENGTH_SCORE_THRESHOLD = 3;

    private static final class ChecklistRow {
        final ImageView icon;
        final TextView label;

        ChecklistRow(@NonNull ImageView icon, @NonNull TextView label) {
            this.icon = icon;
            this.label = label;
        }
    }

    private final Context context;
    private final ImageView ivStrengthIcon;
    private final TextView tvStrengthLabel;
    private final ChecklistRow checklistMinLength;
    private final ChecklistRow checklistUppercase;
    private final ChecklistRow checklistLowercase;
    private final ChecklistRow checklistDigit;
    private final ChecklistRow checklistSpecial;
    private final View[] strengthSegments;

    PasswordStrengthViewHelper(@NonNull View root) {
        context = root.getContext();
        ivStrengthIcon = root.findViewById(R.id.ivPasswordStrengthIcon);
        tvStrengthLabel = root.findViewById(R.id.tvPasswordStrength);
        checklistMinLength = findChecklistRow(root, R.id.ivReqMinLength, R.id.tvReqMinLength);
        checklistUppercase = findChecklistRow(root, R.id.ivReqUppercase, R.id.tvReqUppercase);
        checklistLowercase = findChecklistRow(root, R.id.ivReqLowercase, R.id.tvReqLowercase);
        checklistDigit = findChecklistRow(root, R.id.ivReqDigit, R.id.tvReqDigit);
        checklistSpecial = findChecklistRow(root, R.id.ivReqSpecial, R.id.tvReqSpecial);
        strengthSegments = new View[]{
                root.findViewById(R.id.strengthOne),
                root.findViewById(R.id.strengthTwo),
                root.findViewById(R.id.strengthThree),
                root.findViewById(R.id.strengthFour)
        };
    }

    void render(@NonNull String password) {
        AuthFormValidator.PasswordChecklist checklist =
                AuthFormValidator.evaluatePasswordChecklist(password);
        renderChecklist(checklist);

        AuthFormValidator.PasswordEvaluation evaluation =
                AuthFormValidator.evaluatePasswordStrength(password);
        renderSegments(evaluation.getScore());
        renderLabel(evaluation.getStrength());
    }

    private static ChecklistRow findChecklistRow(
            @NonNull View root,
            @IdRes int iconId,
            @IdRes int labelId
    ) {
        return new ChecklistRow(root.findViewById(iconId), root.findViewById(labelId));
    }

    private void renderChecklist(@NonNull AuthFormValidator.PasswordChecklist checklist) {
        bindChecklistRow(checklistMinLength, checklist.hasMinLength);
        bindChecklistRow(checklistUppercase, checklist.hasUppercase);
        bindChecklistRow(checklistLowercase, checklist.hasLowercase);
        bindChecklistRow(checklistDigit, checklist.hasDigit);
        bindChecklistRow(checklistSpecial, checklist.hasSpecialChar);
    }

    private void bindChecklistRow(@NonNull ChecklistRow row, boolean satisfied) {
        row.icon.setImageResource(satisfied
                ? R.drawable.ic_auth_check_circle
                : R.drawable.ic_auth_check_unchecked);
        row.label.setTextColor(ContextCompat.getColor(context,
                satisfied ? R.color.auth_success : R.color.auth_muted));
    }

    private void renderSegments(int score) {
        int activeColor = ContextCompat.getColor(context,
                score >= GOOD_STRENGTH_SCORE_THRESHOLD
                        ? R.color.auth_success
                        : R.color.auth_strength_weak);
        int strongAccentColor = ContextCompat.getColor(context, R.color.auth_strength_strong);
        int inactiveColor = ContextCompat.getColor(context, R.color.auth_blue_tint);
        int maxScore = AuthFormValidator.STRENGTH_SEGMENT_COUNT;

        for (int index = 0; index < strengthSegments.length; index++) {
            int segmentColor = inactiveColor;
            if (index < score) {
                boolean isFinalStrongSegment = score == maxScore && index == maxScore - 1;
                segmentColor = isFinalStrongSegment ? strongAccentColor : activeColor;
            }
            ViewCompat.setBackgroundTintList(strengthSegments[index],
                    ColorStateList.valueOf(segmentColor));
        }
    }

    private void renderLabel(@NonNull AuthFormValidator.PasswordStrength strength) {
        ivStrengthIcon.setVisibility(strength.isAcceptable() ? View.VISIBLE : View.GONE);
        tvStrengthLabel.setText(strength.getLabelResId());
        tvStrengthLabel.setTextColor(
                ContextCompat.getColor(context, resolveStrengthColorRes(strength)));
    }

    @ColorRes
    private static int resolveStrengthColorRes(@NonNull AuthFormValidator.PasswordStrength strength) {
        if (strength == AuthFormValidator.PasswordStrength.EMPTY) {
            return R.color.auth_muted;
        }
        return strength.isAcceptable() ? R.color.auth_success : R.color.auth_strength_weak;
    }
}
