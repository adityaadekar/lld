package vaultpassword.auth;

public interface AuthService {
    UserAuthRecord authenticate(String username, String masterPassword);

    UserAuthRecord register(String username, String masterPassword);

    void updatePasswordHash(String username, String masterPassword);
}
