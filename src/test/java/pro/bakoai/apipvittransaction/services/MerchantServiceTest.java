package pro.bakoai.apipvittransaction.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import pro.bakoai.apipvittransaction.entities.Merchant;
import pro.bakoai.apipvittransaction.entities.User;
import pro.bakoai.apipvittransaction.event.AlertNotificationEvent;
import pro.bakoai.apipvittransaction.repositories.MerchantRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MerchantServiceTest {

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private MerchantService merchantService;

    @Test
    void shouldSendWarningToInactiveMerchantExactly14DaysBeforeDeactivation() {
        // Given
        int inactivityThreshold = 90;
        int daysBeforeDeactivation = 15;
        int daysInactive = inactivityThreshold - daysBeforeDeactivation;

        LocalDateTime expectedLimitDate = LocalDateTime.now().minusDays(daysInactive);

        Merchant merchant = new Merchant();
        User owner = new User();
        owner.setFirstName("Jean");
        owner.setLastName("Mabiala");
        owner.setEmail("jean@example.com");
        owner.setLastLoginAt(LocalDate.of(2025, Month.MARCH, 15).atStartOfDay());
        merchant.setOwner(owner);

        when(merchantRepository.findInactiveMerchantsExactlySince(any()))
                .thenReturn(List.of(merchant));

        // When
        merchantService.sendWarningForExactDay(inactivityThreshold, daysBeforeDeactivation);

        // Then
        verify(merchantRepository).findInactiveMerchantsExactlySince(argThat(date ->
                ChronoUnit.DAYS.between(date, expectedLimitDate) <= 1
        ));

        verify(eventPublisher).publishEvent(argThat(event ->
            event instanceof AlertNotificationEvent &&
            ((AlertNotificationEvent) event).getNotification().getRecipients().equals("jean@example.com")
        ));
    }

    @Test
    void shouldDeactivateMerchantsAfter90DaysInactivity() {
        // Given
        int inactivityDays = 90;
        LocalDateTime expectedLimitDate = LocalDateTime.now().minusDays(inactivityDays);

        Merchant merchant = new Merchant();
        User owner = new User();
        owner.setFirstName("Mimi");
        owner.setLastName("Tchoumba");
        owner.setEmail("mimi@example.com");
        merchant.setOwner(owner);

        when(merchantRepository.findInactiveMerchantsExactlySince(any()))
                .thenReturn(List.of(merchant));

        // When
        merchantService.deactivateMerchants(inactivityDays);

        // Then
        verify(merchantRepository).deactivateMerchantsNotActiveSince(argThat(date ->
                ChronoUnit.DAYS.between(date, expectedLimitDate) <= 1
        ));

        verify(eventPublisher).publishEvent(any(AlertNotificationEvent.class));
    }
}
