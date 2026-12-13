# Model pattern

## Purpose, scope, and location
For a structured model that a real feature needs, first inspect existing models. A feature-only POJO belongs in `feature/<feature>/model`; a model used across features may belong in `domain/model` when that package has real consumers. Name by entity (`Subject`, `TutorMessage`), not `BaseModel`. This is a Java 11 template, not a production subject contract.

## Complete Java template
```java
package com.example.ltud.feature.example.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class ExampleItem {
    private final long id;
    @NonNull private final String title;
    @Nullable private final String detail;
    @NonNull private final List<String> tags;

    public ExampleItem(long id, @NonNull String title, @Nullable String detail,
                       @NonNull List<String> tags) {
        if (id <= 0 || Objects.requireNonNull(title, "title").trim().isEmpty())
            throw new IllegalArgumentException("Invalid item");
        this.id = id;
        this.title = title;
        this.detail = detail;
        this.tags = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNull(tags, "tags")));
    }
    public long getId() { return id; }
    @NonNull public String getTitle() { return title; }
    @Nullable public String getDetail() { return detail; }
    @NonNull public List<String> getTags() { return tags; }
    @Override public boolean equals(Object value) {
        if (this == value) return true;
        if (!(value instanceof ExampleItem)) return false;
        ExampleItem other = (ExampleItem) value;
        return id == other.id && title.equals(other.title)
                && Objects.equals(detail, other.detail) && tags.equals(other.tags);
    }
    @Override public int hashCode() { return Objects.hash(id, title, detail, tags); }
}
```

## Sequence and use
Choose fields from the real contract; validate constructor state; use `@NonNull`/`@Nullable`; copy mutable collections; add setters only for actual mutable requirements. DiffUtil uses stable ID for `areItemsTheSame` and full content equality for `areContentsTheSame`. Do not put UI, Context, View, API requests, or generic `Map<String,Object>` in a domain model. Keep request/response DTOs separate when wire names differ; map exact contract fields. `Parcelable`/`Serializable` only when a component truly needs it. Correct: immutable snapshot. Wrong: mutable list exposed to DiffUtil, invented universal ID/timestamp. Check null/invalid input, equality, and callers.

Absolute backend timestamp fields use java.time.Instant with contract nullability; use DateTimeUtils/JsonHelper at boundaries, never numeric milliseconds or String domain fields. IDs and durations retain their numeric types.
