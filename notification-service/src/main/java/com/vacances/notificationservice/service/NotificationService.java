package com.vacances.notificationservice.service;

import com.vacances.notificationservice.dto.CompteurResponse;
import com.vacances.notificationservice.dto.NotificationRequest;
import com.vacances.notificationservice.dto.NotificationResponse;
import com.vacances.notificationservice.exception.ForbiddenException;
import com.vacances.notificationservice.exception.ResourceNotFoundException;
import com.vacances.notificationservice.model.Notification;
import com.vacances.notificationservice.repository.NotificationRepository;
import com.vacances.notificationservice.security.Acteur;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private final NotificationRepository repository;

    /**
     * Enregistre la notification. L'envoi réel (email, SMS) est simulé par une ligne de journal :
     * c'est ici qu'on brancherait un prestataire d'envoi.
     */
    public NotificationResponse creer(NotificationRequest req) {
        Notification n = new Notification();
        n.setDestinataireId(req.destinataireId());
        n.setType(req.type());
        n.setMessage(req.message());
        n.setDateEnvoi(LocalDateTime.now());
        Notification enregistree = repository.save(n);
        log.info("Notification {} envoyée à l'utilisateur {} : {}", req.type(), req.destinataireId(), req.message());
        return NotificationResponse.from(enregistree);
    }

    // Un utilisateur voit uniquement ses notifications ; un appel interne les voit toutes
    @Transactional(readOnly = true)
    public List<NotificationResponse> lister(Acteur acteur) {
        List<Notification> notifications;
        if (acteur.interne()) {
            notifications = repository.findAllByOrderByDateEnvoiDesc();
        } else if (acteur.userId() != null) {
            notifications = repository.findByDestinataireIdOrderByDateEnvoiDesc(acteur.userId());
        } else {
            throw new ForbiddenException("Identité de l'utilisateur absente");
        }
        return notifications.stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CompteurResponse compterNonLues(Acteur acteur) {
        if (acteur.userId() == null) {
            throw new ForbiddenException("Identité de l'utilisateur absente");
        }
        return new CompteurResponse(repository.countByDestinataireIdAndLueFalse(acteur.userId()));
    }

    public NotificationResponse marquerLue(Long id, Acteur acteur) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable : " + id));
        if (!acteur.interne() && !n.getDestinataireId().equals(acteur.userId())) {
            throw new ForbiddenException("Accès refusé à cette notification");
        }
        n.setLue(true);
        return NotificationResponse.from(repository.save(n));
    }

    // Marque comme lues toutes les notifications non lues de l'utilisateur
    public CompteurResponse toutMarquerLu(Acteur acteur) {
        if (acteur.userId() == null) {
            throw new ForbiddenException("Identité de l'utilisateur absente");
        }
        List<Notification> nonLues = repository.findByDestinataireIdAndLueFalse(acteur.userId());
        nonLues.forEach(n -> n.setLue(true));
        repository.saveAll(nonLues);
        return new CompteurResponse(0);
    }
}
