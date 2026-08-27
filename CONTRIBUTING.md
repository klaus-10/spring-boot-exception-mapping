# Contributing

Small, focused changes are the easiest to accept. A bug report naming a case this gets
wrong is worth as much as a patch.

## Getting a build

```bash
./gradlew build
```

Java 21 is required; the Gradle toolchain will fetch one if your default JDK is older.
No external services are needed; the tests are self-contained.

## What a good change looks like

**Every behavioural change comes with a test that fails without it.** Not as a formality:
the aspect's behaviour is mostly about what gets logged and at which level, which is easy
to change by accident and invisible in a green build. Assert on the resolved status and on
what the message does and does not contain.

If you are unsure whether a test really covers the case, reintroduce the bug locally and
check that it goes red.

**Comments explain why, not what.** The existing ones record the failure that motivated a
line. Match that; a comment restating the code is noise.

## Scope

In scope: correctness, clearer failure messages, additional statuses with a general meaning.

Out of scope: application-specific statuses (put those in your own enum), an opinionated response body
format, RFC 9457 `ProblemDetail` support — use
[`problem-spring-web`](https://github.com/zalando/problem-spring-web) for that.

## Security

Do not open a public issue for a vulnerability. See [SECURITY.md](SECURITY.md).

## Licence

Contributions are accepted under Apache-2.0, the licence of this repository.
