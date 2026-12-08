---
name: commit-changes-to-git
description: |
  Use this skill when the user wants to commit changes
  in the working tree of the current Git repository.
---

## Scope

Operate on the Git repository in the current working directory.
Honor the paths the user names. For an unqualified request to commit, review the full working tree and include the changes in scope.

## Group Before Staging

Inspect the staged diff, unstaged diff, and contents of relevant untracked files before adding anything to the index.
Give each proposed commit a subject that describes one intent. If a change serves a different intent and can be reviewed independently, give it its own commit. Apply this check even when all changes came from the same conversation or touch the same files.
Keep tests and documentation that explain a behavior with that behavior. Split out general repository rules and standalone refactors, even if they were prompted by the same feature. Put prerequisites before their dependents.
An unqualified request to commit authorizes making the separate commits the changes need. Ask only when ownership or scope is genuinely unclear.

## Boundaries

Commit files untouched, never reformatting, linting, testing, or building.
Honor hooks and signing unless user asked to bypass them.
Create one local commit per logical group. Never amend, rebase, force-push, or push.

## Staging

Stage only the files or hunks for the current group. If one file spans multiple groups, stage it by hunk. Preserve staged changes outside the requested scope.
Verify the staged diff matches the current commit subject before committing, then repeat for the next group.
Skip backups and secrets. Tell the user if secrets were skipped.

## Message

Respect Conventional Commits standard.
Prepend ticket number to description with `#` when user named issue.
Derive message from diff and conversation, never from branch name.

## Format

Shape commit as `type: summary` subject, then optional body.

## Review

Before each commit, show the user its subject and staged files.

## Authorship

Limit message to its description.
Skip `Co-authored-by:` trailers, promotional lines, signatures, and emoji.
Preserve configured author and committer identity.

## Example

A change set adds GraphQL stubs and their probes, moves a shared cleanup helper, and adds a general readability rule to `AGENTS.md`. Create distinct commits in this order:

1. `refactor: share teardown across test fixtures` includes the standalone move, its import updates, and the package documentation.
2. `test: add GraphQL stubs for browser contexts` includes the stubs, session integration, and probes.
3. `docs: prefer readability over caching cheap lookups` includes the general rule.

## Done

Confirm the new commits match the intended groups and check what remains in the working tree. Report the commit hashes and any changes left out.
