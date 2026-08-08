# Vault Password Manager LLD

This folder contains a low-level design for a password vault service inspired by
products like HashiCorp Vault and consumer password managers. Secrets are encrypted
at rest, unlocked with a master password, and every sensitive operation emits an
audit event.

## Goals

- Store, retrieve, rotate, and delete encrypted secrets behind a small client API.
- Unlock the vault with master-password authentication and role-based access.
- Use the Strategy pattern for encryption and key derivation so algorithms can be swapped.
- Use the Repository pattern so storage can move from in-memory to database or cloud.
- Use the Command pattern so vault operations stay isolated and composable.
- Use the Observer pattern for audit logging on unlock, read, write, rotate, and deny events.
- Use the Decorator pattern to enforce read/write policies without changing storage code.
- Use the Builder pattern for constructing `SecretEntry` instances safely.

## Client API

Application/client code should stay small. It gets a configured `VaultService`,
unlocks the vault, and performs secret operations:

```java
VaultService vault = VaultService.createDefault();

VaultSession session = vault.unlock(
    new Credentials("alice", "vault-master-password".toCharArray())
);

vault.storeSecret(
    session,
    SecretEntries.password("sec-github", "GitHub", "ghp_demo_token_123")
);

SecretEntry secret = vault.retrieveSecret(session, "sec-github");
```

The service hides authentication wiring, encryption, repository selection, access
control decoration, command execution, and audit publishing. `DefaultVaultService`
is package-internal wiring behind the public `VaultService` interface.

## Design Patterns Used

### Strategy

Behavior that varies by algorithm is extracted behind interfaces:

- `EncryptionStrategy` with `AesGcmEncryptionStrategy`
- `KeyDerivationStrategy` with `Pbkdf2KeyDerivationStrategy`

New algorithms can be added without modifying vault commands or the service facade.

### Repository

`SecretRepository` abstracts secret persistence. `InMemorySecretRepository`
stores encrypted payloads in memory for the demo. A future `JdbcSecretRepository`
or `S3SecretRepository` can be plugged in without changing business logic.

### Command

Each vault operation is a command object:

- `StoreSecretCommand`
- `RetrieveSecretCommand`
- `RotateSecretCommand`

`VaultService` delegates to commands so operation steps stay cohesive and testable.

### Observer

`AuditPublisher` notifies registered `AuditListener` instances when sensitive
events occur. `ConsoleAuditListener` prints audit records for the demo.

Tracked events include vault unlock, secret store/retrieve/rotate/delete, and
access denial.

### Decorator

`AccessControlledSecretRepository` wraps any `SecretRepository` and enforces
`AccessPolicy` rules before reads or writes reach the underlying store.

### Builder

`SecretEntry.Builder` and the `SecretEntries` factory keep secret construction
readable and avoid telescoping constructors.

## SOLID Principles

### Single Responsibility

Each class has one reason to change:

- `MasterPasswordAuthenticator` handles authentication only.
- `AesGcmEncryptionStrategy` handles encryption only.
- `InMemorySecretRepository` handles persistence only.
- `ConsoleAuditListener` handles audit output only.

### Open/Closed

The design is open for extension and closed for modification:

- Add a new encryption strategy by implementing `EncryptionStrategy`.
- Add a new storage backend by implementing `SecretRepository`.
- Add a new audit sink by registering another `AuditListener`.

### Liskov Substitution

Any implementation of `SecretRepository`, `EncryptionStrategy`, or
`Authenticator` can replace the default demo implementations without breaking
callers.

### Interface Segregation

Behavioral contracts stay small and focused:

- `SecretRepository` exposes save/find/delete only.
- `EncryptionStrategy` exposes encrypt/decrypt only.
- `AuditListener` exposes a single event callback.

Clients depend only on the methods they use.

### Dependency Inversion

High-level modules depend on abstractions, not concrete classes:

- `DefaultVaultService` depends on `Authenticator`, `SecretRepository`,
  `EncryptionStrategy`, and `AuditPublisher`.
- Commands depend on repository and crypto interfaces rather than concrete types.

## Class Structure

```text
vault-password-manager
└── src/main/java/vaultpassword
    ├── Demo.java
    ├── auth
    │   ├── Authenticator.java
    │   ├── AuthenticationException.java
    │   ├── Credentials.java
    │   └── MasterPasswordAuthenticator.java
    ├── command
    │   ├── RetrieveSecretCommand.java
    │   ├── RotateSecretCommand.java
    │   ├── StoreSecretCommand.java
    │   └── VaultCommand.java
    ├── crypto
    │   ├── AesGcmEncryptionStrategy.java
    │   ├── EncryptionStrategy.java
    │   ├── KeyDerivationStrategy.java
    │   └── Pbkdf2KeyDerivationStrategy.java
    ├── decorator
    │   └── AccessControlledSecretRepository.java
    ├── model
    │   ├── AccessPolicy.java
    │   ├── EncryptedSecret.java
    │   ├── SecretEntries.java
    │   ├── SecretEntry.java
    │   ├── SecretMetadata.java
    │   └── VaultSession.java
    ├── observer
    │   ├── AuditEvent.java
    │   ├── AuditEventType.java
    │   ├── AuditListener.java
    │   ├── AuditPublisher.java
    │   └── ConsoleAuditListener.java
    ├── repository
    │   ├── InMemorySecretRepository.java
    │   └── SecretRepository.java
    └── service
        ├── DefaultVaultService.java
        └── VaultService.java
```

## Main Flow

1. Client code obtains a configured `VaultService`.
2. Client code unlocks the vault with `Credentials`.
3. The authenticator derives an encryption key and returns a `VaultSession`.
4. Client code stores or retrieves secrets through the service API.
5. The service wraps the repository with access-control decoration.
6. A command encrypts or decrypts the secret and persists the result.
7. Audit listeners record the operation.

## Access Policies

| Policy | Read | Write |
|--------|------|-------|
| OWNER  | Yes  | Yes   |
| EDITOR | Yes  | Yes   |
| VIEWER | Yes  | No    |

The demo ships with:

- `alice` as `OWNER`
- `bob` as `VIEWER`

Both users share the demo master password `vault-master-password`.

## Running the Demo

From the repository root:

```bash
javac -d /tmp/vault-password-manager-classes $(rg --files vault-password-manager/src/main/java -g '*.java')
java -cp /tmp/vault-password-manager-classes vaultpassword.Demo
```

Run the lightweight test harness:

```bash
javac -d /tmp/vault-password-manager-classes $(rg --files vault-password-manager/src/main/java vault-password-manager/src/test/java -g '*.java')
java -cp /tmp/vault-password-manager-classes vaultpassword.VaultPasswordManagerTest
```
