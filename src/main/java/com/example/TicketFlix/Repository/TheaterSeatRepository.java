package com.example.TicketFlix.repository;

import com.example.TicketFlix.models.TheaterSeats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TheaterSeatRepository extends JpaRepository<TheaterSeats, Integer> {

}
