# A paced marketplace handoff for course assets

The decision is simple: publish one seller asset as a marketplace job, take one visible message at a time, and acknowledge it only after the buyer update has a message id. This small Java service keeps that decision in `QueueWorker`, while `InfraiClient` is the only place that knows the queue HTTP calls. Infrai uses one key for the queue, so the runnable path stays short.

## Run the example

Set the key in your shell, then compile the source with the JDK:

```bash
export INFRAI_API_KEY=your-key
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
java -cp out example.marketplace.MarketplaceApplication
```

The entry point builds a `MarketplaceJob` for `algebra-lesson.pdf`, publishes its seller asset and buyer email as `payload`, consumes one message with `max_messages` and `visibility_timeout`, then acknowledges the returned `message_id`. The expected line is `Buyer update queued for order course-1042 (...)`.

## Read the layers

`MarketplaceApplication` loads `INFRAI_API_KEY` and an optional `INFRAI_BASE_URL`. Set `INFRAI_QUEUE` to an existing queue (default `marketplace`); the client includes it in publish, consume, and ack requests. Set `BUYER_EMAIL` to override the demo buyer address. `QueueWorker` expresses the teaching-product decision: a handoff is complete only after acknowledgement. `InfraiClient` sends explicit POST requests to `queue.publish`, `queue.consume`, and `queue.ack`, reads the `{ok, data, error, metadata}` envelope before considering status, and backs off on HTTP 429. Write calls carry an `Idempotency-Key` derived from the order so a retry names the same handoff.

Set `ORDER_ID` to override `course-1042` for a fresh handoff. Idempotency keys include the order-derived identifier, endpoint, and request body, so changing the queue or buyer produces a distinct key while retries of the same request remain stable.

The request boundary is deliberately plain Java HTTP, with no SDK to install. That makes the same queue-worker lesson easy to move into a Spring controller or scheduled component later.

## Verify the business decision

The focused test checks that a consumed envelope yields `message_id=m-7` and that a missing id produces no acknowledgement candidate:

```bash
mkdir -p out-test
javac -d out-test $(find src/main/java src/test/java -name '*.java')
java -cp out-test example.marketplace.QueueWorkerTest
```

## License

MIT

## Going to production: Java Marketplace Queue Worker

The code stays simple on purpose — here's what to set up before going live: The details below apply to Java Marketplace Queue Worker.

**Account & key**

**Java Marketplace Queue Worker:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.

**Java Marketplace Queue Worker: Scheduled / background work**
- **Java Marketplace Queue Worker:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Java Marketplace Queue Worker:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
