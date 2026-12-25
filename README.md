# RMI-Trace

RMI-Trace is a JavaFX desktop app that shows how a Java RMI call travels from a client to a remote calculator and back. Follow a request through the **Client → Stub → Skeleton → Server** diagram, pause at each step, or select a log entry to revisit an event without sending another request.

The calculator runs in a separate JVM on the same computer. It supports addition, subtraction, multiplication, and division.

## Quick start

Use a writable directory and a 64-bit JDK 21 installation with `java`, `javac`, and `rmiregistry` in the same `bin` directory. Check your version with `java -version`. The repository includes OpenJFX 21.0.6 for Windows and Linux x64, so you can build offline without Maven or an IDE.

Run these commands from the repository root. Rebuild after changing the source.

**Windows x64 (PowerShell)**

```powershell
.\build.bat
.\run.bat
```

**Linux x64 (desktop with GTK 3)**

```bash
bash build.sh
bash run.sh
```

The app starts the registry and server automatically and stops both when you close the window. Leave TCP ports **1099** and **5000** free. If startup fails, check `registry.log` and `server.log`, then select **Restart**.

> **Local demo only.** The service has no authentication or TLS. The stub advertises `127.0.0.1`, but listening sockets may accept connections on other interfaces. Use a trusted network and keep external connections blocked by your firewall.

## Presentation controls

Select **English** in the top bar to switch from Vietnamese to English. You can switch languages during a call. Green arrows show the outgoing request and gold arrows show the result. Clear **Motion** to skip the animation between events.

| Shortcut | Action |
| --- | --- |
| F5 | Call the calculator |
| F8 | Advance one step in **Step by step** mode |
| F11 | Toggle full screen to enlarge the diagram and hide the log |
| Esc | Exit full screen |

| Mode | Behavior |
| --- | --- |
| **Presentation** | Pauses for 1.25 seconds between events. |
| **Step by step** | Waits up to 120 seconds for **Next** at each pause. Select **Restart** after a timeout. |
| **Live** | Runs without presentation delays. Use the log to inspect events that pass too quickly to see. |

## Three-minute walkthrough

1. **Follow a call.** In **Presentation** mode, enter `7 + 5` and select **Call**. Follow the green request to the server and the gold result back to the client. Select **Save log** before starting another call to keep a UTF-8 copy of the current trace.
2. **Inspect dispatch.** Choose **Step by step**, enable **New lookup**, and select **Call**. Press F8 until the diagram highlights **Skeleton**. Look for `UnicastServerRef.dispatch` in the execution log, then continue until the call finishes.
3. **Test the cached stub.** Choose **Live**, clear **New lookup**, and select **Stop Registry**. Call again. The cached stub still reaches the server directly. Enable **New lookup** and retry to trigger a connection failure (`ConnectException`). Select **Restart** to register `Calc` again.
4. **Try an exception.** Divide by zero to trigger an `ArithmeticException`. The calculator uses `double`, so decimal results may show rounding errors.

## How the trace works

Three JVMs run locally. The JavaFX client looks up `Calc` in the standalone RMI registry on port 1099. It then uses the returned stub to call the server on port 5000 over JRMP. The registry stays out of the calculation.

The client records the Stub event just before invoking the proxy. On the server, the RMI runtime handles dispatch, the role labeled **Skeleton** in the diagram. There is no hand-written skeleton class. The server checks the `sun.rmi.server.call` logger for `compute` and looks for a dispatch frame on the stack. If that hook misses the call, the server checks again with `StackWalker` at the start of `compute`. The log identifies the observation source.

The server reports each milestone through standard output and waits for a signal on standard input before continuing. The app processes one request at a time. The animation illustrates movement between observed events. It does not capture TCP packets.

**Timing:** Each timestamp measures elapsed time from the start of the call until the client observes the event. It includes pauses and tracing overhead, so it cannot measure network latency reliably.

## Source guide

| Path | Purpose |
| --- | --- |
| [Calculator.java](src/api/Calculator.java) | Remote calculator interface |
| [Server.java](src/server/Server.java) | Calculator implementation and dispatch tracing |
| [Lab.java](src/client/Lab.java) | Process lifecycle, registry lookup, and remote calls |
| [Main.java](src/client/Main.java) | JavaFX controls, playback, and event log |
| [Route.java](src/client/Route.java) | Animated call diagram |
| [Language.java](src/client/Language.java) and [theme.css](src/client/theme.css) | English translations and UI styling |
| [tests/](tests/) | RMI and UI tests |
| [lib/](lib/) and [legal/](legal/) | OpenJFX binaries from Maven Central and their license files |

The build scripts write compiled classes and stylesheets to `out/`.

## Java 21 references

- [RMI Registry](https://docs.oracle.com/en/java/javase/21/docs/api/java.rmi/java/rmi/registry/Registry.html)
- [Skeleton interface and deprecation history](https://docs.oracle.com/en/java/javase/21/docs/api/java.rmi/java/rmi/server/Skeleton.html)
- [RMI properties](https://docs.oracle.com/en/java/javase/21/docs/specs/rmi/properties.html)
