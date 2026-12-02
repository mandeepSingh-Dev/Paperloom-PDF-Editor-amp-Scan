# :core:domain

Repository interfaces and shared use cases. Pure Kotlin so business rules are unit-tested on the JVM. Implementations live in `core:data` and `core:pdf`.

- **Type:** `paperloom.jvm.library`
- **May depend on:** `core:model`, `core:common`
- **Used by:** features, `core:data`, `core:pdf`, `core:work`, `core:billing`
- **Status:** `pdf/PdfRepository` (P4.1), `file/TempFileManager` (P4.3). Fakes in `core:testing/fake`.
