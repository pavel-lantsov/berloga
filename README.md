# Berloga
"Build Event Run Logs" 
CLI tool for monitoring GitHub Actions workflow runs in real-time.

## What it does

Polls GitHub API every 10 seconds and outputs events:
- Workflow queued
- Job started/finished
- Step started/finished

Shows timestamps, branches, commits, and execution statuses.

Getting a GitHub token
1. Go to https://github.com/settings/tokens
2. Click "Generate new token (classic)"
3. Select repo scope (or public_repo for public repositories only)
4. Copy the generated token

## How to run

```bash
./gradlew run --args="owner/repo github_token"
```
or
```bash
./gradlew build

java -jar build/libs/berloga.jar <owner/repo> <github_token>
```
## Example input 

./gradlew run --args="facebook/react ghp_0000000000000000"

after building

./java -jar build/libs/berloga.jar facebook/react ghp_00000000000000

## Example output

TS=2025-12-10T18:35:39Z | repo=facebook/react | run=20109381578 | branch=main | sha=eade0d0 | workflow=(Runtime) Build and Test[106946368] | job=Confirm generated inline Fizz runtime is up to date[57702233739] | step=Set up job[1] | event=started | started=2025-12-10T18:35:39Z
TS=2025-12-10T18:35:39Z | repo=facebook/react | run=20109381578 | branch=main | sha=eade0d0 | workflow=(Runtime) Build and Test[106946368] | job=Check flags[57702233745] | event=started | started=2025-12-10T18:35:39Z
TS=2025-12-10T18:35:39Z | repo=facebook/react | run=20109381578 | branch=main | sha=eade0d0 | workflow=(Runtime) Build and Test[106946368] | job=Flow check dom-node-webpack[57702233880] | step=Set up job[1] | event=started | started=2025-12-10T18:35:39Z