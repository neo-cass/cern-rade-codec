## Jira

Work is tracked in Jira project MTAP (https://its.cern.ch/jira), board https://its.cern.ch/jira/secure/RapidBoard.jspa?rapidView=10407. Use the `atlassian-dc` MCP tools.

- Every change has one Task (or Bug) in MTAP with component `RS-CODEC`. Changes in japc-new or common get their own Task with component `RS-JAPC` or `RS-COMMON`.
- Before starting a change, find its issue or ask the user to confirm creating one. Move it to In Progress when work starts.
- Put the issue key in the branch name (`MTAP-1234-short-name`), the MR title and every commit message (`MTAP-1234: Subject`). GitLab then links them in Jira.
- Work that spans repos: one Epic for the goal, one Task per repo, linked "is blocked by" when one needs the other released first. Use an Epic only for a goal that can finish; close it when met.
- Releases are the GitLab tags. Do not use Fix Versions, and do not create Tasks that stand for a release. A Task aimed at a specific release has the version as a summary prefix (`[1.3.0] ...`).
- After a release is deployed, close its Tasks (transition "Done/Close", resolution Done or Fixed) with a comment naming the tag. GitLab does not close issues on merge.
