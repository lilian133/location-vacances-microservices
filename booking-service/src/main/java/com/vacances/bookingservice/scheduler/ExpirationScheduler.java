package com.vacances.bookingservice.scheduler;

import com.vacances.bookingservice.service.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpirationScheduler {

    private final ReservationService reservationService;

    @Scheduled(fixedDelayString = "${booking.expiration-check-ms:60000}")
    public void expirerLesReservationsImpayees() {
        int nombre = reservationService.expirerReservations();
        if (nombre > 0) {
            log.info("{} réservation(s) expirée(s) et libérée(s)", nombre);
        }
    }
}
