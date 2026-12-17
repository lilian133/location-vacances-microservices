package com.vacances.notificationservice.repository;

import com.vacances.notificationservice.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findAllByOrderByDateEnvoiDesc();

    List<Notification> findByDestinataireIdOrderByDateEnvoiDesc(Long destinataireId);

    long countByDestinataireIdAndLueFalse(Long destinataireId);

    List<Notification> findByDestinataireIdAndLueFalse(Long destinataireId);
}
