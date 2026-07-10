package com.maximys777.weather_bot.user.repository;

import com.maximys777.weather_bot.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {
    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.cities WHERE u.chatId = :chatId")
    Optional<UserEntity> findByChatId(@Param("chatId") Long chatId);

    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.cities WHERE u.isActive AND u.notificationTime = :time")
    List<UserEntity> findUserByIsActiveAndNotificationTime(
            @Param("isActive") boolean isActive,
            @Param("time") LocalTime notificationTime);
}
