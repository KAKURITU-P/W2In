# 32. Back Navigation Research Backlog

Status: **Research backlog. Design ideas only. Not a W2IN specification
requirement and not scheduled for implementation.**

Reported issue: with the third-party Input **Godan**, a flick gesture can
conflict with the Android system Back gesture and open the W2IN management menu
unintentionally. It was not reproduced or verified in this repository.

This document records the improvement ideas. It does not change W2IN 1.0, the
protocol, or W2IN Box. W2IN 1.0 adoption and W2IN Box stable preparation have
priority.

## 32.1 Current behavior

- Android Back opens W2IN Box management in normal Input use.
- Back is a W2IN Box product behavior, not a W2IN specification requirement
  (`docs/20-change-notice-pads-swingrdp.md`).
- A package cannot currently opt out of Back opening management.
- A flick inside the Input can be close to the system Back gesture.

## 32.2 Backlog items

### BN-1 Allow an Input to disable Back-to-management

Idea: an Input can declare that Android Back should be delivered to the Input
(or handled by it) instead of opening the management menu.

Questions:

- Is this a manifest declaration, a runtime API call, or a per-session user
  setting?
- Does an old Runtime ignore it safely?
- How is it revoked?
- Does it apply only while the Input is in the foreground?

Risks:

- A malicious Input could trap the user.
- The emergency exit must remain.

### BN-2 Require an in-Input menu key when Back is disabled

Idea: if an Input disables Back-to-management, it must provide a visible,
accessible menu key that opens its own menu or requests the runtime menu.

Questions:

- What counts as an in-Input menu key?
- Must it be always reachable?
- Can it be a gesture? A gesture may conflict with the same system gesture.
- How does the runtime verify the condition? It cannot fully verify UI.

Candidate rule: the runtime grants the opt-out only if the manifest declares a
menu capability and the Input renders a runtime-owned fallback button.

### BN-3 Double Back forces the runtime menu

Idea: two consecutive Back actions open the management menu even if the Input
opted out.

Questions:

- Time window (for example 2 seconds)?
- Does the first Back go to the Input?
- What feedback tells the user the second Back will open the menu?
- Does this work when the Input consumes Back?

This is the emergency exit and should not be optional.

### BN-4 Avoid conflict between Android system gesture and Input flick

Idea: reduce the chance that a flick is interpreted as Back.

Possible research directions:

- Gesture exclusion zones at the screen edges (host-owned).
- A runtime setting for edge-gesture sensitivity.
- Detect the system gesture before the Input receives the touch.
- Input-side guidance: do not start a critical flick at the edge.
- Android gesture navigation APIs, if available.

Constraints:

- W2IN must not depend on one Android version or vendor.
- Do not break existing Inputs.
- Do not make the Back gesture the only way to escape.

### BN-5 User override and emergency exit

Idea: the user can override an Input's Back setting, and there is always an
emergency path to the runtime menu.

Questions:

- Where is the setting (Box management, notification, hardware key)?
- Does it persist per Input?
- Can the user reach it while the Input is full-screen?
- What if the Input's WebView is unresponsive?

## 32.3 Design constraints

- Back is a Box product behavior, not a W2IN 1.0 requirement.
- Any change is a W2IN Box product change. It is not a W2IN specification
  change unless a generic navigation contract is later proposed.
- The user's emergency exit must not depend on the Input's cooperation.
- No Android-specific API is a W2IN requirement.
- Old Inputs must keep working.
- Do not add a new feature to W2IN 1.0.

## 32.4 Suggested research order

1. Define the emergency-exit requirement.
2. Prototype double Back in the Box.
3. Evaluate the opt-out declaration and the menu-key condition.
4. Measure the gesture conflict on devices with gesture navigation.
5. Decide whether any of this becomes a Box setting or a W2IN extension.

## 32.5 Status

| Item | Status |
| --- | --- |
| BN-1 Back opt-out | Idea |
| BN-2 Menu-key condition | Idea |
| BN-3 Double Back | Idea |
| BN-4 Gesture conflict | Idea |
| BN-5 User override / emergency exit | Idea |
| Implementation | Not scheduled |
| Specification change | None proposed for 1.0 |

No fix date is set.
