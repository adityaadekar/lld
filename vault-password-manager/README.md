# Vault Password Manager LLD (Interview Version)

A simple password vault you can **design in ~30 minutes** and **discuss in a 1-hour interview**.

## Problem Statement

Design a vault where a user can:

1. Unlock with a master password
2. Store a secret (password / API key)
3. Retrieve a secret later
4. Rotate the master password without breaking stored secrets

Secrets must be **encrypted at rest**.

## What to Code in 20–30 Minutes

Focus on these 3 classes/interfaces first:

| Order | Class | Time | Why |
|-------|-------|------|-----|
| 1 | `SecretRepository` + `InMemorySecretRepository` | 5 min | Persistence abstraction |
| 2 | `EncryptionStrategy` + `XorEncryptionStrategy` | 5 min | Swappable encryption |
| 3 | `VaultService` + `VaultServiceImpl` | 15 min | Orchestrates unlock/store/get |

Everything else (`Secret`, `StoredSecret`, `Demo`) is small supporting code.

## Client API

```java
VaultService vault = VaultService.createDefault();

vault.unlock("master123");
vault.addSecret("github", "GitHub", "ghp_demo_token");

Secret secret = vault.getSecret("github");
System.out.println(secret.value());

// Change master password — secrets stay the same for the customer
vault.rotateMasterPassword("master123", "master456");
```

## Master Password / Key Rotation

When a customer changes their master password, **stored secrets must not break**. The
customer still sees the same GitHub token and DB password — only the **encryption key**
changes underneath.

### What the customer experiences

| Step | Customer action | What they see |
|------|-----------------|---------------|
| 1 | Unlock with old password | Vault opens, secrets load normally |
| 2 | Choose "Change master password" | Enters old + new password |
| 3 | Continue using vault | Same secrets, no re-entry needed |
| 4 | Next login | Uses **new** password only |

No secret values change. No manual copy-paste of passwords.

### What happens internally

```text
rotateMasterPassword(oldPassword, newPassword)

1. Validate oldPassword matches current master password
2. For each StoredSecret in repository:
     plaintext      = decrypt(stored.encryptedValue, oldPassword)
     reencrypted    = encrypt(plaintext, newPassword)
     repository.save(id, name, reencrypted)
3. Update currentMasterPassword = newPassword
4. If vault session is open, update in-memory encryptionKey = newPassword
```

```text
Before rotation (master = "master123")
  github  → encrypt("ghp_token", "master123") → "xK9..."
  db      → encrypt("db-pass",   "master123") → "mQ2..."

After rotateMasterPassword("master123", "master456")
  github  → encrypt("ghp_token", "master456") → "pL7..."   ← new ciphertext
  db      → encrypt("db-pass",   "master456") → "nR4..."   ← new ciphertext

Customer still reads: ghp_token, db-pass  (unchanged plaintext)
```

### Why this is safe for the customer

- **Atomic from their view:** rotation runs while vault is unlocked; session stays open.
- **Old password stops working** after rotation — only the new password can unlock.
- **All secrets re-encrypted in one pass** — no secret left behind on the old key.
- **Production extras** (not in demo): DB transaction, rollback on failure, audit log.

### Interview one-liner

*"We decrypt every secret with the old key and re-encrypt with the new key in one
operation. The customer keeps the same passwords inside the vault; only the master
encryption key rotates."*

## Class Diagram (Keep It This Small)

```text
VaultService
    └── uses → SecretRepository (interface)
    └── uses → EncryptionStrategy (interface)

InMemorySecretRepository implements SecretRepository
XorEncryptionStrategy implements EncryptionStrategy
```

## Design Patterns (Only 2–3 — Easy to Explain)

### 1. Strategy — Encryption

`EncryptionStrategy` lets you swap algorithms without changing `VaultService`.

- Demo: `XorEncryptionStrategy` (simple, fast to write on a whiteboard)
- Production follow-up: `AesEncryptionStrategy`

**Interview line:** *"Encryption can change, so I extracted it behind an interface."*

### 2. Repository — Storage

`SecretRepository` hides where secrets live.

- Demo: `InMemorySecretRepository`
- Production follow-up: `DatabaseSecretRepository`

**Interview line:** *"Today it's a HashMap; tomorrow it's Postgres — service code stays the same."*

### 3. Facade — VaultService

`VaultService` is the single entry point. Client code never touches encryption or storage directly.

**Interview line:** *"The client just unlocks and reads/writes secrets."*

## SOLID (Quick Talking Points)

| Principle | How this design shows it |
|-----------|--------------------------|
| **S** — Single Responsibility | Repository stores, Strategy encrypts, Service orchestrates |
| **O** — Open/Closed | Add new encryption/storage by implementing interfaces |
| **L** — Liskov Substitution | Any `SecretRepository` impl works in `VaultService` |
| **I** — Interface Segregation | Small interfaces: save/find and encrypt/decrypt only |
| **D** — Dependency Inversion | `VaultService` depends on interfaces, not concrete classes |

## Main Flow

```text
unlock(masterPassword)
  → validate password
  → set encryption key in memory

addSecret(id, name, value)
  → encrypt(value)
  → repository.save(StoredSecret)

getSecret(id)
  → repository.findById(id)
  → decrypt(encryptedValue)
  → return Secret

rotateMasterPassword(oldPassword, newPassword)
  → validate oldPassword
  → for each secret: decrypt with old, re-encrypt with new, save
  → update master password (and active session key if unlocked)
```

## File Structure

```text
vault-password-manager
└── src/main/java/vaultpassword
    ├── Demo.java
    ├── crypto
    │   ├── EncryptionStrategy.java
    │   └── XorEncryptionStrategy.java
    ├── model
    │   ├── Secret.java
    │   └── StoredSecret.java
    ├── repository
    │   ├── InMemorySecretRepository.java
    │   └── SecretRepository.java
    └── service
        ├── VaultService.java
        └── VaultServiceImpl.java
```

## Common Interview Follow-ups

**Q: How do you handle a wrong master password?**  
A: `unlock()` throws if password doesn't match. Vault stays locked.

**Q: What if someone reads memory / database directly?**  
A: They only see encrypted values. Without the master password, decryption fails.

**Q: How would you add audit logs?**  
A: Observer pattern — publish events from `VaultService` on store/get. (Extension, not required in 30 min.)

**Q: How would you add role-based access?**  
A: Decorator around `SecretRepository` that checks permissions before read/write.

**Q: How would you rotate an individual secret value?**  
A: Add `updateSecret(id, newValue)` — load, re-encrypt with current master key, save.

**Q: How does master password rotation work?**  
A: See [Master Password / Key Rotation](#master-password--key-rotation) — re-encrypt all secrets from old key to new key; customer sees no change in stored passwords.

**Q: Why XOR in the demo and not AES?**  
A: XOR is enough to show the Strategy pattern in an interview. Mention AES-GCM for production.

## Running the Demo

From the repository root:

```bash
javac -d /tmp/vault-password-manager-classes $(rg --files vault-password-manager/src/main/java -g '*.java')
java -cp /tmp/vault-password-manager-classes vaultpassword.Demo
```

Run tests:

```bash
javac -d /tmp/vault-password-manager-classes $(rg --files vault-password-manager/src/main/java vault-password-manager/src/test/java -g '*.java')
java -cp /tmp/vault-password-manager-classes vaultpassword.VaultPasswordManagerTest
```
