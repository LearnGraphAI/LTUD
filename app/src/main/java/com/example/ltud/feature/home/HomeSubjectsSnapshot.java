package com.example.ltud.feature.home;

import androidx.annotation.NonNull;

import com.example.ltud.data.remote.dto.SubjectDto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable snapshot and pure mappers for the Home dashboard subjects section.
 */
final class HomeSubjectsSnapshot {

    private static final HomeSubjectsSnapshot EMPTY =
            new HomeSubjectsSnapshot(0, Collections.emptyList());

    @FunctionalInterface
    interface RemoteFallbackSubtitleFormatter {
        @NonNull
        String format(int documentCount, int gapCount);
    }

    private final int totalSubjectCount;
    @NonNull
    private final List<HomeSubjectCard> cards;

    private HomeSubjectsSnapshot(int totalSubjectCount, @NonNull List<HomeSubjectCard> cards) {
        this.totalSubjectCount = Math.max(0, totalSubjectCount);
        this.cards = Collections.unmodifiableList(new ArrayList<>(cards));
    }

    @NonNull
    static HomeSubjectsSnapshot empty() {
        return EMPTY;
    }

    @NonNull
    static HomeSubjectsSnapshot of(int totalSubjectCount, @NonNull List<HomeSubjectCard> cards) {
        Objects.requireNonNull(cards, "cards");
        for (HomeSubjectCard card : cards) {
            Objects.requireNonNull(card, "card");
        }
        return new HomeSubjectsSnapshot(totalSubjectCount, cards);
    }

    @NonNull
    static HomeSubjectsSnapshot fromRemotePage(
            @NonNull SubjectDto.SubjectsPageDto page,
            @NonNull RemoteFallbackSubtitleFormatter fallbackFormatter
    ) {
        Objects.requireNonNull(page, "page");
        Objects.requireNonNull(fallbackFormatter, "fallbackFormatter");
        int totalCount = resolveTotalSubjectCount(page);
        List<HomeSubjectCard> mappedCards = new ArrayList<>(page.subjects.size());
        for (SubjectDto subject : page.subjects) {
            mappedCards.add(mapRemoteSubject(Objects.requireNonNull(subject, "subject"), fallbackFormatter));
        }
        return new HomeSubjectsSnapshot(totalCount, mappedCards);
    }

    int getTotalSubjectCount() {
        return totalSubjectCount;
    }

    @NonNull
    List<HomeSubjectCard> getCards() {
        return cards;
    }

    boolean isEmpty() {
        return cards.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof HomeSubjectsSnapshot)) {
            return false;
        }
        HomeSubjectsSnapshot that = (HomeSubjectsSnapshot) other;
        return totalSubjectCount == that.totalSubjectCount && cards.equals(that.cards);
    }

    @Override
    public int hashCode() {
        return Objects.hash(totalSubjectCount, cards);
    }

    @NonNull
    private static HomeSubjectCard mapRemoteSubject(
            @NonNull SubjectDto subject,
            @NonNull RemoteFallbackSubtitleFormatter fallbackFormatter
    ) {
        String trimmedCode = subject.code != null ? subject.code.trim() : "";
        String subtitle = !trimmedCode.isEmpty()
                ? trimmedCode
                : Objects.requireNonNull(
                        fallbackFormatter.format(
                                Math.max(0, subject.documentCount),
                                Math.max(0, subject.gapCount)
                        ),
                        "formattedRemoteSubtitle"
                );
        return HomeSubjectCard.forRemote(subject.id, subject.name, subtitle, subject.coveragePercent);
    }

    private static int resolveTotalSubjectCount(@NonNull SubjectDto.SubjectsPageDto page) {
        if (page.summary != null) {
            return Math.max(0, page.summary.totalSubjects);
        }
        return page.subjects.size();
    }
}
