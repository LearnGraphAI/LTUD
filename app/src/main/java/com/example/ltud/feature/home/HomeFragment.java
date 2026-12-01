package com.example.ltud.feature.home;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;

public final class HomeFragment extends Fragment {

    private View root;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        view.findViewById(R.id.btnReplayWelcome).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).replayWelcome();
            }
        });
        view.findViewById(R.id.cardOpenSubjects).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_subjects);
            }
        });
        view.findViewById(R.id.cardOpenGraph).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openKnowledgeGraph(getString(R.string.graph_subject_pill));
            }
        });
        view.findViewById(R.id.cardOpenReview).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_review);
            }
        });
        view.findViewById(R.id.cardOpenFlashcard).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openCreateFlashcard();
            }
        });
        view.findViewById(R.id.cardOpenSpacedRep).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSpacedRepetition();
            }
        });
    }

    @Override
    public void onDestroyView() {
        root = null;
        super.onDestroyView();
    }
}
