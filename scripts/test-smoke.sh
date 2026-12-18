#!/usr/bin/env bash
set -euo pipefail

if (( $# > 1 )); then
  echo "Usage: $0 [path/to/atom-workshop.deb]" >&2
  exit 2
fi

repo_root=$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
package=${1-"$repo_root/target/atom-workshop_1.0_all.deb"}
if [[ $package != /* ]]; then
  package="$PWD/$package"
fi

if (( $# == 0 )); then
  echo "Building smoke package: $package"
  (
    cd -- "$repo_root"
    yarn install --force --frozen-lockfile
    yarn build
    sbt 'Debian / packageBin'
  )
fi

if [[ ! -f $package || ! -r $package || ! -s $package ]]; then
  echo "Package is not a readable, nonempty file: $package" >&2
  exit 2
fi

exec "$repo_root/scripts/with-platform-template.sh" ./smoke/run "$package"
