
# Rust VM Android

A stack-based virtual machine written in Rust,
with a native Android interface built using
Kotlin and Jetpack Compose.

The entire Android APK is built using GitHub Actions.
No local Android Studio or Rust installation is required.

## Architecture

- Rust: Virtual machine execution engine
- JNI: Rust/Kotlin communication
- Kotlin: Android application
- Jetpack Compose: User interface
- Gradle: Android packaging
- GitHub Actions: Automated APK builds

## Supported Opcodes

| Opcode | Value | Description |
|---|---:|---|
| OP_CONSTANT | 0 | Push constant |
| OP_ADD | 1 | Addition |
| OP_SUBTRACT | 2 | Subtraction |
| OP_PRINT | 3 | Print result |
| OP_RETURN | 4 | Stop execution |

## Example Program

Calculate:

10 + 20 - 5

Bytecode:

0, 10, 0, 20, 1, 0, 5, 2, 3, 4

Expected output:

25

## Android Support

- Minimum Android: 8.0
- ARM64 devices
- x86-64 devices

## Building

The project builds automatically through GitHub Actions.

1. Open the repository.
2. Select Actions.
3. Open Rust VM Android Build.
4. Run the workflow manually or push a commit.
5. Wait for the build to finish.
6. Download the artifact named rust-vm-android-debug.

## APK Output

The generated APK is:

app-debug.apk

## Current Development Stage

Stage 1: Stack-based bytecode execution.

The VM currently supports:
- Fixed-size operand stack
- Bytecode instruction dispatch
- Arithmetic operations
- Output instruction
- Instruction pointer
- Execution trace
- Stack overflow and underflow checks

## Future Roadmap

- Stage 2: Persistent VM and constant pools
- Stage 3: Lexer
- Stage 4: Parser
- Stage 5: Bytecode compiler
- Stage 6: Complete calculator language

## License

MIT

