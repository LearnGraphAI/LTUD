package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.feature.home.MainActivity;

public final class SpacedRepetitionFragment extends Fragment {

    private View root;

    public SpacedRepetitionFragment() {
        super(R.layout.fragment_spaced_repetition);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        TextView tvTopBarTitle = view.findViewById(R.id.tvTopBarTitle);
        tvTopBarTitle.setText(R.string.spaced_title);

        view.findViewById(R.id.btnTopBarSearch).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.btnTopBarAvatar).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_profile);
            }
        });
        view.findViewById(R.id.btnStartSpacedSession).setOnClickListener(v -> showPreviewNotice(v));
    }

    private void showPreviewNotice(@NonNull View anchor) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showUiPreviewNotice(anchor);
        }
    }

    @Override
    public void onDestroyView() {
        root = null;
        super.onDestroyView();
    }
}
