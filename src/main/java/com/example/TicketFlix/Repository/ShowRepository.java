package com.example.TicketFlix.repository;

import com.example.TicketFlix.models.Show;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShowRepository extends JpaRepository<Show,Integer> {
}
