#!/usr/bin/env bash
set -euo pipefail

if (( $# == 0 )); then
  echo "Usage: $0 <command> [args...]" >&2
  exit 2
fi

# Resolve a caller-relative override before switching to the repository root.
if [[ -n ${SMOKE_TEMPLATE:-} && $SMOKE_TEMPLATE != /* ]]; then
  SMOKE_TEMPLATE="$PWD/$SMOKE_TEMPLATE"
fi
CDPATH= cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

if [[ -n ${SMOKE_TEMPLATE:-} ]]; then
  if [[ ! -f $SMOKE_TEMPLATE || ! -r $SMOKE_TEMPLATE ]]; then
    echo "SMOKE_TEMPLATE is not a readable file: $SMOKE_TEMPLATE" >&2
    exit 2
  fi
  export SMOKE_TEMPLATE
  exec -- "$@"
fi

workflow=.github/workflows/ci.yml
workflow_setting() {
  awk -v key="$1:" '$1 == key { print $2 }' "$workflow"
}
ref=$(workflow_setting PLATFORM_REF)
template_path=$(workflow_setting PLATFORM_TEMPLATE)
if [[ ! $ref =~ ^[0-9a-f]{40}$ || -z $template_path ]]; then
  echo "Expected a literal PLATFORM_REF and PLATFORM_TEMPLATE in $workflow" >&2
  exit 2
fi

scratch=$(mktemp -d "${TMPDIR:-/tmp}/workshop-platform.XXXXXXXXXX")
if [[ $scratch != /* ]]; then
  scratch="$PWD/$scratch"
fi
child_pid=
cleanup() {
  trap '' HUP INT TERM
  if [[ -n $child_pid ]]; then
    kill -TERM "$child_pid" 2>/dev/null || true
    wait "$child_pid" 2>/dev/null || true
  fi
  rm -rf -- "$scratch"
}
trap cleanup EXIT
trap 'exit 129' HUP
trap 'exit 130' INT
trap 'exit 143' TERM

run_child() {
  local status=0
  # Wait asynchronously so cancellation can stop the child before cleanup.
  "$@" <&0 &
  child_pid=$!
  wait "$child_pid" || status=$?
  child_pid=
  return "$status"
}

platform_url=${PLATFORM_REPO_URL:-git@github.com:guardian/editorial-tools-platform.git}
export SMOKE_TEMPLATE="$scratch/${template_path##*/}"
if ! {
  git -C "$scratch" init --quiet &&
    git -C "$scratch" remote add origin "$platform_url" &&
    run_child git -C "$scratch" fetch --quiet --no-tags --depth=1 --filter=blob:none origin "$ref" &&
    run_child git -C "$scratch" show "FETCH_HEAD:$template_path" > "$SMOKE_TEMPLATE"
}; then
  echo "Could not fetch the pinned platform template. Check your Git access or set SMOKE_TEMPLATE to a readable file." >&2
  exit 1
fi
# The smoke container reads the bind-mounted file as a different UID.
chmod a+r "$SMOKE_TEMPLATE"

run_child "$@"
