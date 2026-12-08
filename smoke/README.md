# Atom Workshop release smoke

On Linux, install Java 11, sbt, Bash, GNU `timeout`, and Docker Compose v2. Use the CI release `.deb` or build it locally as in CI. Set `SMOKE_TEMPLATE` to the absolute path of the DynamoDB template:

```sh
export SMOKE_TEMPLATE=/absolute/path/to/editorial-tools-platform/cloudformation/composer-account/atom-workshop/atom-workshop-dynamo-db.yml
bash smoke/run-preview target/atom-workshop_1.0_all.deb
```

If you have the local validation fixture (`target/workshop-tables-smoke-input.yaml`), copy it outside `target/` before a clean build and set `SMOKE_TEMPLATE` to the absolute path of the copy.

The command stages the standalone Scala harness in a temporary directory and mounts it read-only, then runs it and the extracted package against a fresh MiniStack instance on a Compose internal network. The container running Workshop is non-root. No ports are published. The launcher uses the application's real routes, Panda cookie verification, permission checks and Play CSRF filter. A temporary RSA key signs two synthetic Panda identities, only one of which the local permission provider allows. The smoke also verifies that the allowed editor is rejected when their session is signed with a different key. With interactive OAuth disabled, rejected sessions receive a 401 without calling the identity provider.

The harness supplies a Play config file with `workshop.local.enabled=true` and `workshop.identity.stage=LOCAL`. This profile requires a loopback listener and AWS emulator endpoint, a local Panda settings file, and explicit permission grants. It uses dummy AWS credentials and requires interactive OAuth, publishing, presence, and CAPI to be disabled.

The harness slices `Stage`, `AtomWorkshopPreviewDynamoTable` and `AtomWorkshopLiveDynamoTable` out of the deployment template, preserving CloudFormation tags. It deploys the slice to MiniStack with `Stage=DEV`, checks both DynamoDB schemas and physical names, then launches Workshop. It creates and reads one Q&A draft, checks the preview item independently, and checks that the live table is empty and denied writes persisted nothing. It makes no Kinesis, presence, or real CAPI calls during the scenario.

### Deadlines and diagnostics

After sbt staging, the host allows 10 minutes for attached `docker compose up` (including image pulls), 15 seconds for failure logs, and 45 seconds for teardown. Each allows another five seconds before a forced kill. The container has its own five-minute deadline, with 10 seconds before a forced kill.

Read the last output to locate a failure:

- **Startup:** sbt staging, then Compose pull and startup output.
- **Tables:** MiniStack readiness, CloudFormation stack events, or a DynamoDB schema error.
- **App:** extraction, launcher, or readiness errors; filtered app logs when available.
- **Draft:** the failed API or DynamoDB assertion, or `Packaged Workshop draft smoke passed`.

Cleanup removes temporary staging and attempts to remove this project's containers, network, and volumes. The original failure keeps its exit status. On a host timeout, look for the signal message and the Compose operation and project name.

Run `(cd smoke && sbt scalafmtCheckAll scalafmtSbtCheck test)` to check the slicer without an upstream checkout.

## CI and publication

CI sparse-checks out the template from `guardian/editorial-tools-platform` at the commit pinned in [`.github/workflows/ci.yml`](../.github/workflows/ci.yml). To update the pin, verify that the new commit contains the template and change the full SHA in the platform checkout step. Install a read-only deploy key in the platform repository and store its private key in the `SMOKE_PLATFORM_SSH_KEY` Actions secret in Atom Workshop. Fork PRs fail before checkout because they cannot access the secret.

Riff-Raff publication requires both the harness checks and the packaged smoke. Both smoke and publication fetch the immutable release bundle by artifact ID; GitHub checks the archive digest on download.

The workflow uses the existing Riff-Raff build number and does not upload from a workflow rerun. The upload action writes that number's objects to S3 and can fail after uploading during PR commenting. On an ambiguous upload, check the project, build number and published package digest; use a fresh eligible workflow run for a new upload. Failed-job reruns can still repeat verification against the original successful build artifact. An otherwise eligible rerun with successful build and smoke checks explains the skipped upload in the workflow summary.
