package com.example.TicketFlix.convertors;

import com.example.TicketFlix.entrydtos.MovieEntryDTO;
import com.example.TicketFlix.models.Movie;

public class MovieConvertor {

    public static Movie convertDtoToEntity(MovieEntryDTO movieEntryDTO){
        return Movie.builder().movieName(movieEntryDTO.getMovieName()).genre(movieEntryDTO.getGenre()).language(movieEntryDTO.getLanguage()).duration(movieEntryDTO.getDuration())
                .rating(movieEntryDTO.getRating()).duration(movieEntryDTO.getDuration()).trending(false).build();
    }

    public static MovieEntryDTO convertEntityToDto(Movie movie){
        return MovieEntryDTO.builder()
                .movieName(movie.getMovieName())
                .genre(movie.getGenre())
                .language(movie.getLanguage())
                .duration(movie.getDuration())
                .rating(movie.getRating())
                .build();
    }
}
