# Patas & Cia for developers

Patas & Cia is a complete business system written on [wdc-cube-java](https://github.com/mrcdom/wdc-cube-java): the
presentation runs on the server, in Java, and the browser only draws it. These pages show how such a system is built,
from a Java developer's side, with the pet shop's own code.

## Read in this order

1. **[The architecture](architecture.md):** what runs where, a click from the browser to the database and back, the
   layers as modules, what is generated.
2. **[A feature, end to end](walkthrough.md):** the suppliers' list followed through every layer, from its address to
   its SQL, its view and its tests.
3. **[Places, keys and packages](places-and-keys.md):** why each screen has a keys class, how to write one, and how
   the packages follow the tree of places.
4. **[The practices](practices.md):** the conventions that keep a large application readable and fast, each with
   what guards it.
5. **[Running it](running.md):** build, run, test, restore the demonstration's data, the API, production settings,
   the modules.

## Reference

- **[The development environment](development.md):** what the build expects besides this repository, the code's
  analysis and the IDE.
- **[The decision records](adr/README.md):** the pet shop's own; the framework has
  [its records](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/adr/README.md) for everything it decides.
- **[The REST API](openapi.json):** the OpenAPI document of the 96 actions, also served at `/openapi.json`.
- **[CLAUDE.md](../CLAUDE.md):** every convention of the code, in full, as the AI sessions that write it follow them.

## The framework's guides

- [Your first screen, end to end](https://github.com/mrcdom/wdc-cube-java/blob/main/fontes/br.com.wdc.framework/docs/tutorial.md),
  on the framework's own example, the Store.
- [The glossary](https://github.com/mrcdom/wdc-cube-java/blob/main/fontes/br.com.wdc.framework/docs/glossary.md):
  every name the framework uses.
- [The data layer](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/data-layer.md),
  [the security architecture](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/security-architecture.md),
  [the remote protocol](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/bridge-skeleton-protocol.md) and
  [throughput and memory](https://github.com/mrcdom/wdc-cube-java/blob/main/docs/throughput-and-memory-analysis.md).
