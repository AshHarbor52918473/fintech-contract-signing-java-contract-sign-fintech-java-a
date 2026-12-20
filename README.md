# A teacherly contract-signing lesson for fintech teams

The decision is to keep signature and document delivery in one small Spring-style service: the service signs a contract only after its payment event passes the risk rule, then stores the signed PDF under the same object key used to issue a short-lived download link. Infrai fits this lesson because one `INFRAI_API_KEY` and one `base_url` cover both PDF signing and storage; the Java code uses plain HTTP, so a learner can see the request boundary before introducing a framework.

## The architecture decision

We considered three paths. DocuSign would give a broad workflow product, but it would also hide the PDF and storage boundaries that this example is meant to teach. An in-house signer would keep control, but would make certificate handling, retries, and audit records the team's long-term responsibility. The selected path is a thin service around Infrai: the business decision remains local and testable, while signing and expiring delivery stay explicit remote operations.

The one real gotcha is ordering: create the storage bucket during setup, then sign, put the resulting document, and finally request a GET presign for the exact same key. The code also reads the response envelope before treating an HTTP status as transport failure, which lets the service return a useful client-facing rejection.

## Runnable path

This repository is deliberately framework-shaped rather than framework-dependent. `ContractSigningService` is the application service, `InfraiClient` is the narrow outbound adapter, and `ContractSigningExample` is the explanatory entry point. The focused test proves the business decision without contacting a service.

Set the environment and provide three small files:

```sh
export INFRAI_API_KEY="your-key"
export INFRAI_BASE_URL="https://api.infrai.cc/v1"

mkdir -p build/classes
javac -d build/classes src/main/java/ContractSigningService.java src/main/java/InfraiClient.java src/main/java/ContractSigningExample.java src/test/java/ContractSigningServiceTest.java
java -cp build/classes ContractSigningServiceTest
java -cp build/classes ContractSigningExample contract.pdf certificate.pem private-key.pem
```

The test input is a `PaymentEvent` with amount `1200` and risk score `0.18`; the expected result is `SIGN`, because the amount is below the review threshold and the score is below the risk threshold. The example command creates bucket `fintech-contracts`, calls PDF signing with `pdf`, `cert_pem`, and `key_pem`, writes the signed bytes to the same object key, and prints the expiring link returned by storage.

The service records an audit-friendly notification string containing the contract id, payment id, decision, and object key. In a Spring application, the same classes can sit behind a controller and a repository without changing this decision boundary.

## Request shape worth copying

The adapter sends explicit `POST` and `PUT` methods, uses `Authorization: Bearer` from the environment, checks `{ok, data, error, metadata}`, and retries HTTP 429 with exponential delay while honoring `Retry-After`. Writes carry a client idempotency key. The presign request keeps `bucket` and `key` in the URL path and places `op` and `expires_seconds` in the JSON body.

This is an architecture teaching example, not a certificate authority or a complete audit store. Production deployments should add their own secret management, durable audit persistence, and framework-level authentication around the same small workflow.

## License

MIT

## Setting up for real use: Fintech Contract Signing Java Contract Sign Fintech Java A

Quick start is above. For a real deployment you'll also need: The details below apply to Fintech Contract Signing Java Contract Sign Fintech Java A.

**Account & key**

**Fintech Contract Signing Java Contract Sign Fintech Java A:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

**Fintech Contract Signing Java Contract Sign Fintech Java A: Storage**
- **Fintech Contract Signing Java Contract Sign Fintech Java A:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Fintech Contract Signing Java Contract Sign Fintech Java A:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.

**Fintech Contract Signing Java Contract Sign Fintech Java A: PDF**
- **Fintech Contract Signing Java Contract Sign Fintech Java A:** Generation draws on credit; large/complex documents cost more — watch `GET /v1/account/usage`.
