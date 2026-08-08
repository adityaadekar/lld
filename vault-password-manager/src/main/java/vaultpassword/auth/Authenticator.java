package vaultpassword.auth;

import vaultpassword.model.VaultSession;

public interface Authenticator {
    VaultSession authenticate(Credentials credentials);
}
