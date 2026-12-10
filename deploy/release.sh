#!/usr/bin/env bash
set -euo pipefail
umask 077

fail() { printf '%s\n' "$*" >&2; exit 1; }

if [[ $# != 1 || ! $1 =~ ^([0-9a-f]{40}|rollback)$ ]]; then
    fail "Usage: $0 <full Git commit SHA | rollback>"
fi
(( EUID != 0 )) || fail 'Run as the rootless Podman service user.'
cd "$(git rev-parse --show-toplevel)"

config_dir="$HOME/.config/tripplaner"
unit_dir="$HOME/.config/containers/systemd"
unit="$unit_dir/tripplaner.container"
state="$config_dir/release"
service=tripplaner.service
mkdir -p "$config_dir" "$unit_dir"
exec 9>"$config_dir/release.lock"
flock -n 9 || fail 'Another TripPlaner release is running.'
[[ -s $config_dir/backend.env ]] || fail "Missing $config_dir/backend.env"

current= previous=
if [[ -f $state ]]; then
    { read -r current; read -r previous; } < "$state"
elif [[ -e $unit ]]; then
    fail "Found an existing $unit without release state. Review it before deploying."
fi

revision=$1
if [[ $revision == rollback ]]; then
    [[ -n $previous ]] || fail 'No previous release is recorded.'
    revision=$previous
fi

git fetch origin main:refs/remotes/origin/main
git merge-base --is-ancestor "$revision" origin/main || fail 'The release must be merged into origin/main.'

work=$(mktemp -d "$config_dir/release.XXXXXX")
switching=false
cleanup() {
    local status=$?
    trap - EXIT
    set +e
    if $switching; then
        if [[ -f $work/previous.container ]]; then
            printf 'Restoring release %s\n' "$current" >&2
            if ! install -m 600 "$work/previous.container" "$unit" ||
                ! systemctl --user daemon-reload || ! systemctl --user restart "$service" || ! wait_healthy; then
                printf 'Could not verify the restored release. Check journalctl --user -u %s.\n' "$service" >&2
            fi
        else
            systemctl --user stop "$service"
            rm -f "$unit"
            systemctl --user daemon-reload
        fi
    fi
    rm -rf -- "$work"
    exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

wait_healthy() {
    for ((attempt=0; attempt<30; attempt++)); do
        if systemctl --user is-active --quiet "$service" &&
            curl -fsS --noproxy '*' --max-time 2 http://127.0.0.1:8000/health >/dev/null 2>&1; then
            return 0
        fi
        sleep 1
    done
    return 1
}

git show "$revision:deploy/tripplaner.container" > "$work/template"
sed "s/@REVISION@/$revision/g" "$work/template" > "$work/tripplaner.container"
image="localhost/tripplaner:$revision"
if ! podman image exists "$image"; then
    git archive "$revision" backend | tar -x -C "$work"
    podman build --label "org.opencontainers.image.revision=$revision" -t "$image" "$work/backend"
fi

if [[ -f $unit ]]; then
    cp "$unit" "$work/previous.container"
fi
if [[ $revision != "$current" ]]; then
    previous=$current
fi
printf '%s\n%s\n' "$revision" "$previous" > "$work/release"

switching=true
install -m 600 "$work/tripplaner.container" "$unit"
systemctl --user daemon-reload
systemctl --user restart "$service"
wait_healthy || fail "Release $revision failed its health check. Check journalctl --user -u $service."
mv "$work/release" "$state"
switching=false
printf 'TripPlaner is running at %s\n' "$revision"
