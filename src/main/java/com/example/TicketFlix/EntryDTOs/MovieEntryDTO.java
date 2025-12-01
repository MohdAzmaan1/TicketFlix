package com.example.TicketFlix.entrydtos;

import com.example.TicketFlix.genres.Genre;
import com.example.TicketFlix.genres.Language;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MovieEntryDTO {

    private String movieName;

    private double rating;

    private double duration;

    private Genre genre;

    private Language language;
}
