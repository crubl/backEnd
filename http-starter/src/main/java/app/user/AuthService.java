package app.user;

import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserService userService;

    public AuthService(UserService userService) {
        this.userService = userService;
    }

    public AppUser register(String username, String rawPassword) {
        return userService.create(username, rawPassword, AppUser.Role.USER);
    }
}
