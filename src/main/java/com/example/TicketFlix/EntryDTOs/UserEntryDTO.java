package com.example.TicketFlix.entrydtos;

import com.example.TicketFlix.models.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserEntryDTO {

    private String name;

    private int age;

    private String email;

    private String address;

    private String mobileNumber;

    private String password;

    private User.UserRole role;
}
