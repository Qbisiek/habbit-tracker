"""PreToolUse hook: keeps the AI from changing `main` and from force pushes.

Reads the hook JSON from stdin. Exit code 2 blocks the tool call and shows the
reason to the model. The user's own git commands are not affected.

Only real git invocations are checked. The command is split into simple
commands outside quotes (`&&`, `||`, `;`, `|`, `&`, new lines); heredoc bodies
and PowerShell here-strings are dropped; a simple command counts only when its
first word (after `VAR=value` assignments) is `git`. Text that only mentions
git or `main` (quoted strings, echo, grep, script arguments) is ignored.
A checkout or switch changes the branch the next commands run on.
If the command cannot be parsed (unbalanced quotes), each step is checked as
plain whitespace-separated words, which errs on the side of blocking.
This guards against mistakes, not against deliberate bypasses (`bash -c`, ...).
"""

import json
import os
import re
import shlex
import subprocess
import sys

PROTECTED = "main"
# Subcommands that change the current branch or create history on it.
CHANGING = {"commit", "merge", "rebase", "cherry-pick", "reset", "revert", "pull", "am"}
# `git tag` options that make it a listing (read-only).
TAG_LISTING = ("-l", "--list", "-n", "--contains", "--no-contains", "--merged",
               "--no-merged", "--points-at", "--sort", "--format", "--column")
# git global options that take a value as the next word.
GLOBAL_WITH_VALUE = {"-C", "-c", "--git-dir", "--work-tree", "--namespace", "--exec-path"}
HEREDOC = re.compile(r"<<-?\s*(['\"]?)([A-Za-z_][\w-]*)\1")
SEPARATOR = re.compile(r"^[;&|]+$")
FALLBACK_SPLIT = re.compile(r"&&|\|\||[;|&\n]")


def current_branch(cwd):
    try:
        result = subprocess.run(
            ["git", "rev-parse", "--abbrev-ref", "HEAD"],
            cwd=cwd or None, capture_output=True, text=True, timeout=10,
        )
        return result.stdout.strip()
    except (OSError, subprocess.SubprocessError):
        return ""


def drop_heredocs(command):
    """Removes the bodies of bash heredocs (`<<EOF ... EOF`) and PowerShell
    here-strings (`@' ... '@`); they are data, not commands."""
    out, end = [], None
    for line in command.split("\n"):
        if end is not None:
            if (end in ("'@", '"@') and line.startswith(end)) or line.strip() == end:
                end = None
            continue
        out.append(line)
        stripped = line.rstrip()
        if stripped.endswith(("@'", '@"')):
            end = stripped[-1] + "@"
        else:
            match = HEREDOC.search(line)
            if match:
                end = match.group(2)
    return "\n".join(out)


def simple_commands(command):
    """Lists of words, one list per simple command."""
    text = drop_heredocs(command)
    try:
        lexer = shlex.shlex(text.replace("\n", " ; "), posix=True, punctuation_chars=";&|")
        lexer.whitespace_split = True
        tokens = list(lexer)
    except ValueError:
        return [step.split() for step in FALLBACK_SPLIT.split(text) if step.strip()]
    commands, current = [], []
    for token in tokens:
        if SEPARATOR.match(token):
            if current:
                commands.append(current)
            current = []
        else:
            current.append(token)
    if current:
        commands.append(current)
    return commands


def parse_git(words):
    """(directory from -C or None, subcommand, its arguments), or None if the
    simple command is not a git call."""
    while words and re.match(r"^[A-Za-z_]\w*=", words[0]):
        words = words[1:]
    if not words or os.path.basename(words[0]).lower() not in ("git", "git.exe"):
        return None
    directory, i = None, 1
    while i < len(words) and words[i].startswith("-"):
        if words[i] in GLOBAL_WITH_VALUE:
            if words[i] == "-C" and i + 1 < len(words):
                directory = words[i + 1]
            i += 2
        else:
            i += 1
    if i >= len(words):
        return None
    return directory, words[i], words[i + 1:]


def is_force(args):
    for arg in args:
        if arg.startswith(("--force", "+")):
            return True
        if re.match(r"^-[A-Za-z]*f[A-Za-z]*$", arg):
            return True
    return False


def targets_main(refspec):
    destination = refspec.lstrip("+").split(":")[-1]
    return destination in (PROTECTED, "refs/heads/" + PROTECTED)


def push_reason(args, branch):
    if is_force(args):
        return "Force push is not allowed."
    positional = [a for a in args if not a.startswith("-")]
    refspecs = positional[1:]
    if any(targets_main(r) for r in refspecs):
        return f"Pushing to '{PROTECTED}' is done by the user only."
    explicit = bool(refspecs) and "HEAD" not in refspecs
    if branch == PROTECTED and not explicit:
        return f"Pushing to '{PROTECTED}' is done by the user only."
    return None


def tag_changes(args):
    if any(a.split("=")[0] in TAG_LISTING for a in args):
        return False
    return any(not a.startswith("-") for a in args) or "-d" in args or "--delete" in args


def switch_target(args):
    """The branch a checkout/switch moves to, or None (e.g. `checkout -- file`)."""
    for i, arg in enumerate(args):
        if arg == "--":
            return None
        if arg in ("-b", "-B", "-c", "-C") and i + 1 < len(args):
            return args[i + 1]
        if not arg.startswith("-"):
            return arg
    return None


def block_reason(command, cwd):
    if "git" not in command:
        return None
    branch = None
    for words in simple_commands(command):
        parsed = parse_git(words)
        if not parsed:
            continue
        directory, sub, args = parsed
        if directory:
            here = current_branch(os.path.join(cwd or ".", directory))
        else:
            if branch is None:
                branch = current_branch(cwd)
            here = branch
        if sub == "push":
            reason = push_reason(args, here)
            if reason:
                return reason
        elif here == PROTECTED and (sub in CHANGING or (sub == "tag" and tag_changes(args))):
            return f"'{PROTECTED}' is changed by the user only (merge of a milestone, tag)."
        elif sub in ("checkout", "switch") and not directory:
            target = switch_target(args)
            if target:
                branch = target
    return None


def main():
    payload = json.load(sys.stdin)
    command = payload.get("tool_input", {}).get("command", "")
    reason = block_reason(command, payload.get("cwd"))
    if reason:
        print(f"Blocked by .claude/scripts/guard_main.py: {reason} "
              "See android/CODING-GUIDELINES.md section 9.", file=sys.stderr)
        sys.exit(2)


if __name__ == "__main__":
    main()
