**QUestion**
1. Notifiction system between our imnternal services ( producers) and the third part gateways ( APNs, FCM, Twilio etc..)
for all these 3rd party they have differetn retries, differens emnatics, but we wnat only one /notify endpoint that all our services can use.
2. Deliver 10 billion messages per day with re-tries, rate limits, minute scale latencies and sustan peaks of brosdcats message like 1 Million at a time.

**Requirments**
1. Endpoint: we will expose a HTTP post endpoint like /notify which will accept requests from our internal services with channel name ( which third paryy service to use to send this notification) and message body in the request body.
2. We need to support per user Preferences and opt outs for any channels.
3. Re try trasidnet failures with exponential back off ( Retry policy: exponential backoff at 1m, 5m, 30m, 2h, 12h; drop after 5 attempts)
5. Dedupe any retries with client supplied Idempotency Key
6. Audit: have a Audit trail/metering/logging for all the notifications delivered.

***Non functional***
1. Sustain 1M/sec peaks for brodcast messages, and 10 billion/day =  115K notifications/sec noraml load
2. Rate limiting:- Per-user rate limit of 10 notifications/min/channel to avoid buggy produceer from troubling the user wth notifications

**Assumptions**
1. Lets assume a channel split of push : 70%, email: 20% and SMS: 10%, so for 115K/sec load we have
115*0.7 = 80K push notificaiotn /sec = assume 100 ms latency in avg for each notification , so cocurrently we have 80K*0.1(100ms) = 8000 cincurrent notifications, ssuiming each worker can handle 500 concurrent we will need to have (8000/500) = 16 notification workers
115*0.2 = 20K email notification/sec  SMTP (simple mail transfer protovcol )via SendGrid, pool of ~2K connections
115*. = 11.5 K SMS notifications/sec 

**HLD**
1. Post request from producer to a stateless notification API --> Authnticates the caller and then checked the idempotency key in cache( REDIS keyed by (user_id, idempotency_key) wtih 24 H TTL) , rate limits ( token bucket algorithm with REDIS) and then wrotes the mnotofication to a per-channel ( push, email, SMS) KAFKA topic ( async) -> and returns a 202

2. The async queue is the load-bearing design choice: it decouples bursty ingest from downstream vendors that have fixed throughput tiers
3. Per-channel worker fleets consume their topic, enrich the payload by joining device tokens and user settings from a cached DB  and call the appropriate third-party gateway.
4. . On success, the worker writes a row to the Cassandra notification log (keyed by notification_id, clustered by attempt timestamp) and emits a metric

5.  On a retryable failure (5xx, 429, timeout), the worker writes an outbox row and a delayed record to a retry queue with a backoff schedule of 1m, 5m, 30m, 2h, 12h; after five attempts it moves to a dead-letter topic.

6. Campaign broadcasts go through a separate fan-out service that reads a recipient list from object storage and drips into the same per-channel queues at a controlled rate, so transactional latency is not starved by marketing blasts.

![alt text](../images/notification-service.png)
