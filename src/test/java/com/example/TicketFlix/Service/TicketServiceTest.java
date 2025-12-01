package com.example.TicketFlix.service;

import com.example.TicketFlix.entrydtos.DeleteTicketEntryDTO;
import com.example.TicketFlix.entrydtos.TicketEntryDTO;
import com.example.TicketFlix.exception.BusinessException;
import com.example.TicketFlix.exception.ConcurrencyException;
import com.example.TicketFlix.exception.ResourceNotFoundException;
import com.example.TicketFlix.exception.ValidationException;
import com.example.TicketFlix.kafka.KafkaProducerService;
import com.example.TicketFlix.models.Show;
import com.example.TicketFlix.models.ShowSeat;
import com.example.TicketFlix.models.Ticket;
import com.example.TicketFlix.repository.ShowRepository;
import com.example.TicketFlix.repository.TicketRepository;
import com.example.TicketFlix.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private ShowRepository showRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private RedisService redisService;

    @Mock
    private KafkaProducerService kafkaProducerService;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private RLock rLock;

    @InjectMocks
    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        // Set values for @Value fields
        ReflectionTestUtils.setField(ticketService, "lockWaitTime", 10L);
        ReflectionTestUtils.setField(ticketService, "lockLeaseTime", 30L);
    }

    @Test
    void addTicket_Success() throws Exception {
        // Arrange
        TicketEntryDTO request = new TicketEntryDTO();
        request.setUserId(1);
        request.setShowId(1);
        request.setRequestedSeats(Arrays.asList("A1", "A2"));

        Show show = new Show();
        ShowSeat seat1 = new ShowSeat();
        seat1.setSeatNumber("A1");
        seat1.setBooked(false);
        ShowSeat seat2 = new ShowSeat();
        seat2.setSeatNumber("A2");
        seat2.setBooked(false);
        show.setListOfShowSeats(Arrays.asList(seat1, seat2));

        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(rLock.isHeldByCurrentThread()).thenReturn(true); // Fix: Ensure unlock is called
        when(showRepository.findById(1)).thenReturn(Optional.of(show));

        // Act
        String result = ticketService.addTicket(request);

        // Assert
        assertEquals("Ticket booking request submitted successfully. You will receive confirmation shortly.", result);
        verify(kafkaProducerService, times(1)).publishTicketBookingRequest(eq(request), eq(true));
        verify(rLock, atLeastOnce()).unlock();
    }

    @Test
    void addTicket_ValidationException_InvalidRequest() {
        assertThrows(ValidationException.class, () -> ticketService.addTicket(null));
    }

    @Test
    void addTicket_ConcurrencyException_LockFailure() throws Exception {
        // Arrange
        TicketEntryDTO request = new TicketEntryDTO();
        request.setUserId(1);
        request.setShowId(1);
        request.setRequestedSeats(Collections.singletonList("A1"));

        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(false);

        // Act & Assert
        assertThrows(ConcurrencyException.class, () -> ticketService.addTicket(request));
    }

    @Test
    void addTicket_BusinessException_SeatNotAvailable() throws Exception {
        // Arrange
        TicketEntryDTO request = new TicketEntryDTO();
        request.setUserId(1);
        request.setShowId(1);
        request.setRequestedSeats(Collections.singletonList("A1"));

        Show show = new Show();
        ShowSeat seat1 = new ShowSeat();
        seat1.setSeatNumber("A1");
        seat1.setBooked(true); // Seat already booked
        show.setListOfShowSeats(Collections.singletonList(seat1));

        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(rLock.isHeldByCurrentThread()).thenReturn(true); // Fix: Ensure unlock is called
        when(showRepository.findById(1)).thenReturn(Optional.of(show));

        // Act & Assert
        assertThrows(BusinessException.class, () -> ticketService.addTicket(request));
        verify(rLock, atLeastOnce()).unlock();
    }

    @Test
    void cancelTicket_Success() throws Exception {
        // Arrange
        DeleteTicketEntryDTO request = new DeleteTicketEntryDTO();
        request.setTicketId(1);

        Ticket ticket = new Ticket();
        ticket.setTicketId("1");

        when(ticketRepository.findById(1)).thenReturn(Optional.of(ticket));

        // Act
        String result = ticketService.cancelTicket(request);

        // Assert
        assertEquals("Ticket cancellation request submitted successfully. You will receive confirmation shortly.",
                result);
        verify(kafkaProducerService, times(1)).publishTicketCancellationRequest(1);
    }

    @Test
    void cancelTicket_ResourceNotFound() {
        // Arrange
        DeleteTicketEntryDTO request = new DeleteTicketEntryDTO();
        request.setTicketId(1);

        when(ticketRepository.findById(1)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> ticketService.cancelTicket(request));
    }
}
