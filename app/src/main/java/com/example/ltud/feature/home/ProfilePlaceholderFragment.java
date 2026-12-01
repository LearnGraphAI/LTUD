package com.example.ltud.feature.home;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;

public final class ProfilePlaceholderFragment extends Fragment {

    private View root;

    public ProfilePlaceholderFragment() {
        super(R.layout.fragment_profile_placeholder);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        view.findViewById(R.id.btnProfileReplayWelcome).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).replayWelcome();
            }
        });
    }

    @Override
    public void onDestroyView() {
        root = null;
        super.onDestroyView();
    }
}
