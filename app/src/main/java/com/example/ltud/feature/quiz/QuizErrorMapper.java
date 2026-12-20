package com.example.ltud.feature.quiz;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.ltud.R;
import com.example.ltud.data.repository.AuthRepository;

/**
 * Maps backend status/code failures from QuizRepository into localized user-facing messages.
 */
public final class QuizErrorMapper {

    private QuizErrorMapper() {
    }

    @NonNull
    public static String message(@NonNull Context context, @NonNull AuthRepository.Result<?> result) {
        String code = result.code == null ? "" : result.code;
        switch (code) {
            case "NO_CONCEPTS":
                return context.getString(R.string.quiz_err_no_concepts);
            case "SCAN_NOT_COMPLETED":
                return context.getString(R.string.quiz_err_scan_not_completed);
            case "NODE_ARCHIVED":
                return context.getString(R.string.quiz_err_node_archived);
            case "ALREADY_ANSWERED":
                return context.getString(R.string.quiz_err_already_answered);
            case "QUIZ_COMPLETED":
                return context.getString(R.string.quiz_err_quiz_completed);
            case "QUIZ_EMPTY":
                return context.getString(R.string.quiz_err_quiz_empty);
            case "DIAGNOSTIC_CHANGED":
                return context.getString(R.string.quiz_err_source_changed);
            case "RATE_LIMITED":
                return result.retryAfterSeconds > 0
                        ? context.getString(R.string.quiz_err_rate_limited_seconds, result.retryAfterSeconds)
                        : context.getString(R.string.quiz_err_rate_limited);
            case "AI_SERVICE_ERROR":
                return context.getString(R.string.quiz_err_ai_unavailable);
            case "AI_SERVICE_TIMEOUT":
                return context.getString(R.string.quiz_err_ai_timeout);
            case "NETWORK_ERROR":
                return context.getString(R.string.quiz_err_network);
            case "UNAUTHORIZED":
            case "TOKEN_EXPIRED":
            case "TOKEN_REVOKED":
                return context.getString(R.string.quiz_err_unauthorized);
            default:
                return context.getString(R.string.quiz_err_generic);
        }
    }
}
