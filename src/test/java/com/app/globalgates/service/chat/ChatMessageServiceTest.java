package com.app.globalgates.service.chat;

import com.app.globalgates.dto.chat.ChatMessageDTO;
import com.app.globalgates.repository.chat.ChatMessageDAO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

// DB 없이 도는 단위 테스트. 매퍼는 "커서보다 작은 id 중 최신 N건"을 id 오름차순으로 돌려준다.
@ExtendWith(MockitoExtension.class)
class ChatMessageServiceTest {

    private static final Long ROOM = 5L;
    private static final Long MEMBER = 1L;

    @Mock
    private ChatMessageDAO chatMessageDAO;

    @InjectMocks
    private ChatMessageService chatMessageService;

    private static List<ChatMessageDTO> ascending(long fromId, long toId) {
        List<ChatMessageDTO> messages = new ArrayList<>();
        for (long id = fromId; id <= toId; id++) {
            ChatMessageDTO dto = new ChatMessageDTO();
            dto.setId(id);
            messages.add(dto);
        }
        return messages;
    }

    @SuppressWarnings("unchecked")
    private static List<Long> ids(Map<String, Object> result) {
        return ((List<ChatMessageDTO>) result.get("messages")).stream()
                .map(ChatMessageDTO::getId)
                .collect(Collectors.toList());
    }

    @Test
    @DisplayName("한 페이지보다 많으면 가장 오래된 1건을 버리고 최신 메시지는 남긴다")
    void moreThanOnePage_keepsNewestAndDropsOldest() {
        // pageSize 3 → 매퍼에 4건 요청, 최신 4건(52~55)이 오름차순으로 온다
        given(chatMessageDAO.findByConversationIdWithCursor(ROOM, MEMBER, null, 4)).willReturn(ascending(52, 55));

        Map<String, Object> result = chatMessageService.getMessagesWithCursor(ROOM, MEMBER, null, 3);

        assertThat(ids(result)).containsExactly(53L, 54L, 55L);
        assertThat(result.get("hasMore")).isEqualTo(true);
    }

    @Test
    @DisplayName("이전 페이지를 이어서 읽어도 사이에 빠지는 메시지가 없다")
    void consecutivePages_haveNoGap() {
        given(chatMessageDAO.findByConversationIdWithCursor(ROOM, MEMBER, null, 4)).willReturn(ascending(7, 10));
        List<Long> firstPage = ids(chatMessageService.getMessagesWithCursor(ROOM, MEMBER, null, 3));

        // 화면은 받은 페이지의 가장 작은 id를 다음 커서로 쓴다
        Long cursor = firstPage.get(0);
        given(chatMessageDAO.findByConversationIdWithCursor(ROOM, MEMBER, cursor, 4)).willReturn(ascending(cursor - 4, cursor - 1));
        List<Long> secondPage = ids(chatMessageService.getMessagesWithCursor(ROOM, MEMBER, cursor, 3));

        assertThat(firstPage).containsExactly(8L, 9L, 10L);
        assertThat(secondPage).containsExactly(5L, 6L, 7L);
    }

    @Test
    @DisplayName("한 페이지 이하면 그대로 돌려주고 hasMore는 false")
    void withinOnePage_returnsAll() {
        given(chatMessageDAO.findByConversationIdWithCursor(ROOM, MEMBER, null, 4)).willReturn(ascending(1, 3));

        Map<String, Object> result = chatMessageService.getMessagesWithCursor(ROOM, MEMBER, null, 3);

        assertThat(ids(result)).containsExactly(1L, 2L, 3L);
        assertThat(result.get("hasMore")).isEqualTo(false);
    }
}
