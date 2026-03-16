package com.zkx.fsrsvocab.modules.study.fsrs;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.State;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FsrsEngineTest {

    private final FsrsEngine engine = new FsrsEngine(new FsrsSchedulerFactory());

    @Test
    void restoreCardShouldReturnNewCardWhenStateIsBlank() {
        Card card = engine.restoreCard(null);

        assertNotNull(card);
        assertNotNull(card.getDue());
    }

    @Test
    void restoreCardShouldRejectCorruptedJson() {
        BizException exception = assertThrows(BizException.class, () -> engine.restoreCard("{bad-json"));

        assertEquals(ErrorCode.FSRS_STATE_CORRUPTED, exception.getErrorCode());
    }

    @Test
    void reviewShouldRejectInvalidGrade() {
        BizException exception = assertThrows(BizException.class,
                () -> engine.review(settings(), engine.newCard(), 5));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
    }

    @ParameterizedTest
    @CsvSource({
            "1,LEARNING,PT10M",
            "2,LEARNING,PT20M",
            "3,LEARNING,PT30M",
            "4,REVIEW,PT384H"
    })
    void reviewShouldUseExpectedScheduleForFreshCards(int grade, State expectedState, String expectedDelay) {
        Instant reviewAt = Instant.parse("2026-03-14T10:00:00Z");

        CardAndReviewLog result = engine.review(settings(), engine.newCard(), grade, reviewAt, 1200);

        assertEquals(expectedState, result.card().getState());
        assertEquals(Duration.parse(expectedDelay), Duration.between(reviewAt, result.card().getDue()));
    }

    @ParameterizedTest
    @CsvSource({
            "1,LEARNING,PT10M",
            "2,LEARNING,PT20M",
            "3,LEARNING,PT30M",
            "4,REVIEW,PT24H"
    })
    void reviewShouldUseExpectedScheduleWhenCardReappearsAfterAgain(int grade, State expectedState, String expectedDelay) {
        Instant firstReviewAt = Instant.parse("2026-03-14T10:00:00Z");
        Card firstStepCard = engine.review(settings(), engine.newCard(), 1, firstReviewAt, 1200).card();
        Instant secondReviewAt = firstStepCard.getDue();

        CardAndReviewLog result = engine.review(settings(), firstStepCard, grade, secondReviewAt, 800);

        assertEquals(expectedState, result.card().getState());
        assertEquals(Duration.parse(expectedDelay), Duration.between(secondReviewAt, result.card().getDue()));
    }

    @ParameterizedTest
    @CsvSource({
            "1,RELEARNING,PT10M",
            "2,REVIEW,PT648H",
            "3,REVIEW,PT1560H",
            "4,REVIEW,PT3936H"
    })
    void reviewShouldUseExpectedScheduleForGraduatedCards(int grade, State expectedState, String expectedDelay) {
        Instant firstReviewAt = Instant.parse("2026-03-14T10:00:00Z");
        Card graduatedCard = engine.review(settings(), engine.newCard(), 4, firstReviewAt, 1200).card();
        Instant secondReviewAt = graduatedCard.getDue();

        CardAndReviewLog result = engine.review(settings(), graduatedCard, grade, secondReviewAt, 800);

        assertEquals(expectedState, result.card().getState());
        assertEquals(Duration.parse(expectedDelay), Duration.between(secondReviewAt, result.card().getDue()));
    }

    private UserSettings settings() {
        UserSettings settings = new UserSettings();
        settings.setFsrsDesiredRetention(new BigDecimal("0.90"));
        settings.setFsrsMaxIntervalDays(3650);
        settings.setFsrsFuzzEnabled(0);
        settings.setLearningSteps("10m,30m");
        settings.setRelearningSteps("10m");
        return settings;
    }
}
