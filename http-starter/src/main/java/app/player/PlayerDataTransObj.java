package app.player;

import java.util.List;

public record PlayerDto(
        Long id,
        String name,
        long exp,
        String type,
        List<RegistrationDto> registrations
)
{
    public record RegistrationDto(Long id, Long tournamentId, String tournamentName) {}
}