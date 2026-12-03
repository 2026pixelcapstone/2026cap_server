package com.expansion.server.domain.chat.repository;

import com.expansion.server.domain.chat.entity.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {

    Optional<ChatRoom> findByCommission_CommissionId(Long commissionId);

    /**
     * 방이 없을 때만 만든다(이미 있으면 아무것도 안 함). 거래룸 첫 진입에 메시지 조회·읽음 처리가
     * 동시에 방을 만들려다 UNIQUE 충돌로 500이 나던 문제 — DB가 한 번에 판정하므로 트랜잭션이 깨지지 않음.
     */
    @Modifying
    @Query(value = "INSERT INTO chat_rooms (commission_id, created_at) VALUES (:commissionId, NOW()) "
            + "ON CONFLICT (commission_id) DO NOTHING", nativeQuery = true)
    int insertIfAbsent(@Param("commissionId") Long commissionId);
}
