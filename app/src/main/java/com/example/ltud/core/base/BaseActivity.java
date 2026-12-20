package com.example.ltud.core.base;

import android.os.Bundle;
import android.view.LayoutInflater;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewbinding.ViewBinding;
import java.util.Objects;

/** Owns Activity binding and the common initialization sequence. Hosts choose their inset target. */
public abstract class BaseActivity<VB extends ViewBinding> extends AppCompatActivity {
    private VB binding;
    @Nullable private Bundle initialSavedInstanceState;

    @NonNull protected abstract VB createBinding(@NonNull LayoutInflater inflater);
    protected boolean useEdgeToEdge() { return true; }
    @NonNull protected final VB getBinding() {
        return Objects.requireNonNull(binding, "Binding is unavailable before onCreate");
    }
    @Nullable protected final Bundle getInitialSavedInstanceState() {
        return initialSavedInstanceState;
    }

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initialSavedInstanceState = savedInstanceState;
        if (useEdgeToEdge()) EdgeToEdge.enable(this);
        inflateContent();
        initViews();
        initListeners();
        observeData();
        loadData();
        initialSavedInstanceState = null;
    }

    protected final void inflateContent() {
        binding = Objects.requireNonNull(createBinding(getLayoutInflater()), "createBinding returned null");
        setContentView(binding.getRoot());
    }

    protected void initViews() {}
    protected void initListeners() {}
    protected void observeData() {}
    protected void loadData() {}
}
