package app.player;

import java.util.List;

public record PlayerDataTransObj(
        Long id,
        String name,
        long exp,
        String type,
        String ownerUsername,
        List<RegistrationDto> registrations
)
{
    public record RegistrationDto(Long id, Long tournamentId, String tournamentName) {}
}