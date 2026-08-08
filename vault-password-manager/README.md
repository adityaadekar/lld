# Vault Password Manager LLD (Interview Version)

A simple password vault you can **design in ~30 minutes** and **discuss in a 1-hour interview**.

## Problem Statement

Design a vault where a user can:

1. Unlock with a master password
2. Store a secret (password / API key)
3. Retrieve a secret later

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
```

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

**Q: How would you rotate a secret?**  
A: Add `updateSecret(id, newValue)` — load, re-encrypt, save with same id.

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
