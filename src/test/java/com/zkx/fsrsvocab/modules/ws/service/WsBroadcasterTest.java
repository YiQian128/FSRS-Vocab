package com.zkx.fsrsvocab.modules.ws.service;

import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import com.zkx.fsrsvocab.modules.study.service.StudyService;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import com.zkx.fsrsvocab.modules.ws.model.WsEnvelope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WsBroadcasterTest {

    @Mock
    private StudyService studyService;

    @Mock
    private StudySummaryService studySummaryService;

    @Mock
    private StatsService statsService;

    private WsBroadcaster wsBroadcaster;
    private CapturingSimpMessagingTemplate messagingTemplate;

    @BeforeEach
    void setUp() {
        messagingTemplate = new CapturingSimpMessagingTemplate();
        wsBroadcaster = new WsBroadcaster(messagingTemplate, studyService, studySummaryService, statsService);
    }

    @Test
    void broadcastStudyGradeBundleShouldReplyWithGradeResultInAckPayload() {
        StudyGradeResp gradeResp = new StudyGradeResp(
                101L,
                3,
                "LEARNING",
                "REVIEW",
                LocalDateTime.of(2026, 3, 15, 8, 0),
                null);
        TodayStatsResp today = TodayStatsResp.builder()
                .statDate(LocalDate.of(2026, 3, 14))
                .newDone(1)
                .reviewDone(2)
                .againCount(0)
                .hardCount(1)
                .goodCount(1)
                .easyCount(1)
                .build();

        when(studyService.getCurrentGroup(1L)).thenReturn(null);
        when(studySummaryService.getSummary(1L)).thenReturn(null);
        when(statsService.getTodayStats(1L)).thenReturn(today);

        wsBroadcaster.broadcastStudyGradeBundleAfterCommit(1L, "session-1", "req-1", gradeResp, 3);

        assertEquals(1, messagingTemplate.getDirectSendCount());
        assertEquals("/queue/reply-usersession-1", messagingTemplate.getLastDirectDestination());
        Object envelopeObj = messagingTemplate.getLastDirectPayload();
        assertInstanceOf(WsEnvelope.class, envelopeObj);

        @SuppressWarnings("unchecked")
        WsEnvelope<Map<String, Object>> envelope = (WsEnvelope<Map<String, Object>>) envelopeObj;
        assertEquals("ACK", envelope.getType());
        assertEquals("req-1", envelope.getRequestId());
        assertNotNull(envelope.getPayload());
        assertEquals("STUDY_GRADE", envelope.getPayload().get("command"));
        assertEquals(gradeResp, envelope.getPayload().get("data"));
    }

    private static final class CapturingSimpMessagingTemplate extends SimpMessagingTemplate {

        private String lastDirectDestination;
        private Object lastDirectPayload;
        private int directSendCount;

        private CapturingSimpMessagingTemplate() {
            super(new NoOpMessageChannel());
        }

        @Override
        public void convertAndSend(@NonNull String destination, @NonNull Object payload) {
            this.lastDirectDestination = destination;
            this.lastDirectPayload = payload;
            this.directSendCount++;
        }

        private String getLastDirectDestination() {
            return lastDirectDestination;
        }

        private Object getLastDirectPayload() {
            return lastDirectPayload;
        }

        private int getDirectSendCount() {
            return directSendCount;
        }
    }

    private static final class NoOpMessageChannel implements MessageChannel {

        @Override
        public boolean send(@NonNull Message<?> message) {
            return true;
        }

        @Override
        public boolean send(@NonNull Message<?> message, long timeout) {
            return true;
        }
    }
}
