# Vault Password Manager LLD (Interview Version)

A lightweight **Google Password Manager–style** vault: master **username + password** are used
only for **authentication**. Site passwords are stored with **separate cryptography**. Plain
metadata enables **autofill suggestions** on matching websites.

---

## Two Keys, Two Jobs (Important)

| Layer | Purpose | What is stored / used |
|-------|---------|------------------------|
| **Authentication** | Prove the customer is who they say they are | Username + **password hash** (SHA-256 demo; bcrypt/Argon2 in production). Master password never stored in plaintext. |
| **Encryption** | Protect site passwords at rest | **Vault encryption key** derived via PBKDF2(master password, per-user salt). Only lives in memory after unlock. |
| **Autofill index** | Match saved logins to the current website | Domain, site URL, title, login username stored **in plaintext** so the extension can search fast without decrypting every row. |

Master password ≠ encryption key. Auth verifies login; KDF produces the key that encrypts site passwords.

```text
Customer enters:  username + masterPassword
                         │
            ┌────────────┴────────────┐
            ▼                         ▼
     AUTH PATH                  CRYPTO PATH
  hash(masterPassword)      PBKDF2(masterPassword, vaultSalt)
  compare to stored hash      → vaultEncryptionKey (in RAM only)
            │                         │
            ▼                         ▼
     Login allowed?            encrypt/decrypt site passwords
```

---

## What Is Stored in the Database

```text
users
├── username            (plain)   alice
├── password_hash       (plain)   SHA-256(authSalt + masterPassword)   ← auth only
├── auth_salt           (plain)   random 16 bytes                      ← login verification
└── vault_salt          (plain)   random 16 bytes                      ← input to PBKDF2

credentials
├── id                  (plain)   cred-github
├── title               (plain)   GitHub                           ← shown in autofill UI
├── domain              (plain)   github.com                       ← autofill lookup key
├── site_url            (plain)   https://github.com/login
├── login_username      (plain)   alice@example.com                ← fill username field
├── encryption_version  (plain)   xor-v1 | aes-gcm-v1              ← which algorithm encrypted this row
└── encrypted_password  (cipher)  strategy(vaultKey, "site-pass")  ← only secret field encrypted
```

Why some fields are plain: Google Password Manager and similar products index by **registrable
domain** so the browser extension can instantly suggest `github.com` logins when you visit
GitHub — without decrypting the entire vault on every keystroke.

Trade-off (document in interview): metadata leakage vs UX. Mitigation: encrypt metadata in
zero-knowledge designs; accept plain domain/username for lightweight vaults.

---

## Customer Journeys & Data Flow

### Journey 1 — First-time signup

```text
Customer                    App / Extension              Backend / Vault
   │                              │                            │
   │  Create account              │                            │
   │  username: alice             │                            │
   │  masterPassword: ****        │                            │
   │ ─────────────────────────► │                            │
   │                              │  generate authSalt, vaultSalt
   │                              │  passwordHash = hash(pw, authSalt)
   │                              │ ─────────────────────────► │
   │                              │                            │ save UserAuthRecord
   │                              │ ◄───────────────────────── │
   │  "Account created"           │                            │
   │ ◄─────────────────────────── │                            │
```

**Data written:** `users` row only. No site credentials yet.

---

### Journey 2 — Login / unlock vault

```text
Customer                    Browser Extension            VaultService
   │                              │                            │
   │  username + masterPassword   │                            │
   │ ─────────────────────────► │  unlock(username, pw)      │
   │                              │ ─────────────────────────► │
   │                              │                            │ 1. load UserAuthRecord
   │                              │                            │ 2. verify hash(pw) == passwordHash
   │                              │                            │ 3. vaultKey = PBKDF2(pw, vaultSalt)
   │                              │                            │ 4. store vaultKey in VaultSessionStore (server memory)
   │                              │                            │ 5. return VaultSession(sessionToken, username)  ← no key exposed
   │                              │ ◄───────────────────────── │
   │  Vault unlocked              │  client holds opaque token │
   │ ◄─────────────────────────── │  only                      │
```

**Customer sees:** vault opens.  
**System does:** auth check, then derives encryption key. Master password is **not** kept as the encryption key.

---

### Journey 3 — Save a password (first visit to a site)

```text
Customer visits github.com and logs in
   │
   ▼
Extension detects login form filled
   │
   ▼
"Save password for github.com?"  →  Customer clicks Save
   │
   ▼
saveCredential(
  title: GitHub,
  domain: github.com,
  siteUrl: https://github.com/login,
  loginUsername: alice@example.com,
  password: github-password-123        ← site password (not master password)
)
   │
   ▼
encryptedPassword = strategyFor(systemDefault).encrypt(vaultKey, "github-password-123")
encryption_version = systemDefault   ← e.g. xor-v1 today, aes-gcm-v1 after upgrade
   │
   ▼
DB row: domain + username plain, password field encrypted + version tag
```

**Customer sees:** "Password saved."  
**Data flow:** only `encrypted_password` uses vault cryptography; domain/username stored for future autofill.

---

### Journey 4 — Autofill suggestion (return visit)

```text
Customer opens https://github.com/login
   │
   ▼
Extension reads current URL → extractDomain() → "github.com"
   │
   ▼
suggestForUrl(session, "https://github.com/login")
   │
   ▼
repository.findByDomain("github.com")     ← fast index lookup, no full-table decrypt
   │
   ▼
for each match:
  strategy = registry.get(credential.encryption_version)
  decrypt(encrypted_password, vaultKey) using that strategy
   │
   ▼
return AutofillSuggestion(title, loginUsername, password)
   │
   ▼
Extension shows:  "GitHub — alice@example.com"  [Fill]
   │
   ▼
Customer clicks Fill → username + site password injected into form
```

**Customer sees:** one-click autofill like Google Password Manager.  
**Why it works:** `domain` column indexed in plaintext; decrypt only matching rows.

---

### Journey 5 — Change master password (key rotation)

```text
Customer: Settings → Change master password
  oldPassword: master123
  newPassword: master456
   │
   ▼
rotateMasterPassword("alice", oldPassword, newPassword)
   │
   ├─ authenticate with oldPassword (auth path)
   ├─ oldVaultKey = PBKDF2(oldPassword, vaultSalt)
   ├─ newVaultKey = PBKDF2(newPassword, vaultSalt)
   │
   ├─ for each credential:
   │     strategy = registry.get(credential.encryption_version)
   │     sitePass = strategy.decrypt(encrypted_password, oldVaultKey)
   │     encrypted_password = strategy.encrypt(sitePass, newVaultKey)
   │     (encryption_version unchanged, domain/username/title unchanged)
   │
   └─ update passwordHash for new master password
   │
   ▼
Customer continues using GitHub/Netflix passwords unchanged
Next login uses master456 only
```

**Customer sees:** same saved logins, new master password.  
**System does:** re-encrypt only `encrypted_password` columns; autofill metadata untouched.

---

### Journey 7 — System upgrades encryption algorithm (no customer action)

Triggered by a **deploy / admin job**, not by the customer. Example: move from `xor-v1` to `aes-gcm-v1`.

```text
Ops / system on new release
   │
   ▼
selectSystemEncryptionStrategy("aes-gcm-v1")
   │   └── VaultEncryptionPolicy picks new default for NEW saves
   │
   ▼
migrateAllCredentialsToDefaultStrategy(unlockedSession)
   │
   ├─ for each credential where encryption_version != "aes-gcm-v1":
   │     oldStrategy = registry.get(credential.encryption_version)
   │     newStrategy = registry.get("aes-gcm-v1")
   │     sitePass = oldStrategy.decrypt(vaultKey, encrypted_password)
   │     encrypted_password = newStrategy.encrypt(vaultKey, sitePass)
   │     encryption_version = "aes-gcm-v1"
   │
   ▼
Customer opens vault → same GitHub / Netflix passwords
Autofill still works → plaintext site passwords never changed
Only ciphertext + version tag changed in DB
```

**Before migration**

```text
cred-github | encryption_version: xor-v1     | encrypted_password: XOR(vaultKey, "github-pass")
cred-netflix| encryption_version: xor-v1     | encrypted_password: XOR(vaultKey, "netflix-pass")
System default for new saves: xor-v1
```

**After migration**

```text
cred-github | encryption_version: aes-gcm-v1 | encrypted_password: AES(vaultKey, "github-pass")
cred-netflix| encryption_version: aes-gcm-v1 | encrypted_password: AES(vaultKey, "netflix-pass")
System default for new saves: aes-gcm-v1
Site passwords still: github-pass, netflix-pass   ← customer unchanged
```

**Who decides the algorithm?**

| Actor | Role |
|-------|------|
| **Customer** | Never picks cipher — only master username/password |
| **System (`VaultEncryptionPolicy`)** | Holds current default strategy for new credentials |
| **`EncryptionStrategyRegistry`** | Maps version string → implementation (`xor-v1`, `aes-gcm-v1`) |
| **Each DB row (`encryption_version`)** | Records which strategy encrypted that row |

**At read time:** load row → read `encryption_version` → registry picks correct strategy → decrypt.

---

### Journey 6 — Lock / logout

```text
Customer closes browser or clicks Lock
   │
   ▼
Extension clears session via lock(session)
   │
   ▼
VaultSessionStore removes sessionToken → vaultKey mapping from memory
```

---

## Client API

```java
VaultService vault = VaultService.createDefault();

// Journey 2: login — client receives opaque session token, not the vault key
VaultSession session = vault.unlock("alice", "master123");

// Journey 6: lock — key wiped from server-side session store
vault.lock(session);

// Journey 3: save site login
vault.saveCredential(session, new Credential(
    "cred-github", "GitHub", "github.com",
    "https://github.com/login", "alice@example.com", "github-password-123"));

// Journey 4: autofill on return visit
List<AutofillSuggestion> suggestions =
    vault.suggestForUrl(session, "https://github.com/login");

// Journey 5: rotate master password
vault.rotateMasterPassword("alice", "master123", "master456");

// Journey 7: system upgrades encryption algorithm (internal — not a user setting)
vault.selectSystemEncryptionStrategy("aes-gcm-v1");
vault.migrateAllCredentialsToDefaultStrategy(session);
```

---

## Class Diagram

```text
VaultService (Facade)
    ├── AuthService                 → username/password verification only
    ├── VaultSessionStore           → sessionToken → vaultKey (server memory, never sent to client)
    ├── VaultKeyDeriver             → PBKDF2 → vaultEncryptionKey
    ├── VaultEncryptionPolicy       → system picks default strategy
    ├── EncryptionStrategyRegistry  → version → EncryptionStrategy impl
    └── CredentialRepository        → store + findByDomain (autofill index)

DomainMatcher              → extractDomain(), matches URLs to saved domain
AutofillSuggestion         → what the extension shows in the dropdown
```

---

## Design Patterns

| Pattern | Where | Interview line |
|---------|-------|----------------|
| **Strategy** | `EncryptionStrategy`, `VaultKeyDeriver` | Swap XOR → AES, PBKDF2 → Argon2 without changing service |
| **Repository** | `CredentialRepository` | In-memory today, Postgres tomorrow |
| **Facade** | `VaultService` | Extension calls one API: unlock, save, suggest |

---

## SOLID (Quick Talking Points)

| Principle | Example in this design |
|-----------|------------------------|
| **S** | `AuthService` only verifies login; `VaultKeyDeriver` only derives keys |
| **O** | New encryption algorithm = new `EncryptionStrategy` impl |
| **L** | Any `CredentialRepository` works in `VaultServiceImpl` |
| **I** | `AuthService` and `CredentialRepository` are separate interfaces |
| **D** | `VaultServiceImpl` depends on interfaces, not concrete classes |

---

## File Structure

```text
vault-password-manager
└── src/main/java/vaultpassword
    ├── Demo.java
    ├── auth
    │   ├── AuthService.java
    │   ├── DefaultAuthService.java
    │   ├── InMemoryUserAuthRepository.java
    │   ├── UserAuthRecord.java
    │   └── UserAuthRepository.java
    ├── crypto
    │   ├── AesGcmEncryptionStrategy.java
    │   ├── EncryptionStrategy.java
    │   ├── EncryptionStrategyRegistry.java
    │   ├── Pbkdf2VaultKeyDeriver.java
    │   ├── VaultEncryptionPolicy.java
    │   ├── VaultKeyDeriver.java
    │   └── XorEncryptionStrategy.java
    ├── model
    │   ├── AutofillSuggestion.java
    │   ├── Credential.java
    │   ├── StoredCredential.java
    │   └── VaultSession.java
    ├── repository
    │   ├── CredentialRepository.java
    │   └── InMemoryCredentialRepository.java
    ├── service
    │   ├── InMemoryVaultSessionStore.java
    │   ├── VaultService.java
    │   ├── VaultServiceImpl.java
    │   └── VaultSessionStore.java
    └── util
        └── DomainMatcher.java
```

---

## Common Interview Follow-ups

**Q: Why isn't the master password used directly to encrypt site passwords?**  
A: Auth and crypto serve different purposes. If we only hashed the password for login, we'd still need a derived key for encryption. Separation lets us rotate master password, upgrade KDF, and audit login independently.

**Q: Why is domain stored in plaintext?**  
A: Autofill must match `github.com` in milliseconds. Decrypting every credential on each page load is too slow. Production systems either accept this trade-off or use encrypted search indexes.

**Q: What if the DB is stolen?**  
A: Attacker gets encrypted site passwords + password hash. Without the master password they cannot derive `vaultKey`. Offline brute-force on hash is the threat — use bcrypt/Argon2 in production.

**Q: How is this like Google Password Manager?**  
A: Unlock once → key in memory → save logins with site metadata → suggest by URL/domain → fill forms. Same journey; Google adds sync, hardware security modules, and breach alerts.

**Q: How do you know which encryption strategy encrypted a credential?**  
A: Each row stores `encryption_version`. On read, `EncryptionStrategyRegistry` picks the matching implementation. The system sets the default for new saves via `VaultEncryptionPolicy`.

**Q: How do you upgrade from XOR to AES without breaking saved passwords?**  
A: See Journey 7 — while vault is unlocked, decrypt with old strategy, re-encrypt with new strategy, update `encryption_version`. Site password plaintext never changes.

---

## Running the Demo

```bash
javac -d /tmp/vault-password-manager-classes $(rg --files vault-password-manager/src/main/java -g '*.java')
java -cp /tmp/vault-password-manager-classes vaultpassword.Demo
```

```bash
javac -d /tmp/vault-password-manager-classes $(rg --files vault-password-manager/src/main/java vault-password-manager/src/test/java -g '*.java')
java -cp /tmp/vault-password-manager-classes vaultpassword.VaultPasswordManagerTest
```
