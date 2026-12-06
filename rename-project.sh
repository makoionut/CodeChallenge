#!/usr/bin/env bash
#
# rename-project.sh — Fully rebrand this template project.
#
# Renames the project name, the base package (namespaces, applicationId,
# package declarations, imports) and the source directory structure.
#
# Usage:
#   ./rename-project.sh                      # interactive
#   ./rename-project.sh --dry-run            # preview only
#   ./rename-project.sh --name "MyApp" --package com.example.myapp
#
# Options:
#   -n, --name <name>      New project display name (e.g. "MyApp")
#   -p, --package <pkg>    New base package (e.g. com.example.myapp)
#   -a, --app-id <id>      New applicationId (defaults to the package)
#   -d, --dry-run          Show what would change without modifying anything
#   -y, --yes              Skip the confirmation prompt
#   -h, --help             Show this help
#
set -euo pipefail

OLD_NAME="HarnessAndroid"
OLD_PACKAGE="com.harnessandroid"

NEW_NAME=""
NEW_PACKAGE=""
NEW_APP_ID=""
DRY_RUN=false
ASSUME_YES=false

# ---------------------------------------------------------------------------
# Pretty output helpers
# ---------------------------------------------------------------------------
if [[ -t 1 ]]; then
  BOLD=$'\033[1m'; GREEN=$'\033[32m'; YELLOW=$'\033[33m'; CYAN=$'\033[36m'; RED=$'\033[31m'; RESET=$'\033[0m'
else
  BOLD=""; GREEN=""; YELLOW=""; CYAN=""; RED=""; RESET=""
fi
info()  { printf '%s\n' "${CYAN}::${RESET} $*"; }
ok()    { printf '%s\n' "${GREEN}✔${RESET} $*"; }
warn()  { printf '%s\n' "${YELLOW}!${RESET} $*"; }
die()   { printf '%s\n' "${RED}✖ $*${RESET}" >&2; exit 1; }

# ---------------------------------------------------------------------------
# Flag parsing
# ---------------------------------------------------------------------------
while [[ $# -gt 0 ]]; do
  case "$1" in
    -n|--name)    NEW_NAME="${2:-}"; shift 2 ;;
    -p|--package) NEW_PACKAGE="${2:-}"; shift 2 ;;
    -a|--app-id)  NEW_APP_ID="${2:-}"; shift 2 ;;
    -d|--dry-run) DRY_RUN=true; shift ;;
    -y|--yes)     ASSUME_YES=true; shift ;;
    -h|--help)    grep '^#' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) die "Unknown option: $1 (use --help)" ;;
  esac
done

# ---------------------------------------------------------------------------
# Preconditions
# ---------------------------------------------------------------------------
[[ -f settings.gradle.kts ]] || die "Run this script from the project root (settings.gradle.kts not found)."
git rev-parse --is-inside-work-tree >/dev/null 2>&1 || die "Not inside a git repository."
[[ -z $(git status --porcelain) ]] || die "Working tree is not clean. Commit or stash your changes first."

# ---------------------------------------------------------------------------
# Interactive prompts (only for values not provided via flags)
# ---------------------------------------------------------------------------
prompt_if_missing() {
  local var="$1" message="$2" default="${3:-}"
  local value
  if [[ -z ${!var} ]]; then
    if [[ -n $default ]]; then
      # A default exists (e.g. applicationId = package): use it silently.
      # Override non-interactively with the dedicated flag.
      printf -v "$var" '%s' "$default"
    elif read -rp "$(printf '%s: ' "$message")" value && [[ -n $value ]]; then
      printf -v "$var" '%s' "$value"
    else
      die "No value provided for: $message"
    fi
  fi
}

prompt_if_missing NEW_NAME    "New project name (display name, e.g. MyApp)"
prompt_if_missing NEW_PACKAGE "New base package (e.g. com.example.myapp)"
prompt_if_missing NEW_APP_ID  "New applicationId" "$NEW_PACKAGE"

# ---------------------------------------------------------------------------
# Validation
# ---------------------------------------------------------------------------
JAVA_RESERVED_WORDS="abstract|assert|boolean|break|byte|case|catch|char|class|const|continue|default|do|double|else|enum|extends|final|finally|float|for|goto|if|implements|import|instanceof|int|interface|long|native|new|package|private|protected|public|return|short|static|strictfp|super|switch|synchronized|this|throw|throws|transient|try|void|volatile|while|true|false|null|_"

[[ -n $NEW_NAME ]]    || die "Project name cannot be empty."
[[ -n $NEW_PACKAGE ]] || die "Package name cannot be empty."

if [[ ! $NEW_PACKAGE =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]]; then
  die "Invalid package '$NEW_PACKAGE'. Expected lowercase dot-separated segments with at least two (e.g. com.example.myapp)."
fi

for segment in ${NEW_PACKAGE//./ }; do
  if [[ "|$JAVA_RESERVED_WORDS|" == *"|$segment|"* ]]; then
    die "Package segment '$segment' is a Java reserved word."
  fi
done

if [[ ! $NEW_APP_ID =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]]; then
  die "Invalid applicationId '$NEW_APP_ID'."
fi

if [[ $NEW_PACKAGE == "$OLD_PACKAGE" ]]; then
  die "New package is the same as the current one ($OLD_PACKAGE)."
fi

# ---------------------------------------------------------------------------
# Derive PascalCase project identifier from the display name
# ---------------------------------------------------------------------------
pascalize() {
  printf '%s' "$1" | sed 's/[^A-Za-z0-9]/ /g' | awk '{ for (i = 1; i <= NF; i++) printf "%s%s", toupper(substr($i, 1, 1)), substr($i, 2) }'
}
NEW_PASCAL="$(pascalize "$NEW_NAME")"
[[ -n $NEW_PASCAL ]] || die "Could not derive a valid identifier from the name '$NEW_NAME'."

NEW_PACKAGE_PATH="$(printf '%s' "$NEW_PACKAGE" | tr '.' '/')"
OLD_PACKAGE_PATH="$(printf '%s' "$OLD_PACKAGE" | tr '.' '/')"

# ---------------------------------------------------------------------------
# Summary + confirmation
# ---------------------------------------------------------------------------
echo
printf '%s\n' "${BOLD}This will rename the project:${RESET}"
printf '  %-18s %s\n' "Project name:"   "$OLD_NAME → $NEW_NAME (identifier: $NEW_PASCAL)"
printf '  %-18s %s\n' "Base package:"   "$OLD_PACKAGE → $NEW_PACKAGE"
printf '  %-18s %s\n' "applicationId:"  "$OLD_PACKAGE → $NEW_APP_ID"
printf '  %-18s %s\n' "Directories:"    "src/*/java/$OLD_PACKAGE_PATH → src/*/java/$NEW_PACKAGE_PATH"
echo

if $DRY_RUN; then
  info "Dry run: no files will be modified."
else
  if ! $ASSUME_YES; then
    read -rp "$(printf '%s Continue? [y/N]: ' "${BOLD}${RESET}")" answer
    [[ $answer =~ ^[Yy]$ ]] || die "Aborted by the user."
  fi
fi

# ---------------------------------------------------------------------------
# Text replacements
# ---------------------------------------------------------------------------
# Replaces OLD → NEW in every tracked text file that contains it.
replace_in_tracked_files() {
  local old="$1" new="$2" label="$3"
  local file matches
  matches=$(git ls-files -z | xargs -0 grep -l -F -- "$old" 2>/dev/null || true)
  if [[ -z $matches ]]; then
    warn "No files contain: $label"
    return
  fi
  while IFS= read -r file; do
    # Skip build outputs and this script itself.
    case "$file" in
      */build/*|"$0"|rename-project.sh) continue ;;
    esac
    if $DRY_RUN; then
      printf '  would update %s\n' "$file"
    else
      # Portable in-place edit (works on macOS/BSD and GNU sed).
      sed -i.bak "s|$(printf '%s' "$old" | sed 's/[^A-Za-z0-9_.]/\\&/g')|$(printf '%s' "$new" | sed 's/[^A-Za-z0-9_.]/\\&/g')|g" "$file"
      rm -f "$file.bak"
      printf '  updated %s\n' "$file"
    fi
  done <<< "$matches"
  ok "Text replacement done: $label"
}

echo
info "Replacing text: '$OLD_PACKAGE' → '$NEW_PACKAGE'"
replace_in_tracked_files "$OLD_PACKAGE" "$NEW_PACKAGE" "base package"

info "Replacing text: '$OLD_NAME' → '$NEW_PASCAL'"
replace_in_tracked_files "$OLD_NAME" "$NEW_PASCAL" "project identifier"

# ---------------------------------------------------------------------------
# Directory structure moves (git mv keeps history)
# ---------------------------------------------------------------------------
echo
info "Moving source directories"
while IFS= read -r old_dir; do
  # sed instead of ${var//} to avoid slash-escaping pitfalls in path replacement.
  new_dir="$(printf '%s' "$old_dir" | sed "s|$OLD_PACKAGE_PATH|$NEW_PACKAGE_PATH|g")"
  if $DRY_RUN; then
    printf '  would move %s → %s\n' "$old_dir" "$new_dir"
  else
    mkdir -p "$(dirname "$new_dir")"
    git mv "$old_dir" "$new_dir"
    # Clean up now-empty parent directories left behind (e.g. old com/).
    find "$(dirname "$old_dir")" -type d -empty -delete 2>/dev/null || true
    printf '  moved %s → %s\n' "$old_dir" "$new_dir"
  fi
done < <(find app core features -type d -path "*/java/$OLD_PACKAGE_PATH" 2>/dev/null | sort)
ok "Directory moves done"

# ---------------------------------------------------------------------------
# Restore the human-readable display name in app_name
# ---------------------------------------------------------------------------
echo
info "Setting display name in app_name"
strings_file="core/resources/src/main/res/values/strings.xml"
if [[ -f $strings_file ]]; then
  if $DRY_RUN; then
    printf '  would set app_name to "%s"\n' "$NEW_NAME"
  else
    sed -i.bak "s|<string name=\"app_name\">.*</string>|<string name=\"app_name\">$(printf '%s' "$NEW_NAME" | sed 's/[&/]/\\&/g')</string>|" "$strings_file"
    rm -f "$strings_file.bak"
    printf '  app_name = "%s"\n' "$NEW_NAME"
  fi
  ok "Display name set"
else
  warn "strings.xml not found at $strings_file"
fi

# ---------------------------------------------------------------------------
# Rename Application class file
# ---------------------------------------------------------------------------
echo
info "Renaming Application class file"
old_app_file="$(find app -name "${OLD_NAME}Application.kt" -not -path "*/build/*" 2>/dev/null || true)"
if [[ -n $old_app_file ]]; then
  new_app_file="$(dirname "$old_app_file")/${NEW_PASCAL}Application.kt"
  if $DRY_RUN; then
    printf '  would rename %s → %s\n' "$old_app_file" "$new_app_file"
  else
    git mv "$old_app_file" "$new_app_file"
    printf '  renamed %s → %s\n' "$old_app_file" "$new_app_file"
  fi
  ok "Application class file renamed"
else
  warn "No ${OLD_NAME}Application.kt found (it may already have been renamed)."
fi

# ---------------------------------------------------------------------------
# Done
# ---------------------------------------------------------------------------
echo
if $DRY_RUN; then
  ok "Dry run complete. Re-run without --dry-run to apply the changes."
else
  ok "Project renamed to '$NEW_NAME' successfully."
  cat <<'EOF'

Next steps:
  1. Review the changes:  git status && git diff --cached
  2. Rebuild from clean:  ./gradlew clean assembleDebug
  3. Run the harness:     ./gradlew spotlessApply detekt testDebugUnitTest
  4. Update signing configs, keystore and CI secrets if needed.
EOF
fi
