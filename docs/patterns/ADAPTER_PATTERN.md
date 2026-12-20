# Adapter pattern

## Purpose, scope, and location
For dynamic rows, default to RecyclerView. Put `feature/<feature>/<Name>Adapter.java` and `item_<entity>.xml` with the feature. Inspect existing adapters, catalog, and item layout. A single-view-type adapter extends `core/base/BaseAdapter<T, VB>`. Multiple-view-type, paging, or other special adapters may extend AndroidX directly with a concrete reason.

## Complete Java template
Assumes an implemented immutable `Subject` with `getId()`, `getName()`, and correct `equals`; `item_subject.xml` has `tvSubjectTitle`.
```java
package com.example.ltud.feature.subjects;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import com.example.ltud.core.base.BaseAdapter;
import com.example.ltud.core.callback.OnItemClickListener;
import com.example.ltud.databinding.ItemSubjectBinding;

public final class SubjectAdapter extends BaseAdapter<Subject, ItemSubjectBinding> {
    private static final DiffUtil.ItemCallback<Subject> DIFF =
            new DiffUtil.ItemCallback<Subject>() {
        @Override public boolean areItemsTheSame(@NonNull Subject oldItem,
                @NonNull Subject newItem) {
            return oldItem.getId() == newItem.getId();
        }
        @Override public boolean areContentsTheSame(@NonNull Subject oldItem,
                @NonNull Subject newItem) {
            return oldItem.equals(newItem);
        }
    };
    private final OnItemClickListener<Subject> listener;

    public SubjectAdapter(@NonNull OnItemClickListener<Subject> listener) {
        super(DIFF);
        this.listener = listener;
    }
    @NonNull @Override protected ItemSubjectBinding createBinding(
            @NonNull LayoutInflater inflater, @NonNull ViewGroup parent) {
        return ItemSubjectBinding.inflate(inflater, parent, false);
    }
    @Override protected void bind(@NonNull ItemSubjectBinding binding,
                                  @NonNull Subject item) {
        binding.tvSubjectTitle.setText(item.getName());
        binding.getRoot().setOnClickListener(view -> listener.onItemClick(item));
    }
}
```

## Sequence and use
Define stable identity/content comparison; inflate binding with parent/false; fully bind visibility, text, enabled, selected, and actions; create adapter once per view lifecycle; call `submitList` with a new unmodified list and immutable items on main. Host chooses vertical/horizontal `LinearLayoutManager` or `GridLayoutManager`. If current position matters, query `getBindingAdapterPosition()` and reject `RecyclerView.NO_POSITION`; prefer item/ID callbacks. Host owns loading/empty/error. No API, SQL, navigation, or `notifyDataSetChanged` default in adapter. Small fixed view groups and `MaterialAutoCompleteTextView` ArrayAdapter are exceptions. Check recycling, reorder, callback, and DiffUtil.
