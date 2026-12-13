# Feature pattern

## Purpose, scope, and location
Use for a new user flow or extension. Search `feature/`, Manifest, catalog, layouts, resources, data owners, and `FEATURES.md` first. Keep classes directly in `feature/<name>` for a small feature; add `ui/`, `adapter/`, `model/`, `viewmodel/`, or `data/` only when real classes justify them. Name screens `*Activity`/`*Fragment`, adapters `*Adapter`, and repositories `*Repository`. Do not scaffold empty packages.

## Complete Java screen template
The following is a real, compilable shape once `activity_example.xml` has `rootExample` and `btnExample`; imports and setup are in `ACTIVITY_PATTERN.md`.
```java
package com.example.ltud.feature.example;

import android.view.LayoutInflater;
import androidx.annotation.NonNull;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.databinding.ActivityExampleBinding;

public final class ExampleActivity extends BaseActivity<ActivityExampleBinding> {
    @NonNull @Override protected ActivityExampleBinding createBinding(
            @NonNull LayoutInflater inflater) {
        return ActivityExampleBinding.inflate(inflater);
    }
    @Override protected void initViews() {
        SystemBarInsets.applyToPadding(getBinding().rootExample);
    }
    @Override protected void initListeners() {
        getBinding().btnExample.setOnClickListener(view -> finish());
    }
}
```

## Sequence and use
Define user operation and acceptance criteria; identify current screen/data owner; read matching Activity, Fragment, Adapter, Model, UI component, Repository, ViewModel, and API patterns as applicable; implement only needed layers. UI renders state and callbacks; data handles network/file work off main; domain handles reusable algorithms. Reuse `SystemBarInsets`, form validation, header, bottom navigation, preferences, graph UI, and avatar storage where they fit. Explicit Intent IDs, saved transient state, errors, empty/loading, offline, and lifecycle must be addressed where applicable.

Correct: small feature package with necessary classes. Wrong: five empty subpackages, UI SQL, another generic base class, or invented backend endpoint. Exceptions: special lifecycle or multi-view-type adapter may bypass a base with a reason. Check diff, compile, focused behavior, and update STATUS/catalog only for verified implementation.
